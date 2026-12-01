package sync

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"strings"
	"sync"
	"time"

	"id.pundi.desktop/internal/model"
)

type SyncStore interface {
	SnapshotAndSettings() (model.SyncSnapshot, model.AppSettings)
	LocalImageHashes() map[string]struct{}
	ReadImageByHash(hash string) ([]byte, error)
	SaveImageByHash(hash string, raw []byte) error
	ApplySyncedSnapshot(snap model.SyncSnapshot, syncedHash, lastRemoteHash, driveFileID string, syncedAt int64, applyData bool) error
	DisconnectDrive() error
}

type SyncStatus struct {
	IsSyncing bool   `json:"isSyncing"`
	Message   string `json:"message"`
	IsError   bool   `json:"isError"`
}

type SyncResult struct {
	Decision        SyncDecision `json:"decision"`
	UploadedCount   int          `json:"uploadedCount"`
	DownloadedCount int          `json:"downloadedCount"`
	Message         string       `json:"message"`
}

type Coordinator struct {
	store StoreWrapper
	oauth *OAuthManager
	drive *DriveClient

	syncMu       sync.Mutex
	statusMu     sync.RWMutex
	status       SyncStatus
	debounceMu   sync.Mutex
	debounceTick *time.Timer
	lastPullMu   sync.Mutex
	lastPullAt   time.Time
}

type StoreWrapper = SyncStore

func NewCoordinator(store SyncStore, oauth *OAuthManager, drive *DriveClient) *Coordinator {
	return &Coordinator{
		store: store,
		oauth: oauth,
		drive: drive,
	}
}

func (c *Coordinator) Status() SyncStatus {
	c.statusMu.RLock()
	defer c.statusMu.RUnlock()
	return c.status
}

// StartInteractiveConnect marks sync active synchronously before spawning the browser OAuth flow
// so polling immediately tracks progress without a race window.
func (c *Coordinator) StartInteractiveConnect() {
	if c.Status().IsSyncing {
		return
	}
	c.setStatus(true, "Membuka browser untuk login Google...", false)
	go func() {
		ctx, cancel := context.WithTimeout(context.Background(), 4*time.Minute)
		defer cancel()
		_, _ = c.Sync(ctx, true)
	}()
}

func (c *Coordinator) setStatus(syncing bool, msg string, isErr bool) {
	c.statusMu.Lock()
	c.status = SyncStatus{
		IsSyncing: syncing,
		Message:   msg,
		IsError:   isErr,
	}
	c.statusMu.Unlock()
}

func (c *Coordinator) ScheduleDebouncedSync() {
	c.debounceMu.Lock()
	defer c.debounceMu.Unlock()
	if c.debounceTick != nil {
		c.debounceTick.Stop()
	}
	c.debounceTick = time.AfterFunc(5*time.Second, func() {
		_, settings := c.store.SnapshotAndSettings()
		if !settings.DriveConnected {
			return
		}
		_, _ = c.Sync(context.Background(), false)
	})
}

func (c *Coordinator) TriggerForegroundSync() {
	c.lastPullMu.Lock()
	elapsed := time.Since(c.lastPullAt)
	c.lastPullMu.Unlock()
	if elapsed < 15*time.Second {
		return
	}
	_, settings := c.store.SnapshotAndSettings()
	if !settings.DriveConnected {
		return
	}
	c.lastPullMu.Lock()
	c.lastPullAt = time.Now()
	c.lastPullMu.Unlock()

	go func() {
		_, _ = c.Sync(context.Background(), false)
	}()
}

func (c *Coordinator) Disconnect() error {
	c.debounceMu.Lock()
	if c.debounceTick != nil {
		c.debounceTick.Stop()
		c.debounceTick = nil
	}
	c.debounceMu.Unlock()

	c.oauth.ClearToken()
	if err := c.store.DisconnectDrive(); err != nil {
		return err
	}
	c.setStatus(false, "Google Drive diputuskan", false)
	return nil
}

