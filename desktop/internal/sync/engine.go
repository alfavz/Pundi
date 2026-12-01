package sync

import (
	"crypto/sha256"
	"encoding/hex"
	"encoding/json"
	"sort"

	"id.pundi.desktop/internal/model"
)

type SyncDecision string

const (
	DecisionNoOp         SyncDecision = "NO_OP"
	DecisionPullOnly     SyncDecision = "PULL_ONLY"
	DecisionPushOnly     SyncDecision = "PUSH_ONLY"
	DecisionMergeAndPush SyncDecision = "MERGE_AND_PUSH"
)

type MergeResult struct {
	Snapshot     model.SyncSnapshot
	ChangedLocal bool
}

type ImageDiff struct {
	ToUpload   []string
	ToDownload []string
}

func CanonicalJSON(snap model.SyncSnapshot) (string, error) {
	goals := make([]model.Goal, len(snap.Goals))
	copy(goals, snap.Goals)
	sort.Slice(goals, func(i, j int) bool { return goals[i].ID < goals[j].ID })

	txs := make([]model.SavingTransaction, len(snap.Transactions))
	copy(txs, snap.Transactions)
	sort.Slice(txs, func(i, j int) bool { return txs[i].ID < txs[j].ID })

	rems := make([]model.ReminderItem, len(snap.Reminders))
	copy(rems, snap.Reminders)
	for i := range rems {
		days := make([]int, len(rems[i].RepeatDays))
		copy(days, rems[i].RepeatDays)
		sort.Ints(days)
		rems[i].RepeatDays = days
	}
	sort.Slice(rems, func(i, j int) bool { return rems[i].ID < rems[j].ID })

	canon := model.SyncSnapshot{
		SchemaVersion: 2,
		Goals:         goals,
		Transactions:  txs,
		Reminders:     rems,
	}
	b, err := json.Marshal(canon)
	if err != nil {
		return "", err
	}
	return string(b), nil
}

func SHA256Hex(text string) string {
	sum := sha256.Sum256([]byte(text))
	return hex.EncodeToString(sum[:])
}

func DecideSyncAction(localHash, lastLocalHash, lastRemoteHash, remoteHash string, isDirty bool) SyncDecision {
	if remoteHash == "" {
		return DecisionPushOnly
	}
	if !isDirty && localHash == lastLocalHash && remoteHash == lastRemoteHash {
		return DecisionNoOp
	}
	if !isDirty && localHash == lastLocalHash && remoteHash != lastRemoteHash {
		return DecisionPullOnly
	}
	if isDirty && remoteHash == lastRemoteHash {
		return DecisionPushOnly
	}
	if localHash == remoteHash {
		return DecisionNoOp
	}
	return DecisionMergeAndPush
}

func Merge(local, remote model.SyncSnapshot) (MergeResult, error) {
	goalMap := make(map[string]model.Goal, len(local.Goals)+len(remote.Goals))
	for _, g := range local.Goals {
		goalMap[g.ID] = g
	}
	for _, rg := range remote.Goals {
		if lg, ok := goalMap[rg.ID]; !ok || isRemoteNewer(lg.UpdatedAt, lg.DeletedAt, rg.UpdatedAt, rg.DeletedAt) {
			goalMap[rg.ID] = rg
		}
	}
	mergedGoals := make([]model.Goal, 0, len(goalMap))
	validGoalIDs := make(map[string]struct{}, len(goalMap))
	for _, g := range goalMap {
		mergedGoals = append(mergedGoals, g)
		validGoalIDs[g.ID] = struct{}{}
	}
	sort.Slice(mergedGoals, func(i, j int) bool { return mergedGoals[i].ID < mergedGoals[j].ID })

	txMap := make(map[string]model.SavingTransaction, len(local.Transactions)+len(remote.Transactions))
	for _, t := range local.Transactions {
		if _, ok := validGoalIDs[t.GoalID]; ok {
			txMap[t.ID] = t
		}
	}
	for _, rt := range remote.Transactions {
		if _, ok := validGoalIDs[rt.GoalID]; !ok {
			continue
		}
		if lt, ok := txMap[rt.ID]; !ok || isRemoteNewer(lt.UpdatedAt, lt.DeletedAt, rt.UpdatedAt, rt.DeletedAt) {
			txMap[rt.ID] = rt
		}
	}
	mergedTxs := make([]model.SavingTransaction, 0, len(txMap))
	for _, t := range txMap {
		mergedTxs = append(mergedTxs, t)
	}
	sort.Slice(mergedTxs, func(i, j int) bool { return mergedTxs[i].ID < mergedTxs[j].ID })

	remMap := make(map[string]model.ReminderItem, len(local.Reminders)+len(remote.Reminders))
	for _, r := range local.Reminders {
		if r.GoalID == nil {
			remMap[r.ID] = r
		} else if _, ok := validGoalIDs[*r.GoalID]; ok {
			remMap[r.ID] = r
		}
	}
	for _, rr := range remote.Reminders {
		if rr.GoalID != nil {
			if _, ok := validGoalIDs[*rr.GoalID]; !ok {
				continue
			}
		}
		if lr, ok := remMap[rr.ID]; !ok || isRemoteNewer(lr.UpdatedAt, lr.DeletedAt, rr.UpdatedAt, rr.DeletedAt) {
			remMap[rr.ID] = rr
		}
	}
	mergedRems := make([]model.ReminderItem, 0, len(remMap))
	for _, r := range remMap {
		mergedRems = append(mergedRems, r)
	}
	sort.Slice(mergedRems, func(i, j int) bool { return mergedRems[i].ID < mergedRems[j].ID })

	merged := model.SyncSnapshot{
		SchemaVersion: 2,
		Goals:         mergedGoals,
		Transactions:  mergedTxs,
		Reminders:     mergedRems,
	}
	localCanon, err := CanonicalJSON(local)
	if err != nil {
		return MergeResult{}, err
	}
	mergedCanon, err := CanonicalJSON(merged)
	if err != nil {
		return MergeResult{}, err
	}
	return MergeResult{
		Snapshot:     merged,
		ChangedLocal: localCanon != mergedCanon,
	}, nil
}

func DiffImages(goals []model.Goal, localHashes, remoteHashes map[string]struct{}) ImageDiff {
	active := make(map[string]struct{})
	for _, g := range goals {
		if g.DeletedAt == nil && g.ImageHash != nil && *g.ImageHash != "" {
			active[*g.ImageHash] = struct{}{}
		}
	}
	var diff ImageDiff
	for h := range active {
		_, inLocal := localHashes[h]
		_, inRemote := remoteHashes[h]
		if inLocal && !inRemote {
			diff.ToUpload = append(diff.ToUpload, h)
		} else if !inLocal && inRemote {
			diff.ToDownload = append(diff.ToDownload, h)
		}
	}
	sort.Strings(diff.ToUpload)
	sort.Strings(diff.ToDownload)
	return diff
}

func isRemoteNewer(localUpdated int64, localDeleted *int64, remoteUpdated int64, remoteDeleted *int64) bool {
	if remoteUpdated != localUpdated {
		return remoteUpdated > localUpdated
	}
	return remoteDeleted != nil && localDeleted == nil
}
