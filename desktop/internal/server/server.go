package server

import (
	"context"
	"crypto/rand"
	"encoding/base64"
	"encoding/hex"
	"encoding/json"
	"fmt"
	"io"
	"io/fs"
	"net/http"
	"strings"
	"time"

	"id.pundi.desktop/internal/calc"
	"id.pundi.desktop/internal/model"
	"id.pundi.desktop/internal/pdf"
	"id.pundi.desktop/internal/store"
	psync "id.pundi.desktop/internal/sync"
)

// WindowController handles native frameless window actions on desktop.
type WindowController interface {
	Minimize()
	ToggleMaximize()
	Close()
	StartDrag()
	SetTheme(dark bool)
}

type Server struct {
	store   *store.Store
	coord   *psync.Coordinator
	uiFS    fs.FS
	token   string
	mux     *http.ServeMux
	winCtrl WindowController
}

func (s *Server) SetWindowController(wc WindowController) {
	s.winCtrl = wc
}

func New(st *store.Store, coord *psync.Coordinator, uiFS fs.FS) (*Server, error) {
	var buf [24]byte
	if _, err := rand.Read(buf[:]); err != nil {
		return nil, err
	}
	s := &Server{
		store: st,
		coord: coord,
		uiFS:  uiFS,
		token: hex.EncodeToString(buf[:]),
		mux:   http.NewServeMux(),
	}
	s.routes()
	return s, nil
}

func (s *Server) Token() string { return s.token }

func (s *Server) Handler() http.Handler { return s.mux }

func (s *Server) routes() {
	s.mux.HandleFunc("/", s.handleIndex)
	s.mux.HandleFunc("/styles.css", s.serveStatic("styles.css", "text/css; charset=utf-8"))
	s.mux.HandleFunc("/app.js", s.serveStatic("app.js", "application/javascript; charset=utf-8"))
	s.mux.HandleFunc("/favicon.png", s.serveStatic("favicon.png", "image/png"))

	s.mux.HandleFunc("/api/state", s.withAuth(s.handleState, false))
	s.mux.HandleFunc("/api/goals", s.withAuth(s.handleGoals, true))
	s.mux.HandleFunc("/api/goals/", s.withAuth(s.handleGoalItem, true))
	s.mux.HandleFunc("/api/images/upload", s.withAuth(s.handleImageUpload, true))
	s.mux.HandleFunc("/api/images/", s.handleImageServe)
	s.mux.HandleFunc("/api/transactions", s.withAuth(s.handleTransactions, true))
	s.mux.HandleFunc("/api/transactions/", s.withAuth(s.handleTransactionItem, true))
	s.mux.HandleFunc("/api/reminders", s.withAuth(s.handleReminders, true))
	s.mux.HandleFunc("/api/reminders/", s.withAuth(s.handleReminderItem, true))
	s.mux.HandleFunc("/api/preferences", s.withAuth(s.handlePreferences, true))
	s.mux.HandleFunc("/api/sync/connect", s.withAuth(s.handleSyncConnect, true))
	s.mux.HandleFunc("/api/sync/now", s.withAuth(s.handleSyncNow, true))
	s.mux.HandleFunc("/api/sync/disconnect", s.withAuth(s.handleSyncDisconnect, true))
	s.mux.HandleFunc("/api/export/pdf", s.withAuth(s.handleExportPDF, false))
	s.mux.HandleFunc("/api/backup/export", s.withAuth(s.handleBackupExport, false))
	s.mux.HandleFunc("/api/backup/restore", s.withAuth(s.handleBackupRestore, true))
	s.mux.HandleFunc("/api/window/minimize", s.withAuth(s.handleWindowAction("minimize"), true))
	s.mux.HandleFunc("/api/window/maximize", s.withAuth(s.handleWindowAction("maximize"), true))
	s.mux.HandleFunc("/api/window/close", s.withAuth(s.handleWindowAction("close"), true))
	s.mux.HandleFunc("/api/window/drag", s.withAuth(s.handleWindowAction("drag"), true))
}

