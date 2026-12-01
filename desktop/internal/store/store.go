package store

import (
	"crypto/rand"
	"crypto/sha256"
	"encoding/hex"
	"encoding/json"
	"errors"
	"fmt"
	"os"
	"path/filepath"
	"sort"
	"strings"
	"sync"
	"time"

	"id.pundi.desktop/internal/calc"
	"id.pundi.desktop/internal/model"
)

type Store struct {
	mu           sync.Mutex
	dataDir      string
	imagesDir    string
	dataFile     string
	settingsFile string
	snapshot     model.SyncSnapshot
	settings     model.AppSettings
}

func DefaultDataDir() (string, error) {
	cfg, err := os.UserConfigDir()
	if err != nil {
		return "", err
	}
	return filepath.Join(cfg, "Pundi"), nil
}

func Open(dataDir string) (*Store, error) {
	imagesDir := filepath.Join(dataDir, "goal_images")
	if err := os.MkdirAll(imagesDir, 0755); err != nil {
		return nil, err
	}
	s := &Store{
		dataDir:      dataDir,
		imagesDir:    imagesDir,
		dataFile:     filepath.Join(dataDir, "pundi-data.json"),
		settingsFile: filepath.Join(dataDir, "settings.json"),
		snapshot: model.SyncSnapshot{
			SchemaVersion: 2,
			Goals:         []model.Goal{},
			Transactions:  []model.SavingTransaction{},
			Reminders:     []model.ReminderItem{},
		},
		settings: model.AppSettings{
			ThemeMode:     "SYSTEM",
			SortField:     "CREATED_AT",
			SortDirection: "DESC",
		},
	}
	if err := s.load(); err != nil {
		return nil, err
	}
	return s, nil
}

func (s *Store) DataDir() string { return s.dataDir }

func (s *Store) State() (goals []model.GoalWithStats, txs []model.SavingTransaction, reminders []model.ReminderItem, settings model.AppSettings) {
	s.mu.Lock()
	defer s.mu.Unlock()
	return s.computeStateLocked()
}

func (s *Store) computeStateLocked() ([]model.GoalWithStats, []model.SavingTransaction, []model.ReminderItem, model.AppSettings) {
	today := time.Now()
	var activeGoals []model.Goal
	for _, g := range s.snapshot.Goals {
		if g.DeletedAt == nil {
			activeGoals = append(activeGoals, g)
		}
	}
	var activeTxs []model.SavingTransaction
	txByGoal := make(map[string][]model.SavingTransaction)
	for _, tx := range s.snapshot.Transactions {
		if tx.DeletedAt == nil {
			activeTxs = append(activeTxs, tx)
			txByGoal[tx.GoalID] = append(txByGoal[tx.GoalID], tx)
		}
	}
	sort.Slice(activeTxs, func(i, j int) bool {
		if activeTxs[i].DateEpochDay != activeTxs[j].DateEpochDay {
			return activeTxs[i].DateEpochDay > activeTxs[j].DateEpochDay
		}
		return activeTxs[i].CreatedAt > activeTxs[j].CreatedAt
	})

	var activeRems []model.ReminderItem
	remCounts := make(map[string]int)
	for _, r := range s.snapshot.Reminders {
		if r.DeletedAt == nil {
			activeRems = append(activeRems, r)
			if r.IsEnabled && r.GoalID != nil {
				remCounts[*r.GoalID]++
			}
		}
	}
	sort.Slice(activeRems, func(i, j int) bool {
		if activeRems[i].Hour != activeRems[j].Hour {
			return activeRems[i].Hour < activeRems[j].Hour
		}
		return activeRems[i].Minute < activeRems[j].Minute
	})

	stats := make([]model.GoalWithStats, 0, len(activeGoals))
	for _, g := range activeGoals {
		hasImg := false
		if g.ImageHash != nil && *g.ImageHash != "" {
			if _, err := os.Stat(s.imagePath(*g.ImageHash)); err == nil {
				hasImg = true
			}
		}
		stats = append(stats, calc.ComputeGoalStats(g, txByGoal[g.ID], remCounts[g.ID], hasImg, today))
	}
	stats = calc.SortGoals(stats, s.settings.SortField, s.settings.SortDirection)

	return stats, nonNil(activeTxs), nonNil(activeRems), s.settings
}

