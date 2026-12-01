package calc

import (
	"fmt"
	"math"
	"sort"
	"strings"
	"time"

	"id.pundi.desktop/internal/model"
)

var (
	monthsShort = []string{"Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"}
	monthsLong  = []string{"Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember"}
	daysLong    = []string{"Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"}
)

func ComputeGoalStats(
	goal model.Goal,
	txs []model.SavingTransaction,
	activeReminderCount int,
	hasLocalImage bool,
	today time.Time,
) model.GoalWithStats {
	var deposits, withdrawals int64
	for _, tx := range txs {
		if tx.DeletedAt != nil {
			continue
		}
		if tx.Type == "DEPOSIT" {
			deposits += tx.Amount
		} else {
			withdrawals += tx.Amount
		}
	}
	collected := deposits - withdrawals
	if collected < 0 {
		collected = 0
	}
	remaining := goal.TargetAmount - collected
	if remaining < 0 {
		remaining = 0
	}
	fraction := 1.0
	percent := 100
	if goal.TargetAmount > 0 {
		fraction = float64(collected) / float64(goal.TargetAmount)
		if fraction < 0 {
			fraction = 0
		} else if fraction > 1 {
			fraction = 1
		}
		percent = int((collected * 100) / goal.TargetAmount)
		if percent < 0 {
			percent = 0
		} else if percent > 100 {
			percent = 100
		}
	}

	var estDay *int64
	if d := EstimateTargetDate(remaining, goal.PlanAmount, goal.PlanFrequency, today); d != nil {
		v := ToEpochDay(*d)
		estDay = &v
	}
	estLabel := "Target Tercapai"
	if !goal.IsArchivedCompleted && remaining > 0 {
		estLabel = EstimateRemainingLabel(remaining, goal.PlanAmount, goal.PlanFrequency)
	}

	activeTxCount := 0
	for _, tx := range txs {
		if tx.DeletedAt == nil {
			activeTxCount++
		}
	}

	return model.GoalWithStats{
		Goal:                        goal,
		CollectedAmount:             collected,
		RemainingAmount:             remaining,
		ProgressPercent:             percent,
		ProgressFraction:            fraction,
		EstimatedLabel:              estLabel,
		EstimatedCompletionEpochDay: estDay,
		TransactionCount:            activeTxCount,
		ActiveReminderCount:         activeReminderCount,
		HasLocalImage:               hasLocalImage,
	}
}

func EstimateRemainingLabel(remaining, planAmount int64, freq string) string {
	if remaining <= 0 {
		return "Target Tercapai"
	}
	if planAmount <= 0 {
		return "Atur nominal pengisian"
	}
	periods := int64(math.Ceil(float64(remaining) / float64(planAmount)))
	unit := "Hari"
	switch freq {
	case "WEEKLY":
		unit = "Minggu"
	case "MONTHLY":
		unit = "Bulan"
	}
	return fmt.Sprintf("%d %s Lagi", periods, unit)
}

func EstimateTargetDate(remaining, planAmount int64, freq string, today time.Time) *time.Time {
	base := time.Date(today.Year(), today.Month(), today.Day(), 0, 0, 0, 0, time.UTC)
	if remaining <= 0 {
		return &base
	}
	if planAmount <= 0 {
		return nil
	}
	periods := int(math.Ceil(float64(remaining) / float64(planAmount)))
	if periods > 36500 {
		periods = 36500
	}
	var target time.Time
	switch freq {
	case "WEEKLY":
		target = base.AddDate(0, 0, periods*7)
	case "MONTHLY":
		target = base.AddDate(0, periods, 0)
	default:
		target = base.AddDate(0, 0, periods)
	}
	return &target
}

func SortGoals(items []model.GoalWithStats, field, direction string) []model.GoalWithStats {
	out := make([]model.GoalWithStats, len(items))
	copy(out, items)
	asc := direction == "ASC"
	sort.SliceStable(out, func(i, j int) bool {
		a, b := out[i], out[j]
		var cmp int
		switch field {
		case "NAME":
			cmp = strings.Compare(strings.ToLower(a.Goal.Name), strings.ToLower(b.Goal.Name))
		case "TARGET":
			cmp = cmpInt64(a.Goal.TargetAmount, b.Goal.TargetAmount)
		case "PLAN_AMOUNT":
			cmp = cmpInt64(a.Goal.PlanAmount, b.Goal.PlanAmount)
		case "COLLECTED":
			cmp = cmpInt64(a.CollectedAmount, b.CollectedAmount)
		default: // CREATED_AT
			cmp = cmpInt64(a.Goal.CreatedAt, b.Goal.CreatedAt)
		}
		if !asc {
			cmp = -cmp
		}
		if cmp != 0 {
			return cmp < 0
		}
		return a.Goal.CreatedAt < b.Goal.CreatedAt
	})
	return out
}

func cmpInt64(a, b int64) int {
	if a < b {
		return -1
	}
	if a > b {
		return 1
	}
	return 0
}

func FormatRupiah(amount int64) string {
	neg := amount < 0
	abs := amount
	if neg {
		abs = -abs
	}
	raw := fmt.Sprintf("%d", abs)
	if len(raw) <= 3 {
		if neg {
			return "-Rp" + raw
		}
		return "Rp" + raw
	}
	var parts []byte
	cnt := 0
	for i := len(raw) - 1; i >= 0; i-- {
		if cnt == 3 {
			parts = append(parts, '.')
			cnt = 0
		}
		parts = append(parts, raw[i])
		cnt++
	}
	for l, r := 0, len(parts)-1; l < r; l, r = l+1, r-1 {
		parts[l], parts[r] = parts[r], parts[l]
	}
	if neg {
		return "-Rp" + string(parts)
	}
	return "Rp" + string(parts)
}

func ToEpochDay(t time.Time) int64 {
	utc := time.Date(t.Year(), t.Month(), t.Day(), 0, 0, 0, 0, time.UTC)
	return utc.Unix() / 86400
}

func FromEpochDay(epochDay int64) time.Time {
	return time.Unix(epochDay*86400, 0).UTC()
}

func FormatIndonesianDate(epochDay int64) string {
	d := FromEpochDay(epochDay)
	return fmt.Sprintf("%d %s %d", d.Day(), monthsShort[int(d.Month())-1], d.Year())
}

func FormatIndonesianDateLong(epochDay int64) string {
	d := FromEpochDay(epochDay)
	wd := int(d.Weekday())
	if wd == 0 {
		wd = 7
	}
	return fmt.Sprintf("%s, %d %s %d", daysLong[wd-1], d.Day(), monthsLong[int(d.Month())-1], d.Year())
}