func (s *Server) handleIndex(w http.ResponseWriter, r *http.Request) {
	if r.URL.Path != "/" && r.URL.Path != "/index.html" {
		http.NotFound(w, r)
		return
	}
	raw, err := fs.ReadFile(s.uiFS, "index.html")
	if err != nil {
		http.Error(w, "UI missing", http.StatusInternalServerError)
		return
	}
	html := strings.Replace(string(raw), "{{PUNDI_TOKEN}}", s.token, 1)
	w.Header().Set("Content-Type", "text/html; charset=utf-8")
	w.Header().Set("Cache-Control", "no-store")
	_, _ = w.Write([]byte(html))
}

func (s *Server) serveStatic(name, contentType string) http.HandlerFunc {
	return func(w http.ResponseWriter, r *http.Request) {
		raw, err := fs.ReadFile(s.uiFS, name)
		if err != nil {
			http.NotFound(w, r)
			return
		}
		w.Header().Set("Content-Type", contentType)
		w.Header().Set("Cache-Control", "no-store")
		_, _ = w.Write(raw)
	}
}

func (s *Server) withAuth(next http.HandlerFunc, requireMutation bool) http.HandlerFunc {
	return func(w http.ResponseWriter, r *http.Request) {
		tok := r.Header.Get("X-Pundi-Token")
		if tok == "" && !requireMutation {
			tok = r.URL.Query().Get("token")
		}
		if tok != s.token {
			writeJSONError(w, http.StatusForbidden, "token akses lokal tidak valid")
			return
		}
		next(w, r)
	}
}

type settingsDTO struct {
	ThemeMode      string `json:"themeMode"`
	SortField      string `json:"sortField"`
	SortDirection  string `json:"sortDirection"`
	DriveConnected bool   `json:"driveConnected"`
	LastSyncedAt   *int64 `json:"lastSyncedAt"`
	IsDirty        bool   `json:"isDirty"`
}

func (s *Server) buildStatePayload() map[string]any {
	goals, txs, rems, settings := s.store.State()
	return map[string]any{
		"goals":         goals,
		"transactions":  txs,
		"reminders":     rems,
		"syncStatus":    s.coord.Status(),
		"todayEpochDay": calc.ToEpochDay(time.Now()),
		"settings": settingsDTO{
			ThemeMode:      settings.ThemeMode,
			SortField:      settings.SortField,
			SortDirection:  settings.SortDirection,
			DriveConnected: settings.DriveConnected,
			LastSyncedAt:   settings.LastSyncedAt,
			IsDirty:        settings.IsDirty,
		},
	}
}

func (s *Server) handleState(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodGet {
		writeJSONError(w, http.StatusMethodNotAllowed, "method not allowed")
		return
	}
	writeJSON(w, http.StatusOK, s.buildStatePayload())
}

func (s *Server) handleGoals(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodPost {
		writeJSONError(w, http.StatusMethodNotAllowed, "method not allowed")
		return
	}
	var req model.Goal
	if err := decodeJSONBody(r, &req); err != nil {
		writeJSONError(w, http.StatusBadRequest, err.Error())
		return
	}
	req.Name = strings.TrimSpace(req.Name)
	if req.Name == "" || req.TargetAmount <= 0 || req.PlanAmount <= 0 {
		writeJSONError(w, http.StatusBadRequest, "Nama, target dana, dan nominal pengisian wajib diisi")
		return
	}
	if _, err := s.store.SaveGoal(req); err != nil {
		writeJSONError(w, http.StatusBadRequest, err.Error())
		return
	}
	s.coord.ScheduleDebouncedSync()
	writeJSON(w, http.StatusOK, s.buildStatePayload())
}