func (s *Store) SaveGoal(g model.Goal) (model.Goal, error) {
	s.mu.Lock()
	defer s.mu.Unlock()

	now := time.Now().UnixMilli()
	if g.ID == "" {
		g.ID = newUUID()
		g.CreatedAt = now
	}
	if g.CreatedAt == 0 {
		g.CreatedAt = now
	}
	g.UpdatedAt = now
	g.DeletedAt = nil
	if g.PresetIcon == "" {
		g.PresetIcon = "PIGGY"
	}
	if g.PresetTint == "" {
		g.PresetTint = "SAGE"
	}
	if g.PlanFrequency == "" {
		g.PlanFrequency = "DAILY"
	}

	net := s.netCollectedLocked(g.ID)
	shouldComplete := net >= g.TargetAmount
	g.IsArchivedCompleted = shouldComplete
	if shouldComplete {
		if g.CompletedAt == nil {
			g.CompletedAt = &now
		}
	} else {
		g.CompletedAt = nil
	}

	found := false
	for i := range s.snapshot.Goals {
		if s.snapshot.Goals[i].ID == g.ID {
			s.snapshot.Goals[i] = g
			found = true
			break
		}
	}
	if !found {
		s.snapshot.Goals = append(s.snapshot.Goals, g)
	}
	s.settings.IsDirty = true
	s.pruneUnusedImagesLocked()
	return g, s.saveAllLocked()
}

func (s *Store) SetGoalCompletedManual(goalID string, completed bool) error {
	s.mu.Lock()
	defer s.mu.Unlock()
	now := time.Now().UnixMilli()
	for i := range s.snapshot.Goals {
		if s.snapshot.Goals[i].ID == goalID && s.snapshot.Goals[i].DeletedAt == nil {
			s.snapshot.Goals[i].IsArchivedCompleted = completed
			s.snapshot.Goals[i].UpdatedAt = now
			if completed {
				s.snapshot.Goals[i].CompletedAt = &now
			} else {
				s.snapshot.Goals[i].CompletedAt = nil
			}
			s.settings.IsDirty = true
			return s.saveAllLocked()
		}
	}
	return errors.New("celengan tidak ditemukan")
}

func (s *Store) DeleteGoal(goalID string) error {
	s.mu.Lock()
	defer s.mu.Unlock()
	now := time.Now().UnixMilli()
	found := false
	for i := range s.snapshot.Goals {
		if s.snapshot.Goals[i].ID == goalID && s.snapshot.Goals[i].DeletedAt == nil {
			s.snapshot.Goals[i].DeletedAt = &now
			s.snapshot.Goals[i].UpdatedAt = now
			s.snapshot.Goals[i].ImageHash = nil
			found = true
			break
		}
	}
	if !found {
		return errors.New("celengan tidak ditemukan")
	}
	for i := range s.snapshot.Transactions {
		if s.snapshot.Transactions[i].GoalID == goalID && s.snapshot.Transactions[i].DeletedAt == nil {
			s.snapshot.Transactions[i].DeletedAt = &now
			s.snapshot.Transactions[i].UpdatedAt = now
		}
	}
	for i := range s.snapshot.Reminders {
		if s.snapshot.Reminders[i].GoalID != nil && *s.snapshot.Reminders[i].GoalID == goalID && s.snapshot.Reminders[i].DeletedAt == nil {
			s.snapshot.Reminders[i].DeletedAt = &now
			s.snapshot.Reminders[i].UpdatedAt = now
		}
	}
	s.settings.IsDirty = true
	s.pruneUnusedImagesLocked()
	return s.saveAllLocked()
}

