package pdf

import (
	"bytes"
	"testing"
	"time"

	"id.pundi.desktop/internal/model"
)

func TestGenerateReportProducesValidPDF(t *testing.T) {
	now := time.Date(2026, 12, 1, 10, 0, 0, 0, time.UTC)
	goals := []model.GoalWithStats{
		{
			Goal: model.Goal{
				ID:            "g1",
				Name:          "Dana Darurat",
				TargetAmount:  5_000_000,
				PlanAmount:    100_000,
				PlanFrequency: "WEEKLY",
			},
			CollectedAmount: 1_500_000,
			RemainingAmount: 3_500_000,
			ProgressPercent: 30,
			EstimatedLabel:  "35 Minggu Lagi",
		},
	}
	txs := []model.SavingTransaction{
		{
			ID:           "t1",
			GoalID:       "g1",
			Type:         "DEPOSIT",
			Amount:       1_500_000,
			Note:         "Setoran awal",
			DateEpochDay: 20788,
		},
	}

	out := GenerateReport(goals, txs, "Ringkasan Semua Celengan", now)
	if !bytes.HasPrefix(out, []byte("%PDF-1.4\n")) {
		t.Fatalf("missing PDF header")
	}
	if !bytes.Contains(out, []byte("%%EOF")) {
		t.Fatalf("missing %%EOF trailer")
	}
	if !bytes.Contains(out, []byte("Dana Darurat")) {
		t.Fatalf("missing goal name in PDF")
	}
}