func (s *Server) handleGoalItem(w http.ResponseWriter, r *http.Request) {
	path := strings.TrimPrefix(r.URL.Path, "/api/goals/")
	if strings.HasSuffix(path, "/complete") && r.Method == http.MethodPost {
		id := strings.TrimSuffix(path, "/complete")
		var body struct {
			Completed bool `json:"completed"`
		}
		if err := decodeJSONBody(r, &body); err != nil {
			writeJSONError(w, http.StatusBadRequest, err.Error())
			return
		}
		if err := s.store.SetGoalCompletedManual(id, body.Completed); err != nil {
			writeJSONError(w, http.StatusBadRequest, err.Error())
			return
		}
		s.coord.ScheduleDebouncedSync()
		writeJSON(w, http.StatusOK, s.buildStatePayload())
		return
	}
	if r.Method == http.MethodDelete && !strings.Contains(path, "/") && path != "" {
		if err := s.store.DeleteGoal(path); err != nil {
			writeJSONError(w, http.StatusBadRequest, err.Error())
			return
		}
		s.coord.ScheduleDebouncedSync()
		writeJSON(w, http.StatusOK, s.buildStatePayload())
		return
	}
	writeJSONError(w, http.StatusNotFound, "endpoint tidak ditemukan")
}

func (s *Server) handleImageUpload(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodPost {
		writeJSONError(w, http.StatusMethodNotAllowed, "method not allowed")
		return
	}
	var body struct {
		DataURL string `json:"dataUrl"`
	}
	if err := decodeJSONBody(r, &body); err != nil {
		writeJSONError(w, http.StatusBadRequest, err.Error())
		return
	}
	raw := body.DataURL
	if idx := strings.Index(raw, ","); idx >= 0 {
		raw = raw[idx+1:]
	}
	decoded, err := base64.StdEncoding.DecodeString(raw)
	if err != nil {
		writeJSONError(w, http.StatusBadRequest, "format gambar tidak valid")
		return
	}
	if len(decoded) == 0 || len(decoded) > 4*1024*1024 {
		writeJSONError(w, http.StatusBadRequest, "ukuran gambar terlalu besar (maks 4MB)")
		return
	}
	hash, err := s.store.SaveUploadedImageBytes(decoded)
	if err != nil {
		writeJSONError(w, http.StatusInternalServerError, err.Error())
		return
	}
	writeJSON(w, http.StatusOK, map[string]string{"imageHash": hash})
}

func (s *Server) handleImageServe(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodGet {
		http.NotFound(w, r)
		return
	}
	name := strings.TrimPrefix(r.URL.Path, "/api/images/")
	hash := strings.TrimSuffix(name, ".jpg")
	bytes, err := s.store.ReadImageByHash(hash)
	if err != nil {
		http.NotFound(w, r)
		return
	}
	w.Header().Set("Content-Type", "image/jpeg")
	w.Header().Set("Cache-Control", "public, max-age=86400")
	_, _ = w.Write(bytes)
}

func (s *Server) handleTransactions(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodPost {
		writeJSONError(w, http.StatusMethodNotAllowed, "method not allowed")
		return
	}
	var req model.SavingTransaction
	if err := decodeJSONBody(r, &req); err != nil {
		writeJSONError(w, http.StatusBadRequest, err.Error())
		return
	}
	if req.Type != "WITHDRAWAL" {
		req.Type = "DEPOSIT"
	}
	if err := s.store.SaveTransaction(req); err != nil {
		writeJSONError(w, http.StatusBadRequest, err.Error())
		return
	}
	s.coord.ScheduleDebouncedSync()
	writeJSON(w, http.StatusOK, s.buildStatePayload())
}

func (s *Server) handleTransactionItem(w http.ResponseWriter, r *http.Request) {
	id := strings.TrimPrefix(r.URL.Path, "/api/transactions/")
	if r.Method == http.MethodDelete && id != "" && !strings.Contains(id, "/") {
		if err := s.store.DeleteTransaction(id); err != nil {
			writeJSONError(w, http.StatusBadRequest, err.Error())
			return
		}
		s.coord.ScheduleDebouncedSync()
		writeJSON(w, http.StatusOK, s.buildStatePayload())
		return
	}
	writeJSONError(w, http.StatusNotFound, "endpoint tidak ditemukan")
}