func (s *Store) SaveTransaction(tx model.SavingTransaction) error {
	s.mu.Lock()
	defer s.mu.Unlock()
	if tx.Amount <= 0 {
		return errors.New("nominal harus lebih dari Rp0")
	}
	goalIdx := -1
	for i := range s.snapshot.Goals {
		if s.snapshot.Goals[i].ID == tx.GoalID && s.snapshot.Goals[i].DeletedAt == nil {
			goalIdx = i
			break
		}
	}
	if goalIdx < 0 {
		return errors.New("celengan tidak ditemukan")
	}

	now := time.Now().UnixMilli()
	if tx.ID == "" {
		tx.ID = newUUID()
		tx.CreatedAt = now
	}
	if tx.CreatedAt == 0 {
		tx.CreatedAt = now
	}
	tx.UpdatedAt = now
	tx.DeletedAt = nil

	var projected int64
	for _, cur := range s.snapshot.Transactions {
		if cur.DeletedAt != nil || cur.GoalID != tx.GoalID || cur.ID == tx.ID {
			continue
		}
		if cur.Type == "DEPOSIT" {
			projected += cur.Amount
		} else {
			projected -= cur.Amount
		}
	}
	if tx.Type == "DEPOSIT" {
		projected += tx.Amount
	} else {
		projected -= tx.Amount
	}
	if projected < 0 {
		return errors.New("nominal penarikan melebihi saldo terkumpul saat ini")
	}

	found := false
	for i := range s.snapshot.Transactions {
		if s.snapshot.Transactions[i].ID == tx.ID {
			s.snapshot.Transactions[i] = tx
			found = true
			break
		}
	}
	if !found {
		s.snapshot.Transactions = append(s.snapshot.Transactions, tx)
	}

	completed := projected >= s.snapshot.Goals[goalIdx].TargetAmount
	if completed != s.snapshot.Goals[goalIdx].IsArchivedCompleted {
		s.snapshot.Goals[goalIdx].IsArchivedCompleted = completed
		s.snapshot.Goals[goalIdx].UpdatedAt = now
		if completed {
			s.snapshot.Goals[goalIdx].CompletedAt = &now
		} else {
			s.snapshot.Goals[goalIdx].CompletedAt = nil
		}
	}

	s.settings.IsDirty = true
	return s.saveAllLocked()
}

func (s *Store) DeleteTransaction(txID string) error {
	s.mu.Lock()
	defer s.mu.Unlock()
	now := time.Now().UnixMilli()
	var goalID string
	for i := range s.snapshot.Transactions {
		if s.snapshot.Transactions[i].ID == txID && s.snapshot.Transactions[i].DeletedAt == nil {
			s.snapshot.Transactions[i].DeletedAt = &now
			s.snapshot.Transactions[i].UpdatedAt = now
			goalID = s.snapshot.Transactions[i].GoalID
			break
		}
	}
	if goalID == "" {
		return errors.New("transaksi tidak ditemukan")
	}
	for i := range s.snapshot.Goals {
		if s.snapshot.Goals[i].ID == goalID && s.snapshot.Goals[i].DeletedAt == nil {
			net := s.netCollectedLocked(goalID)
			completed := net >= s.snapshot.Goals[i].TargetAmount
			if completed != s.snapshot.Goals[i].IsArchivedCompleted {
				s.snapshot.Goals[i].IsArchivedCompleted = completed
				s.snapshot.Goals[i].UpdatedAt = now
				if completed {
					s.snapshot.Goals[i].CompletedAt = &now
				} else {
					s.snapshot.Goals[i].CompletedAt = nil
				}
			}
			break
		}
	}
	s.settings.IsDirty = true
	return s.saveAllLocked()
}

