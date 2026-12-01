package sync

import (
	"context"
	"crypto/rand"
	"crypto/sha256"
	"encoding/base64"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net"
	"net/http"
	"net/url"
	"os"
	"path/filepath"
	"strings"
	"time"
)

var (
	DefaultClientID     = ""
	DefaultClientSecret = ""
)

const (
	googleAuthEndpoint  = "https://accounts.google.com/o/oauth2/v2/auth"
	googleTokenEndpoint = "https://oauth2.googleapis.com/token"
	scopeDriveAppData   = "https://www.googleapis.com/auth/drive.appdata"
)

type OAuthToken struct {
	AccessToken  string `json:"accessToken"`
	RefreshToken string `json:"refreshToken"`
	ExpiresAt    int64  `json:"expiresAt"`
}

type OAuthManager struct {
	tokenPath string
	http      *http.Client
}

func NewOAuthManager(dataDir string) *OAuthManager {
	return &OAuthManager{
		tokenPath: filepath.Join(dataDir, "drive_token.dat"),
		http:      &http.Client{Timeout: 20 * time.Second},
	}
}

func ResolveClientCredentials(customID, customSecret string) (string, string) {
	id := strings.TrimSpace(customID)
	sec := strings.TrimSpace(customSecret)
	if id == "" {
		id = strings.TrimSpace(DefaultClientID)
	}
	if sec == "" {
		sec = strings.TrimSpace(DefaultClientSecret)
	}
	return id, sec
}

func (m *OAuthManager) HasStoredToken() bool {
	_, err := os.Stat(m.tokenPath)
	return err == nil
}

func (m *OAuthManager) ClearToken() {
	_ = os.Remove(m.tokenPath)
}

func (m *OAuthManager) GetValidAccessToken(ctx context.Context, clientID, clientSecret string) (string, error) {
	tok, err := m.loadToken()
	if err != nil {
		return "", err
	}
	now := time.Now().Unix()
	if tok.AccessToken != "" && tok.ExpiresAt > now+60 {
		return tok.AccessToken, nil
	}
	if tok.RefreshToken == "" {
		return "", errors.New("sesi Google Drive berakhir, silakan masuk ulang")
	}
	if clientID == "" {
		return "", errors.New("OAuth Desktop Client ID belum dikonfigurasi")
	}
	refreshed, err := m.refresh(ctx, clientID, clientSecret, tok.RefreshToken)
	if err != nil {
		return "", err
	}
	if refreshed.RefreshToken == "" {
		refreshed.RefreshToken = tok.RefreshToken
	}
	if err := m.saveToken(refreshed); err != nil {
		return "", err
	}
	return refreshed.AccessToken, nil
}

func (m *OAuthManager) AuthorizeInteractive(ctx context.Context, clientID, clientSecret string) (string, error) {
	if strings.TrimSpace(clientID) == "" {
		return "", errors.New("OAuth Client ID Desktop belum dikonfigurasi pada build ini")
	}
	ln, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		return "", err
	}
	defer ln.Close()

	port := ln.Addr().(*net.TCPAddr).Port
	redirectURI := fmt.Sprintf("http://127.0.0.1:%d/callback", port)

	verifier, err := randomURLSafe(48)
	if err != nil {
		return "", err
	}
	challengeSum := sha256.Sum256([]byte(verifier))
	challenge := base64.RawURLEncoding.EncodeToString(challengeSum[:])
	state, err := randomURLSafe(24)
	if err != nil {
		return "", err
	}

	codeCh := make(chan string, 1)
	errCh := make(chan error, 1)

	mux := http.NewServeMux()
	mux.HandleFunc("/callback", func(w http.ResponseWriter, r *http.Request) {
		q := r.URL.Query()
		if errParam := q.Get("error"); errParam != "" {
			w.Header().Set("Content-Type", "text/html; charset=utf-8")
			_, _ = w.Write([]byte(callbackHTML("Otorisasi Dibatalkan", "Izin akses Google Drive dibatalkan ("+errParam+"). Kamu bisa menutup tab ini dan kembali ke aplikasi Pundi.", false)))
			select {
			case errCh <- fmt.Errorf("izin Google Drive ditolak (%s)", errParam):
			default:
			}
			return
		}
		if q.Get("state") != state {
			http.Error(w, "Invalid state", http.StatusBadRequest)
			return
		}
		code := q.Get("code")
		if code == "" {
			http.Error(w, "Missing code", http.StatusBadRequest)
			return
		}
		w.Header().Set("Content-Type", "text/html; charset=utf-8")
		_, _ = w.Write([]byte(callbackHTML("Berhasil Terhubung ke Pundi!", "Akun Google Drive sudah terhubung. Tab browser ini aman untuk ditutup — Pundi sedang menyinkronkan data kamu secara otomatis.", true)))
		select {
		case codeCh <- code:
		default:
		}
	})

	srv := &http.Server{Handler: mux}
	go func() {
		if serveErr := srv.Serve(ln); serveErr != nil && !errors.Is(serveErr, http.ErrServerClosed) {
			select {
			case errCh <- serveErr:
			default:
			}
		}
	}()
	defer func() {
		shutdownCtx, cancel := context.WithTimeout(context.Background(), 2*time.Second)
		defer cancel()
		_ = srv.Shutdown(shutdownCtx)
	}()

	authURL := fmt.Sprintf(
		"%s?client_id=%s&redirect_uri=%s&response_type=code&scope=%s&code_challenge=%s&code_challenge_method=S256&state=%s&access_type=offline&prompt=consent",
		googleAuthEndpoint,
		url.QueryEscape(clientID),
		url.QueryEscape(redirectURI),
		url.QueryEscape(scopeDriveAppData),
		url.QueryEscape(challenge),
		url.QueryEscape(state),
	)
	if err := openBrowser(authURL); err != nil {
		return "", fmt.Errorf("gagal membuka browser: %w", err)
	}

	timeoutCtx, cancel := context.WithTimeout(ctx, 3*time.Minute)
	defer cancel()

	var code string
	select {
	case code = <-codeCh:
	case e := <-errCh:
		return "", e
	case <-timeoutCtx.Done():
		return "", errors.New("waktu login Google habis, silakan coba lagi")
	}

	tok, err := m.exchangeCode(timeoutCtx, clientID, clientSecret, redirectURI, code, verifier)
	if err != nil {
		return "", err
	}
	if err := m.saveToken(tok); err != nil {
		return "", err
	}
	return tok.AccessToken, nil
}

