package sync

import (
	"testing"

	"id.pundi.desktop/internal/model"
)

func strPtr(s string) *string { return &s }
func i64Ptr(v int64) *int64  { return &v }

func makeGoal(id, name string, updatedAt int64, deletedAt *int64, imageHash *string) model.Goal {
	return model.Goal{
		ID:            id,
		Name:          name,
		TargetAmount:  1_000_000,
		PlanAmount:    25_000,
		PlanFrequency: "DAILY",
		ImageHash:     imageHash,
		PresetIcon:    "PIGGY",
		PresetTint:    "SAGE",
		CreatedAt:     1000,
		UpdatedAt:     updatedAt,
		DeletedAt:     deletedAt,
	}
}

func makeTx(id, goalID string, amount, updatedAt int64, deletedAt *int64) model.SavingTransaction {
	return model.SavingTransaction{
		ID:           id,
		GoalID:       goalID,
		Type:         "DEPOSIT",
		Amount:       amount,
		Note:         "",
		DateEpochDay: 20500,
		CreatedAt:    1000,
		UpdatedAt:    updatedAt,
		DeletedAt:    deletedAt,
	}
}

func TestDecideSyncAction(t *testing.T) {
	if got := DecideSyncAction("h1", "", "", "", false); got != DecisionPushOnly {
		t.Fatalf("expected PUSH_ONLY when remote empty, got %s", got)
	}
	if got := DecideSyncAction("h1", "h1", "r1", "r1", false); got != DecisionNoOp {
		t.Fatalf("expected NO_OP when clean and both local/remote match last synced, got %s", got)
	}
	if got := DecideSyncAction("h1", "h1", "r1", "r2", false); got != DecisionPullOnly {
		t.Fatalf("expected PULL_ONLY when remote changed cleanly, got %s", got)
	}
	if got := DecideSyncAction("h2", "h1", "r1", "r1", true); got != DecisionPushOnly {
		t.Fatalf("expected PUSH_ONLY when dirty locally and remote unchanged, got %s", got)
	}
	if got := DecideSyncAction("h2", "h1", "r1", "r2", true); got != DecisionMergeAndPush {
		t.Fatalf("expected MERGE_AND_PUSH on conflict, got %s", got)
	}
}

func TestMergeLWWAndTombstones(t *testing.T) {
	local := model.SyncSnapshot{
		Goals: []model.Goal{
			makeGoal("g1", "Kamera Lama", 1000, nil, nil),
			makeGoal("g2", "Laptop PC", 2000, nil, nil),
			makeGoal("g3", "Dihapus PC", 3000, i64Ptr(3000), nil),
		},
		Transactions: []model.SavingTransaction{
			makeTx("t1", "g1", 50_000, 1500, nil),
			makeTx("t2", "g2", 100_000, 2100, nil),
		},
		Reminders: []model.ReminderItem{},
	}
	remote := model.SyncSnapshot{
		Goals: []model.Goal{
			makeGoal("g1", "Kamera Baru HP", 2500, nil, nil),
			makeGoal("g3", "Masih Ada HP", 1200, nil, nil),
			makeGoal("g4", "Liburan HP", 2200, nil, nil),
		},
		Transactions: []model.SavingTransaction{
			makeTx("t1", "g1", 50_000, 1500, nil),
			makeTx("t3", "g4", 75_000, 2300, nil),
		},
		Reminders: []model.ReminderItem{},
	}

	res, err := Merge(local, remote)
	if err != nil {
		t.Fatalf("Merge failed: %v", err)
	}
	if !res.ChangedLocal {
		t.Fatalf("expected ChangedLocal to be true")
	}

	byID := make(map[string]model.Goal)
	for _, g := range res.Snapshot.Goals {
		byID[g.ID] = g
	}
	if byID["g1"].Name != "Kamera Baru HP" {
		t.Fatalf("expected LWW to pick g1 from remote, got %q", byID["g1"].Name)
	}
	if byID["g2"].Name != "Laptop PC" {
		t.Fatalf("expected g2 preserved, got %q", byID["g2"].Name)
	}
	if byID["g3"].DeletedAt == nil {
		t.Fatalf("expected g3 tombstone to win over older active remote goal")
	}
	if byID["g4"].Name != "Liburan HP" {
		t.Fatalf("expected g4 pulled from remote")
	}
	if len(res.Snapshot.Transactions) != 3 {
		t.Fatalf("expected 3 merged transactions, got %d", len(res.Snapshot.Transactions))
	}
}

func TestDiffImagesActiveOnly(t *testing.T) {
	hA := "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
	hB := "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
	hDel := "cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc"

	goals := []model.Goal{
		makeGoal("g1", "A", 1000, nil, strPtr(hA)),
		makeGoal("g2", "B", 1000, nil, strPtr(hB)),
		makeGoal("g3", "Del", 1000, i64Ptr(2000), strPtr(hDel)),
	}
	local := map[string]struct{}{hA: {}, hDel: {}}
	remote := map[string]struct{}{hB: {}}

	diff := DiffImages(goals, local, remote)
	if len(diff.ToUpload) != 1 || diff.ToUpload[0] != hA {
		t.Fatalf("expected upload [%s], got %v", hA, diff.ToUpload)
	}
	if len(diff.ToDownload) != 1 || diff.ToDownload[0] != hB {
		t.Fatalf("expected download [%s], got %v", hB, diff.ToDownload)
	}
}