func (s *Store) SaveReminder(rem model.ReminderItem) error {
	s.mu.Lock()
	defer s.mu.Unlock()
	now := time.Now().UnixMilli()
	if rem.ID == "" {
		rem.ID = newUUID()
		rem.CreatedAt = now
		rem.RequestCode = int(now & 0x7FFFFFFF)
	}
	if rem.CreatedAt == 0 {
		rem.CreatedAt = now
	}
	if rem.RequestCode <= 0 {
		rem.RequestCode = int(now & 0x7FFFFFFF)
	}
	if rem.RepeatDays == nil {
		rem.RepeatDays = []int{}
	}
	rem.UpdatedAt = now
	rem.DeletedAt = nil

	found := false
	for i := range s.snapshot.Reminders {
		if s.snapshot.Reminders[i].ID == rem.ID {
			s.snapshot.Reminders[i] = rem
			found = true
			break
		}
	}
	if !found {
		s.snapshot.Reminders = append(s.snapshot.Reminders, rem)
	}
	s.settings.IsDirty = true
	return s.saveAllLocked()
}

func (s *Store) ToggleReminder(id string, enabled bool) error {
	s.mu.Lock()
	defer s.mu.Unlock()
	now := time.Now().UnixMilli()
	for i := range s.snapshot.Reminders {
		if s.snapshot.Reminders[i].ID == id && s.snapshot.Reminders[i].DeletedAt == nil {
			s.snapshot.Reminders[i].IsEnabled = enabled
			s.snapshot.Reminders[i].UpdatedAt = now
			s.settings.IsDirty = true
			return s.saveAllLocked()
		}
	}
	return errors.New("pengingat tidak ditemukan")
}

func (s *Store) DeleteReminder(id string) error {
	s.mu.Lock()
	defer s.mu.Unlock()
	now := time.Now().UnixMilli()
	for i := range s.snapshot.Reminders {
		if s.snapshot.Reminders[i].ID == id && s.snapshot.Reminders[i].DeletedAt == nil {
			s.snapshot.Reminders[i].DeletedAt = &now
			s.snapshot.Reminders[i].UpdatedAt = now
			s.settings.IsDirty = true
			return s.saveAllLocked()
		}
	}
	return errors.New("pengingat tidak ditemukan")
}

func (s *Store) UpdatePreferences(theme, sortField, sortDir string) error {
	s.mu.Lock()
	defer s.mu.Unlock()
	if theme != "" {
		s.settings.ThemeMode = theme
	}
	if sortField != "" {
		s.settings.SortField = sortField
	}
	if sortDir != "" {
		s.settings.SortDirection = sortDir
	}
	return s.saveSettingsLocked()
}

func (s *Store) UpdateCustomOAuth(clientID, secret string) error {
	s.mu.Lock()
	defer s.mu.Unlock()
	trimmedID := strings.TrimSpace(clientID)
	trimmedSecret := strings.TrimSpace(secret)
	s.settings.CustomClientID = trimmedID
	if trimmedID == "" {
		s.settings.CustomSecret = ""
	} else if trimmedSecret != "" {
		s.settings.CustomSecret = trimmedSecret
	}
	return s.saveSettingsLocked()
}

func (s *Store) SaveUploadedImageBytes(rawBytes []byte) (string, error) {
	sum := sha256.Sum256(rawBytes)
	hash := hex.EncodeToString(sum[:])
	dst := s.imagePath(hash)
	if _, err := os.Stat(dst); err != nil {
		if err := os.WriteFile(dst, rawBytes, 0644); err != nil {
			return "", err
		}
	}
	return hash, nil
}

func (s *Store) ReadImageByHash(hash string) ([]byte, error) {
	if !isValidHash(hash) {
		return nil, errors.New("invalid hash")
	}
	return os.ReadFile(s.imagePath(hash))
}

func (s *Store) SaveImageByHash(hash string, raw []byte) error {
	if !isValidHash(hash) {
		return errors.New("invalid hash")
	}
	return os.WriteFile(s.imagePath(hash), raw, 0644)
}