func (m *OAuthManager) exchangeCode(ctx context.Context, clientID, clientSecret, redirectURI, code, verifier string) (OAuthToken, error) {
	form := url.Values{}
	form.Set("grant_type", "authorization_code")
	form.Set("client_id", clientID)
	if clientSecret != "" {
		form.Set("client_secret", clientSecret)
	}
	form.Set("redirect_uri", redirectURI)
	form.Set("code", code)
	form.Set("code_verifier", verifier)
	return m.postTokenForm(ctx, form)
}

func (m *OAuthManager) refresh(ctx context.Context, clientID, clientSecret, refreshToken string) (OAuthToken, error) {
	form := url.Values{}
	form.Set("grant_type", "refresh_token")
	form.Set("client_id", clientID)
	if clientSecret != "" {
		form.Set("client_secret", clientSecret)
	}
	form.Set("refresh_token", refreshToken)
	return m.postTokenForm(ctx, form)
}

func (m *OAuthManager) postTokenForm(ctx context.Context, form url.Values) (OAuthToken, error) {
	req, err := http.NewRequestWithContext(ctx, "POST", googleTokenEndpoint, strings.NewReader(form.Encode()))
	if err != nil {
		return OAuthToken{}, err
	}
	req.Header.Set("Content-Type", "application/x-www-form-urlencoded")
	resp, err := m.http.Do(req)
	if err != nil {
		return OAuthToken{}, err
	}
	defer resp.Body.Close()
	body, err := io.ReadAll(resp.Body)
	if err != nil {
		return OAuthToken{}, err
	}
	if resp.StatusCode < 200 || resp.StatusCode >= 300 {
		return OAuthToken{}, fmt.Errorf("token Google gagal (HTTP %d): %s", resp.StatusCode, string(body))
	}
	var raw struct {
		AccessToken  string `json:"access_token"`
		RefreshToken string `json:"refresh_token"`
		ExpiresIn    int64  `json:"expires_in"`
	}
	if err := json.Unmarshal(body, &raw); err != nil {
		return OAuthToken{}, err
	}
	return OAuthToken{
		AccessToken:  raw.AccessToken,
		RefreshToken: raw.RefreshToken,
		ExpiresAt:    time.Now().Unix() + raw.ExpiresIn,
	}, nil
}

func (m *OAuthManager) saveToken(tok OAuthToken) error {
	b, err := json.Marshal(tok)
	if err != nil {
		return err
	}
	enc, err := protectBytes(b)
	if err != nil {
		return err
	}
	return os.WriteFile(m.tokenPath, enc, 0600)
}

func (m *OAuthManager) loadToken() (OAuthToken, error) {
	enc, err := os.ReadFile(m.tokenPath)
	if err != nil {
		return OAuthToken{}, err
	}
	plain, err := unprotectBytes(enc)
	if err != nil {
		return OAuthToken{}, err
	}
	var tok OAuthToken
	if err := json.Unmarshal(plain, &tok); err != nil {
		return OAuthToken{}, err
	}
	return tok, nil
}

func randomURLSafe(n int) (string, error) {
	buf := make([]byte, n)
	if _, err := rand.Read(buf); err != nil {
		return "", err
	}
	return base64.RawURLEncoding.EncodeToString(buf), nil
}

func callbackHTML(title, body string, ok bool) string {
	accent := "#B85C38"
	if ok {
		accent = "#2D6A4F"
	}
	return fmt.Sprintf(`<!DOCTYPE html><html lang="id"><head><meta charset="utf-8"><title>%s</title><style>body{margin:0;min-height:100vh;display:grid;place-items:center;background:#FAF8F4;color:#1C1F1D;font-family:"Segoe UI",system-ui,sans-serif}.card{max-width:420px;background:#fff;border:1px solid #E0DCD3;border-radius:18px;padding:28px;text-align:center;box-shadow:0 8px 28px rgba(0,0,0,.06)}h2{margin:0 0 10px;color:%s}p{margin:0;color:#5F6660;line-height:1.5}</style></head><body><div class="card"><h2>%s</h2><p>%s</p></div></body></html>`, title, accent, title, body)
}