func (s *Server) handleReminders(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodPost {
		writeJSONError(w, http.StatusMethodNotAllowed, "method not allowed")
		return
	}
	var req model.ReminderItem
	if err := decodeJSONBody(r, &req); err != nil {
		writeJSONError(w, http.StatusBadRequest, err.Error())
		return
	}
	if strings.TrimSpace(req.Title) == "" {
		req.Title = "Pengingat Menabung"
	}
	if err := s.store.SaveReminder(req); err != nil {
		writeJSONError(w, http.StatusBadRequest, err.Error())
		return
	}
	s.coord.ScheduleDebouncedSync()
	writeJSON(w, http.StatusOK, s.buildStatePayload())
}

func (s *Server) handleReminderItem(w http.ResponseWriter, r *http.Request) {
	path := strings.TrimPrefix(r.URL.Path, "/api/reminders/")
	if strings.HasSuffix(path, "/toggle") && r.Method == http.MethodPost {
		id := strings.TrimSuffix(path, "/toggle")
		var body struct {
			IsEnabled bool `json:"isEnabled"`
		}
		if err := decodeJSONBody(r, &body); err != nil {
			writeJSONError(w, http.StatusBadRequest, err.Error())
			return
		}
		if err := s.store.ToggleReminder(id, body.IsEnabled); err != nil {
			writeJSONError(w, http.StatusBadRequest, err.Error())
			return
		}
		s.coord.ScheduleDebouncedSync()
		writeJSON(w, http.StatusOK, s.buildStatePayload())
		return
	}
	if r.Method == http.MethodDelete && path != "" && !strings.Contains(path, "/") {
		if err := s.store.DeleteReminder(path); err != nil {
			writeJSONError(w, http.StatusBadRequest, err.Error())
			return
		}
		s.coord.ScheduleDebouncedSync()
		writeJSON(w, http.StatusOK, s.buildStatePayload())
		return
	}
	writeJSONError(w, http.StatusNotFound, "endpoint tidak ditemukan")
}

func (s *Server) handlePreferences(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodPost {
		writeJSONError(w, http.StatusMethodNotAllowed, "method not allowed")
		return
	}
	var body struct {
		ThemeMode     string `json:"themeMode"`
		SortField     string `json:"sortField"`
		SortDirection string `json:"sortDirection"`
	}
	if err := decodeJSONBody(r, &body); err != nil {
		writeJSONError(w, http.StatusBadRequest, err.Error())
		return
	}
	if err := s.store.UpdatePreferences(body.ThemeMode, body.SortField, body.SortDirection); err != nil {
		writeJSONError(w, http.StatusBadRequest, err.Error())
		return
	}
	if s.winCtrl != nil && body.ThemeMode != "" {
		s.winCtrl.SetTheme(body.ThemeMode == "DARK")
	}
	writeJSON(w, http.StatusOK, s.buildStatePayload())
}

func (s *Server) handleWindowAction(action string) http.HandlerFunc {
	return func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodPost {
			writeJSONError(w, http.StatusMethodNotAllowed, "method not allowed")
			return
		}
		if s.winCtrl != nil {
			switch action {
			case "minimize":
				s.winCtrl.Minimize()
			case "maximize":
				s.winCtrl.ToggleMaximize()
			case "close":
				s.winCtrl.Close()
			case "drag":
				s.winCtrl.StartDrag()
			}
		}
		writeJSON(w, http.StatusOK, map[string]bool{"ok": true})
	}
}

func (s *Server) handleSyncConnect(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodPost {
		writeJSONError(w, http.StatusMethodNotAllowed, "method not allowed")
		return
	}
	s.coord.StartInteractiveConnect()
	writeJSON(w, http.StatusAccepted, map[string]any{
		"started": true,
		"state":   s.buildStatePayload(),
	})
}

func (s *Server) handleSyncNow(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodPost {
		writeJSONError(w, http.StatusMethodNotAllowed, "method not allowed")
		return
	}
	ctx, cancel := context.WithTimeout(r.Context(), 60*time.Second)
	defer cancel()
	res, err := s.coord.Sync(ctx, true)
	if err != nil {
		writeJSONError(w, http.StatusBadRequest, err.Error())
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{
		"result": res,
		"state":  s.buildStatePayload(),
	})
}