func (s *Store) ExportBackupJSON() ([]byte, error) {
	s.mu.Lock()
	defer s.mu.Unlock()
	var goals []model.Goal
	valid := make(map[string]struct{})
	for _, g := range s.snapshot.Goals {
		if g.DeletedAt == nil {
			goals = append(goals, g)
			valid[g.ID] = struct{}{}
		}
	}
	var txs []model.SavingTransaction
	for _, t := range s.snapshot.Transactions {
		if _, ok := valid[t.GoalID]; ok && t.DeletedAt == nil {
			txs = append(txs, t)
		}
	}
	var rems []model.ReminderItem
	for _, r := range s.snapshot.Reminders {
		if r.DeletedAt == nil && (r.GoalID == nil || hasKey(valid, *r.GoalID)) {
			rems = append(rems, r)
		}
	}
	payload := model.SyncSnapshot{
		App:           "Pundi",
		SchemaVersion: 2,
		ExportedAt:    time.Now().UnixMilli(),
		Goals:         nonNil(goals),
		Transactions:  nonNil(txs),
		Reminders:     nonNil(rems),
	}
	return json.MarshalIndent(payload, "", "  ")
}

func (s *Store) RestoreBackupJSON(raw []byte) (int, error) {
	snap, err := DecodeSnapshot(raw)
	if err != nil {
		return 0, err
	}
	s.mu.Lock()
	defer s.mu.Unlock()
	s.snapshot = snap
	s.settings.IsDirty = true
	s.pruneUnusedImagesLocked()
	if err := s.saveAllLocked(); err != nil {
		return 0, err
	}
	active := 0
	for _, g := range snap.Goals {
		if g.DeletedAt == nil {
			active++
		}
	}
	return active, nil
}

func (s *Store) SnapshotAndSettings() (model.SyncSnapshot, model.AppSettings) {
	s.mu.Lock()
	defer s.mu.Unlock()
	return cloneSnapshot(s.snapshot), s.settings
}

func (s *Store) LocalImageHashes() map[string]struct{} {
	s.mu.Lock()
	defer s.mu.Unlock()
	out := make(map[string]struct{})
	entries, err := os.ReadDir(s.imagesDir)
	if err != nil {
		return out
	}
	for _, e := range entries {
		name := e.Name()
		if strings.HasPrefix(name, "img_") && strings.HasSuffix(name, ".jpg") {
			h := strings.TrimSuffix(strings.TrimPrefix(name, "img_"), ".jpg")
			if isValidHash(h) {
				out[h] = struct{}{}
			}
		}
	}
	return out
}

func (s *Store) ApplySyncedSnapshot(snap model.SyncSnapshot, syncedHash, lastRemoteHash, driveFileID string, syncedAt int64, applyData bool) error {
	s.mu.Lock()
	defer s.mu.Unlock()
	if applyData {
		s.snapshot = snap
		s.pruneUnusedImagesLocked()
		if err := s.saveDataLocked(); err != nil {
			return err
		}
	}
	s.settings.DriveConnected = true
	s.settings.LastSyncedHash = syncedHash
	s.settings.LastRemoteHash = lastRemoteHash
	s.settings.DriveFileID = driveFileID
	s.settings.LastSyncedAt = &syncedAt
	s.settings.IsDirty = false
	return s.saveSettingsLocked()
}

func (s *Store) DisconnectDrive() error {
	s.mu.Lock()
	defer s.mu.Unlock()
	s.settings.DriveConnected = false
	s.settings.IsDirty = false
	s.settings.LastSyncedAt = nil
	s.settings.LastSyncedHash = ""
	s.settings.LastRemoteHash = ""
	s.settings.DriveFileID = ""
	return s.saveSettingsLocked()
}

