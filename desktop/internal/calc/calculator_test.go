package calc

import (
	"testing"
	"time"

	"id.pundi.desktop/internal/model"
)

func TestFormatRupiah(t *testing.T) {
	cases := map[int64]string{
		0:         "Rp0",
		500:       "Rp500",
		300000:    "Rp300.000",
		12500000:  "Rp12.500.000",
		-50000:    "-Rp50.000",
	}
	for input, want := range cases {
		if got := FormatRupiah(input); got != want {
			t.Fatalf("FormatRupiah(%d) = %q, want %q", input, got, want)
		}
	}
}

func TestComputeGoalStatsAndSorting(t *testing.T) {
	today := time.Date(2026, 12, 1, 0, 0, 0, 0, time.UTC)
	delTime := int64(2000)

	g1 := model.Goal{ID: "g1", Name: "Kamera", TargetAmount: 1_000_000, PlanAmount: 100_000, PlanFrequency: "WEEKLY", CreatedAt: 1000}
	g2 := model.Goal{ID: "g2", Name: "Alpha", TargetAmount: 2_000_000, PlanAmount: 50_000, PlanFrequency: "DAILY", CreatedAt: 2000}

	txs1 := []model.SavingTransaction{
		{ID: "t1", GoalID: "g1", Type: "DEPOSIT", Amount: 400_000},
		{ID: "t2", GoalID: "g1", Type: "WITHDRAWAL", Amount: 100_000},
		{ID: "t3", GoalID: "g1", Type: "DEPOSIT", Amount: 500_000, DeletedAt: &delTime},
	}

	stats1 := ComputeGoalStats(g1, txs1, 1, true, today)
	if stats1.CollectedAmount != 300_000 || stats1.RemainingAmount != 700_000 {
		t.Fatalf("unexpected collected/remaining: %+v", stats1)
	}
	if stats1.ProgressPercent != 30 || stats1.TransactionCount != 2 {
		t.Fatalf("unexpected progress/txCount: %+v", stats1)
	}
	if stats1.EstimatedLabel != "7 Minggu Lagi" {
		t.Fatalf("unexpected estimated label: %q", stats1.EstimatedLabel)
	}

	stats2 := ComputeGoalStats(g2, nil, 0, false, today)
	byName := SortGoals([]model.GoalWithStats{stats1, stats2}, "NAME", "ASC")
	if byName[0].Goal.Name != "Alpha" {
		t.Fatalf("expected Alpha first on NAME ASC, got %q", byName[0].Goal.Name)
	}
	byCollected := SortGoals([]model.GoalWithStats{stats2, stats1}, "COLLECTED", "DESC")
	if byCollected[0].Goal.ID != "g1" {
		t.Fatalf("expected g1 first on COLLECTED DESC, got %q", byCollected[0].Goal.ID)
	}
}