func (s *Server) handleSyncDisconnect(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodPost {
		writeJSONError(w, http.StatusMethodNotAllowed, "method not allowed")
		return
	}
	if err := s.coord.Disconnect(); err != nil {
		writeJSONError(w, http.StatusBadRequest, err.Error())
		return
	}
	writeJSON(w, http.StatusOK, s.buildStatePayload())
}

func (s *Server) handleExportPDF(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodGet {
		http.NotFound(w, r)
		return
	}
	goals, txs, _, _ := s.store.State()
	goalID := strings.TrimSpace(r.URL.Query().Get("goalId"))
	title := "Ringkasan Semua Celengan"
	filename := fmt.Sprintf("Pundi_Laporan_%s.pdf", time.Now().Format("20060102"))
	if goalID != "" {
		var single []model.GoalWithStats
		for _, g := range goals {
			if g.Goal.ID == goalID {
				single = append(single, g)
				title = g.Goal.Name
				filename = fmt.Sprintf("Pundi_%s.pdf", sanitizeFileName(g.Goal.Name))
				break
			}
		}
		if len(single) == 0 {
			writeJSONError(w, http.StatusNotFound, "celengan tidak ditemukan")
			return
		}
		goals = single
	}
	pdfBytes := pdf.GenerateReport(goals, txs, title, time.Now())
	w.Header().Set("Content-Type", "application/pdf")
	w.Header().Set("Content-Disposition", fmt.Sprintf("attachment; filename=\"%s\"", filename))
	_, _ = w.Write(pdfBytes)
}

func (s *Server) handleBackupExport(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodGet {
		http.NotFound(w, r)
		return
	}
	raw, err := s.store.ExportBackupJSON()
	if err != nil {
		writeJSONError(w, http.StatusInternalServerError, err.Error())
		return
	}
	w.Header().Set("Content-Type", "application/json; charset=utf-8")
	w.Header().Set("Content-Disposition", fmt.Sprintf("attachment; filename=\"Pundi_Backup_%s.json\"", time.Now().Format("20060102")))
	_, _ = w.Write(raw)
}

func (s *Server) handleBackupRestore(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodPost {
		writeJSONError(w, http.StatusMethodNotAllowed, "method not allowed")
		return
	}
	raw, err := io.ReadAll(io.LimitReader(r.Body, 16*1024*1024))
	if err != nil {
		writeJSONError(w, http.StatusBadRequest, "gagal membaca file backup")
		return
	}
	var wrapper struct {
		JSONText string `json:"jsonText"`
	}
	payload := raw
	if err := json.Unmarshal(raw, &wrapper); err == nil && wrapper.JSONText != "" {
		payload = []byte(wrapper.JSONText)
	}
	count, err := s.store.RestoreBackupJSON(payload)
	if err != nil {
		writeJSONError(w, http.StatusBadRequest, err.Error())
		return
	}
	s.coord.ScheduleDebouncedSync()
	st := s.buildStatePayload()
	st["restoredCount"] = count
	writeJSON(w, http.StatusOK, st)
}

func sanitizeFileName(name string) string {
	var b strings.Builder
	for _, r := range name {
		if (r >= 'a' && r <= 'z') || (r >= 'A' && r <= 'Z') || (r >= '0' && r <= '9') {
			b.WriteRune(r)
		} else {
			b.WriteByte('_')
		}
	}
	out := strings.Trim(b.String(), "_")
	if out == "" {
		return "Celengan"
	}
	return out
}

func decodeJSONBody(r *http.Request, dst any) error {
	defer r.Body.Close()
	dec := json.NewDecoder(io.LimitReader(r.Body, 8*1024*1024))
	return dec.Decode(dst)
}

func writeJSON(w http.ResponseWriter, status int, payload any) {
	w.Header().Set("Content-Type", "application/json; charset=utf-8")
	w.Header().Set("Cache-Control", "no-store")
	w.WriteHeader(status)
	_ = json.NewEncoder(w).Encode(payload)
}

func writeJSONError(w http.ResponseWriter, status int, msg string) {
	writeJSON(w, status, map[string]string{"error": msg})
}