func DecodeSnapshot(raw []byte) (model.SyncSnapshot, error) {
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

func (s *Store) load() error {
	if raw, err := os.ReadFile(s.dataFile); err == nil {
		if snap, decErr := DecodeSnapshot(raw); decErr == nil {
			s.snapshot = snap
		}
	}
	if raw, err := os.ReadFile(s.settingsFile); err == nil {
		_ = json.Unmarshal(raw, &s.settings)
	}
	if s.settings.ThemeMode == "" {
		s.settings.ThemeMode = "SYSTEM"
	}
	if s.settings.SortField == "" {
		s.settings.SortField = "CREATED_AT"
	}
	if s.settings.SortDirection == "" {
		s.settings.SortDirection = "DESC"
	}
	return nil
}

func (s *Store) saveAllLocked() error {
	if err := s.saveDataLocked(); err != nil {
		return err
	}
	return s.saveSettingsLocked()
}

func (s *Store) saveDataLocked() error {
	s.snapshot.SchemaVersion = 2
	b, err := json.MarshalIndent(s.snapshot, "", "  ")
	if err != nil {
		return err
	}
	return writeFileAtomic(s.dataFile, b)
}

func (s *Store) saveSettingsLocked() error {
	b, err := json.MarshalIndent(s.settings, "", "  ")
	if err != nil {
		return err
	}
	return writeFileAtomic(s.settingsFile, b)
}

func (s *Store) netCollectedLocked(goalID string) int64 {
	var net int64
	for _, tx := range s.snapshot.Transactions {
		if tx.DeletedAt != nil || tx.GoalID != goalID {
			continue
		}
		if tx.Type == "DEPOSIT" {
			net += tx.Amount
		} else {
			net -= tx.Amount
		}
	}
	if net < 0 {
		return 0
	}
	return net
}

func (s *Store) pruneUnusedImagesLocked() {
	active := make(map[string]struct{})
	for _, g := range s.snapshot.Goals {
		if g.DeletedAt == nil && g.ImageHash != nil && *g.ImageHash != "" {
			active[*g.ImageHash] = struct{}{}
		}
	}
	entries, err := os.ReadDir(s.imagesDir)
	if err != nil {
		return
	}
	for _, e := range entries {
		name := e.Name()
		if strings.HasPrefix(name, "img_") && strings.HasSuffix(name, ".jpg") {
			h := strings.TrimSuffix(strings.TrimPrefix(name, "img_"), ".jpg")
			if _, ok := active[h]; !ok {
				_ = os.Remove(filepath.Join(s.imagesDir, name))
			}
		}
	}
}

func (s *Store) imagePath(hash string) string {
	return filepath.Join(s.imagesDir, "img_"+strings.ToLower(hash)+".jpg")
}

func writeFileAtomic(path string, data []byte) error {
	tmp := path + ".tmp"
	if err := os.WriteFile(tmp, data, 0644); err != nil {
		return err
	}
	return os.Rename(tmp, path)
}

func newUUID() string {
	var b [16]byte
	_, _ = rand.Read(b[:])
	b[6] = (b[6] & 0x0f) | 0x40
	b[8] = (b[8] & 0x3f) | 0x80
	return fmt.Sprintf("%x-%x-%x-%x-%x", b[0:4], b[4:6], b[6:8], b[8:10], b[10:16])
}

func isValidHash(h string) bool {
	if len(h) != 64 {
		return false
	}
	for _, r := range h {
		if !((r >= '0' && r <= '9') || (r >= 'a' && r <= 'f') || (r >= 'A' && r <= 'F')) {
			return false
		}
	}
	return true
}

func hasKey(m map[string]struct{}, k string) bool {
	_, ok := m[k]
	return ok
}

func nonNil[T any](s []T) []T {
	if s == nil {
		return []T{}
	}
	return s
}

func cloneSnapshot(in model.SyncSnapshot) model.SyncSnapshot {
	out := model.SyncSnapshot{
		SchemaVersion: in.SchemaVersion,
		Goals:         append([]model.Goal{}, in.Goals...),
		Transactions:  append([]model.SavingTransaction{}, in.Transactions...),
		Reminders:     append([]model.ReminderItem{}, in.Reminders...),
	}
	return out
}
