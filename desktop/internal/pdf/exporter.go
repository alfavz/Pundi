package pdf

import (
	"bytes"
	"fmt"
	"strings"
	"time"

	"id.pundi.desktop/internal/calc"
	"id.pundi.desktop/internal/model"
)

const (
	pageW = 595
	pageH = 842
)

// GenerateReport builds a clean multi-page A4 PDF matching Android's PdfReportExporter layout.
func GenerateReport(
	goals []model.GoalWithStats,
	txs []model.SavingTransaction,
	title string,
	generatedAt time.Time,
) []byte {
	goalNames := make(map[string]string, len(goals))
	for _, g := range goals {
		goalNames[g.Goal.ID] = g.Goal.Name
	}

	var filteredTxs []model.SavingTransaction
	if len(goals) == 1 {
		targetID := goals[0].Goal.ID
		for _, tx := range txs {
			if tx.DeletedAt == nil && tx.GoalID == targetID {
				filteredTxs = append(filteredTxs, tx)
			}
		}
	} else {
		for _, tx := range txs {
			if tx.DeletedAt == nil {
				filteredTxs = append(filteredTxs, tx)
			}
		}
	}

	var pages []string
	var cur bytes.Buffer
	y := 802.0
	pageNo := 1

	startPage := func() {
		cur.Reset()
		y = 802.0
	}
	finishPage := func() {
		fmt.Fprintf(&cur, "0.37 0.40 0.38 rg BT /F1 9 Tf 40 24 Td (%s) Tj ET\n", escPDF("Pundi - Catatan Celengan Offline"))
		fmt.Fprintf(&cur, "0.37 0.40 0.38 rg BT /F1 9 Tf 500 24 Td (Halaman %d) Tj ET\n", pageNo)
		pages = append(pages, cur.String())
		pageNo++
	}
	ensureSpace := func(needed float64) {
		if y-needed < 56.0 {
			finishPage()
			startPage()
		}
	}

	startPage()

	// Sage header banner
	fmt.Fprintf(&cur, "0.176 0.416 0.310 rg 40 %.1f 515 62 re f\n", y-62)
	fmt.Fprintf(&cur, "1 1 1 rg BT /F2 17 Tf 56 %.1f Td (%s) Tj ET\n", y-26, escPDF("Pundi - "+title))
	todayStr := calc.FormatIndonesianDateLong(calc.ToEpochDay(generatedAt))
	fmt.Fprintf(&cur, "0.89 0.94 0.91 rg BT /F1 10 Tf 56 %.1f Td (%s) Tj ET\n", y-46, escPDF("Dicetak pada "+todayStr+" - 100% Catatan Offline"))
	y -= 78

	// Summary box
	var totalCollected, totalTarget int64
	var activeCnt, doneCnt int
	for _, g := range goals {
		totalCollected += g.CollectedAmount
		totalTarget += g.Goal.TargetAmount
		if g.Goal.IsArchivedCompleted {
			doneCnt++
		} else {
			activeCnt++
		}
	}
	fmt.Fprintf(&cur, "0.965 0.953 0.925 rg 40 %.1f 515 54 re f\n", y-54)
	fmt.Fprintf(&cur, "0.878 0.863 0.827 RG 0.8 w 40 %.1f 515 54 re S\n", y-54)
	fmt.Fprintf(&cur, "0.37 0.40 0.38 rg BT /F1 9 Tf 54 %.1f Td (Total Terkumpul) Tj ET\n", y-19)
	fmt.Fprintf(&cur, "0.11 0.12 0.11 rg BT /F2 12 Tf 54 %.1f Td (%s) Tj ET\n", y-38, escPDF(calc.FormatRupiah(totalCollected)))
	fmt.Fprintf(&cur, "0.37 0.40 0.38 rg BT /F1 9 Tf 230 %.1f Td (Total Target) Tj ET\n", y-19)
	fmt.Fprintf(&cur, "0.11 0.12 0.11 rg BT /F2 12 Tf 230 %.1f Td (%s) Tj ET\n", y-38, escPDF(calc.FormatRupiah(totalTarget)))
	fmt.Fprintf(&cur, "0.37 0.40 0.38 rg BT /F1 9 Tf 400 %.1f Td (Status Celengan) Tj ET\n", y-19)
	fmt.Fprintf(&cur, "0.11 0.12 0.11 rg BT /F2 11 Tf 400 %.1f Td (%d Berlangsung, %d Tercapai) Tj ET\n", y-38, activeCnt, doneCnt)
	y -= 74

	fmt.Fprintf(&cur, "0.11 0.12 0.11 rg BT /F2 13 Tf 40 %.1f Td (%s) Tj ET\n", y, escPDF(fmt.Sprintf("Daftar Celengan (%d)", len(goals))))
	y -= 16

	for _, item := range goals {
		ensureSpace(58)
		fmt.Fprintf(&cur, "0.878 0.863 0.827 RG 0.8 w 40 %.1f 515 48 re S\n", y-48)
		status := fmt.Sprintf("%d%%", item.ProgressPercent)
		if item.Goal.IsArchivedCompleted {
			status = "TERCAPAI"
		}
		fmt.Fprintf(&cur, "0.11 0.12 0.11 rg BT /F2 11 Tf 52 %.1f Td (%s) Tj ET\n", y-17, escPDF(truncate(item.Goal.Name, 44)))
		fmt.Fprintf(&cur, "0.176 0.416 0.310 rg BT /F2 11 Tf 490 %.1f Td (%s) Tj ET\n", y-17, escPDF(status))
		info := fmt.Sprintf("Terkumpul %s / %s | Rencana %s",
			calc.FormatRupiah(item.CollectedAmount),
			calc.FormatRupiah(item.Goal.TargetAmount),
			calc.FormatRupiah(item.Goal.PlanAmount),
		)
		fmt.Fprintf(&cur, "0.37 0.40 0.38 rg BT /F1 9 Tf 52 %.1f Td (%s) Tj ET\n", y-31, escPDF(truncate(info, 78)))
		// Progress track & fill
		fmt.Fprintf(&cur, "0.898 0.910 0.886 rg 52 %.1f 490 5 re f\n", y-41)
		fillW := 490.0 * item.ProgressFraction
		if fillW > 2 {
			fmt.Fprintf(&cur, "0.176 0.416 0.310 rg 52 %.1f %.1f 5 re f\n", y-41, fillW)
		}
		y -= 56
	}

	y -= 10
	ensureSpace(44)
	fmt.Fprintf(&cur, "0.11 0.12 0.11 rg BT /F2 13 Tf 40 %.1f Td (%s) Tj ET\n", y, escPDF(fmt.Sprintf("Riwayat Transaksi (%d)", len(filteredTxs))))
	y -= 16

	drawTableHeader := func() {
		fmt.Fprintf(&cur, "0.965 0.953 0.925 rg 40 %.1f 515 18 re f\n", y-18)
		fmt.Fprintf(&cur, "0.11 0.12 0.11 rg BT /F2 9 Tf 46 %.1f Td (Tanggal) Tj ET\n", y-12)
		fmt.Fprintf(&cur, "0.11 0.12 0.11 rg BT /F2 9 Tf 125 %.1f Td (Celengan) Tj ET\n", y-12)
		fmt.Fprintf(&cur, "0.11 0.12 0.11 rg BT /F2 9 Tf 270 %.1f Td (Catatan) Tj ET\n", y-12)
		fmt.Fprintf(&cur, "0.11 0.12 0.11 rg BT /F2 9 Tf 458 %.1f Td (Nominal) Tj ET\n", y-12)
		y -= 22
	}

	if len(filteredTxs) == 0 {
		fmt.Fprintf(&cur, "0.37 0.40 0.38 rg BT /F1 9.5 Tf 40 %.1f Td (Belum ada transaksi yang tercatat.) Tj ET\n", y-10)
	} else {
		drawTableHeader()
		for _, tx := range filteredTxs {
			if y-20 < 56 {
				finishPage()
				startPage()
				drawTableHeader()
			}
			dateStr := calc.FormatIndonesianDate(tx.DateEpochDay)
			gName := goalNames[tx.GoalID]
			if gName == "" {
				gName = "-"
			}
			noteStr := strings.TrimSpace(tx.Note)
			if noteStr == "" {
				noteStr = "-"
			}
			sign := "+"
			col := "0.176 0.416 0.310 rg"
			if tx.Type != "DEPOSIT" {
				sign = "-"
				col = "0.757 0.373 0.235 rg"
			}
			amtStr := sign + calc.FormatRupiah(tx.Amount)

			fmt.Fprintf(&cur, "0.11 0.12 0.11 rg BT /F1 9 Tf 46 %.1f Td (%s) Tj ET\n", y-11, escPDF(dateStr))
			fmt.Fprintf(&cur, "0.11 0.12 0.11 rg BT /F1 9 Tf 125 %.1f Td (%s) Tj ET\n", y-11, escPDF(truncate(gName, 24)))
			fmt.Fprintf(&cur, "0.37 0.40 0.38 rg BT /F1 9 Tf 270 %.1f Td (%s) Tj ET\n", y-11, escPDF(truncate(noteStr, 28)))
			fmt.Fprintf(&cur, "%s BT /F2 9 Tf 458 %.1f Td (%s) Tj ET\n", col, y-11, escPDF(amtStr))
			fmt.Fprintf(&cur, "0.878 0.863 0.827 RG 0.5 w 40 %.1f m 555 %.1f l S\n", y-16, y-16)
			y -= 18
		}
	}

	finishPage()
	return assemblePDF(pages)
}