func (c *Coordinator) Sync(ctx context.Context, interactive bool) (SyncResult, error) {
	c.syncMu.Lock()
	defer c.syncMu.Unlock()

	_, initialSettings := c.store.SnapshotAndSettings()
	if !interactive && !initialSettings.DriveConnected {
		return SyncResult{}, errors.New("Google Drive belum terhubung")
	}

	c.setStatus(true, "Memeriksa pembaruan Google Drive...", false)

	clientID, clientSecret := ResolveClientCredentials(initialSettings.CustomClientID, initialSettings.CustomSecret)
	var accessToken string
	var err error
	if interactive && (!c.oauth.HasStoredToken() || !initialSettings.DriveConnected) {
		accessToken, err = c.oauth.AuthorizeInteractive(ctx, clientID, clientSecret)
	} else {
		accessToken, err = c.oauth.GetValidAccessToken(ctx, clientID, clientSecret)
		if err != nil && interactive {
			accessToken, err = c.oauth.AuthorizeInteractive(ctx, clientID, clientSecret)
		}
	}
	if err != nil {
		c.setStatus(false, err.Error(), true)
		return SyncResult{}, err
	}

	localSnap, currentSettings := c.store.SnapshotAndSettings()
	localCanon, err := CanonicalJSON(localSnap)
	if err != nil {
		c.setStatus(false, err.Error(), true)
		return SyncResult{}, err
	}
	localHash := SHA256Hex(localCanon)

	remoteMeta, err := c.drive.FetchSyncFileMeta(accessToken)
	if err != nil {
		c.setStatus(false, err.Error(), true)
		return SyncResult{}, err
	}

	remoteHash := ""
	remoteID := currentSettings.DriveFileID
	if remoteMeta != nil {
		remoteHash = remoteMeta.SHA256
		remoteID = remoteMeta.ID
	}

	decision := DecideSyncAction(
		localHash,
		currentSettings.LastSyncedHash,
		currentSettings.LastRemoteHash,
		remoteHash,
		currentSettings.IsDirty,
	)

	activeSnap := localSnap
	finalHash := localHash
	finalRemoteHash := remoteHash
	finalFileID := remoteID
	uploadedCount := 0
	downloadedCount := 0
	applyData := false

	if decision == DecisionPullOnly || decision == DecisionMergeAndPush {
		if remoteMeta == nil {
			err := errors.New("file sinkronisasi Drive tidak ditemukan")
			c.setStatus(false, err.Error(), true)
			return SyncResult{}, err
		}
		rawBytes, err := c.drive.DownloadBytes(accessToken, remoteMeta.ID)
		if err != nil {
			c.setStatus(false, err.Error(), true)
			return SyncResult{}, err
		}
		remoteSnap, err := decodeSnapshotForSync(rawBytes)
		if err != nil {
			c.setStatus(false, err.Error(), true)
			return SyncResult{}, err
		}
		downloadedCount++

		merged, err := Merge(localSnap, remoteSnap)
		if err != nil {
			c.setStatus(false, err.Error(), true)
			return SyncResult{}, err
		}
		activeSnap = merged.Snapshot
		mergedCanon, err := CanonicalJSON(activeSnap)
		if err != nil {
			c.setStatus(false, err.Error(), true)
			return SyncResult{}, err
		}
		finalHash = SHA256Hex(mergedCanon)
		if decision == DecisionPullOnly || merged.ChangedLocal {
			applyData = true
		}
	}

	localImages := c.store.LocalImageHashes()
	needsMissingLocalImage := false
	for _, g := range activeSnap.Goals {
		if g.DeletedAt == nil && g.ImageHash != nil && *g.ImageHash != "" {
			if _, ok := localImages[*g.ImageHash]; !ok {
				needsMissingLocalImage = true
				break
			}
		}
	}

	if decision != DecisionNoOp || needsMissingLocalImage {
		remoteImages, err := c.drive.ListImageFiles(accessToken)
		if err != nil {
			c.setStatus(false, err.Error(), true)
			return SyncResult{}, err
		}
		remoteImageHashes := make(map[string]struct{}, len(remoteImages))
		for k := range remoteImages {
			remoteImageHashes[k] = struct{}{}
		}
		diff := DiffImages(activeSnap.Goals, localImages, remoteImageHashes)
		for _, h := range diff.ToDownload {
			meta, ok := remoteImages[h]
			if !ok {
				continue
			}
			imgBytes, dlErr := c.drive.DownloadBytes(accessToken, meta.ID)
			if dlErr != nil {
				continue
			}
			if saveErr := c.store.SaveImageByHash(h, imgBytes); saveErr == nil {
				downloadedCount++
			}
		}
		if decision == DecisionPushOnly || decision == DecisionMergeAndPush {
			for _, h := range diff.ToUpload {
				imgBytes, readErr := c.store.ReadImageByHash(h)
				if readErr != nil {
					continue
				}
				if _, upErr := c.drive.UploadImage(accessToken, h, imgBytes); upErr != nil {
					c.setStatus(false, upErr.Error(), true)
					return SyncResult{}, upErr
				}
				uploadedCount++
			}
		}
	}

	if decision == DecisionPushOnly || decision == DecisionMergeAndPush {
		payload := model.SyncSnapshot{
			App:           "Pundi",
			SchemaVersion: 2,
			ExportedAt:    time.Now().UnixMilli(),
			Goals:         activeSnap.Goals,
			Transactions:  activeSnap.Transactions,
			Reminders:     activeSnap.Reminders,
		}
		if payload.Goals == nil {
			payload.Goals = []model.Goal{}
		}
		if payload.Transactions == nil {
			payload.Transactions = []model.SavingTransaction{}
		}
		if payload.Reminders == nil {
			payload.Reminders = []model.ReminderItem{}
		}
		payloadBytes, err := json.MarshalIndent(payload, "", "  ")
		if err != nil {
			c.setStatus(false, err.Error(), true)
			return SyncResult{}, err
		}
		uploadedMeta, err := c.drive.UploadSyncJSON(accessToken, finalFileID, payloadBytes, finalHash)
		if err != nil {
			c.setStatus(false, err.Error(), true)
			return SyncResult{}, err
		}
		finalFileID = uploadedMeta.ID
		if strings.TrimSpace(uploadedMeta.SHA256) != "" {
			finalRemoteHash = uploadedMeta.SHA256
		} else {
			finalRemoteHash = finalHash
		}
		uploadedCount++
	}

	now := time.Now().UnixMilli()
	syncedAt := now
	if decision == DecisionNoOp && currentSettings.LastSyncedAt != nil {
		syncedAt = *currentSettings.LastSyncedAt
	}
	if err := c.store.ApplySyncedSnapshot(activeSnap, finalHash, finalRemoteHash, finalFileID, syncedAt, applyData || needsMissingLocalImage); err != nil {
		c.setStatus(false, err.Error(), true)
		return SyncResult{}, err
	}

	msg := formatSyncSummary(decision, uploadedCount, downloadedCount)
	c.setStatus(false, msg, false)
	return SyncResult{
		Decision:        decision,
		UploadedCount:   uploadedCount,
		DownloadedCount: downloadedCount,
		Message:         msg,
	}, nil
}

func formatSyncSummary(decision SyncDecision, uploaded, downloaded int) string {
	switch decision {
	case DecisionNoOp:
		if downloaded > 0 {
			return fmt.Sprintf("Sudah sinkron • %d foto diunduh", downloaded)
		}
		return "Sudah sinkron (tidak ada perubahan)"
	case DecisionPullOnly:
		return fmt.Sprintf("Diperbarui dari Drive (%d unduhan)", maxInt(downloaded, 1))
	case DecisionPushOnly:
		return fmt.Sprintf("Terkirim ke Drive (%d unggahan)", maxInt(uploaded, 1))
	case DecisionMergeAndPush:
		return fmt.Sprintf("Digabungkan (%d unduhan, %d unggahan)", downloaded, uploaded)
	default:
		return "Sinkronisasi selesai"
	}
}

func maxInt(a, b int) int {
	if a > b {
		return a
	}
	return b
}

func decodeSnapshotForSync(raw []byte) (model.SyncSnapshot, error) {
	var snap model.SyncSnapshot
	if err := json.Unmarshal(raw, &snap); err != nil {
		return snap, err
	}
	if snap.SchemaVersion != 1 && snap.SchemaVersion != 2 {
		return snap, fmt.Errorf("versi backup tidak dikenali (%d)", snap.SchemaVersion)
	}
	now := time.Now().UnixMilli()
	snap.SchemaVersion = 2
	if snap.Goals == nil {
		snap.Goals = []model.Goal{}
	}
	if snap.Transactions == nil {
		snap.Transactions = []model.SavingTransaction{}
	}
	if snap.Reminders == nil {
		snap.Reminders = []model.ReminderItem{}
	}
	for i := range snap.Goals {
		if snap.Goals[i].CreatedAt == 0 {
			snap.Goals[i].CreatedAt = now
		}
		if snap.Goals[i].UpdatedAt == 0 {
			snap.Goals[i].UpdatedAt = snap.Goals[i].CreatedAt
		}
	}
	for i := range snap.Transactions {
		if snap.Transactions[i].CreatedAt == 0 {
			snap.Transactions[i].CreatedAt = now
		}
		if snap.Transactions[i].UpdatedAt == 0 {
			snap.Transactions[i].UpdatedAt = snap.Transactions[i].CreatedAt
		}
	}
	for i := range snap.Reminders {
		if snap.Reminders[i].CreatedAt == 0 {
			snap.Reminders[i].CreatedAt = now
		}
		if snap.Reminders[i].UpdatedAt == 0 {
			snap.Reminders[i].UpdatedAt = snap.Reminders[i].CreatedAt
		}
		if snap.Reminders[i].RepeatDays == nil {
			snap.Reminders[i].RepeatDays = []int{}
		}
	}
	return snap, nil
}