func assemblePDF(pageStreams []string) []byte {
	// Object IDs:
	// 1: Catalog, 2: Pages, 3: F1 Helvetica, 4: F2 Helvetica-Bold
	// Then for each page i (0-based): content = 5 + 2*i, page = 6 + 2*i
	var out bytes.Buffer
	offsets := make([]int, 5+2*len(pageStreams))

	writeObj := func(id int, body string) {
		offsets[id] = out.Len()
		fmt.Fprintf(&out, "%d 0 obj\n%s\nendobj\n", id, body)
	}

	out.WriteString("%PDF-1.4\n")
	writeObj(1, "<< /Type /Catalog /Pages 2 0 R >>")

	var kids strings.Builder
	kids.WriteString("[")
	for i := range pageStreams {
		if i > 0 {
			kids.WriteString(" ")
		}
		fmt.Fprintf(&kids, "%d 0 R", 6+2*i)
	}
	kids.WriteString("]")
	writeObj(2, fmt.Sprintf("<< /Type /Pages /Kids %s /Count %d >>", kids.String(), len(pageStreams)))
	writeObj(3, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>")
	writeObj(4, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>")

	for i, stream := range pageStreams {
		contentID := 5 + 2*i
		pageID := 6 + 2*i
		writeObj(contentID, fmt.Sprintf("<< /Length %d >>\nstream\n%s\nendstream", len(stream), stream))
		writeObj(pageID, fmt.Sprintf("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 %d %d] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents %d 0 R >>", pageW, pageH, contentID))
	}

	xrefPos := out.Len()
	totalObjs := len(offsets)
	fmt.Fprintf(&out, "xref\n0 %d\n0000000000 65535 f \n", totalObjs)
	for i := 1; i < totalObjs; i++ {
		fmt.Fprintf(&out, "%010d 00000 n \n", offsets[i])
	}
	fmt.Fprintf(&out, "trailer\n<< /Size %d /Root 1 0 R >>\nstartxref\n%d\n%%%%EOF\n", totalObjs, xrefPos)
	return out.Bytes()
}

func escPDF(s string) string {
	var b strings.Builder
	for _, r := range s {
		switch r {
		case '\\', '(', ')':
			b.WriteByte('\\')
			b.WriteRune(r)
		default:
			if r >= 32 && r <= 126 {
				b.WriteRune(r)
			} else {
				b.WriteByte(' ')
			}
		}
	}
	return b.String()
}

func truncate(s string, max int) string {
	r := []rune(s)
	if len(r) <= max {
		return s
	}
	return string(r[:max-1]) + "..."
}
