package sync

import (
	"bytes"
	"crypto/rand"
	"encoding/hex"
	"encoding/json"
	"fmt"
	"io"
	"net/http"
	"net/url"
	"strings"
	"time"
)

const (
	SyncFileName   = "pundi-sync.json"
	driveFilesURL  = "https://www.googleapis.com/drive/v3/files"
	driveUploadURL = "https://www.googleapis.com/upload/drive/v3/files"
)

type DriveFileMeta struct {
	ID     string
	Name   string
	SHA256 string
}

type DriveClient struct {
	http *http.Client
}

func NewDriveClient() *DriveClient {
	return &DriveClient{
		http: &http.Client{Timeout: 25 * time.Second},
	}
}

func (c *DriveClient) FetchSyncFileMeta(accessToken string) (*DriveFileMeta, error) {
	q := url.QueryEscape(fmt.Sprintf("name='%s' and trashed=false", SyncFileName))
	endpoint := fmt.Sprintf("%s?spaces=appDataFolder&q=%s&fields=files(id,name,appProperties)", driveFilesURL, q)
	var resp struct {
		Files []struct {
			ID            string            `json:"id"`
			Name          string            `json:"name"`
			AppProperties map[string]string `json:"appProperties"`
		} `json:"files"`
	}
	if err := c.getJSON(accessToken, endpoint, &resp); err != nil {
		return nil, err
	}
	if len(resp.Files) == 0 {
		return nil, nil
	}
	f := resp.Files[0]
	return &DriveFileMeta{
		ID:     f.ID,
		Name:   f.Name,
		SHA256: f.AppProperties["sha256"],
	}, nil
}

func (c *DriveClient) ListImageFiles(accessToken string) (map[string]DriveFileMeta, error) {
	out := make(map[string]DriveFileMeta)
	pageToken := ""
	for {
		q := url.QueryEscape("name contains 'img_' and trashed=false")
		endpoint := fmt.Sprintf("%s?spaces=appDataFolder&q=%s&pageSize=100&fields=nextPageToken,files(id,name)", driveFilesURL, q)
		if pageToken != "" {
			endpoint += "&pageToken=" + url.QueryEscape(pageToken)
		}
		var resp struct {
			NextPageToken string `json:"nextPageToken"`
			Files         []struct {
				ID   string `json:"id"`
				Name string `json:"name"`
			} `json:"files"`
		}
		if err := c.getJSON(accessToken, endpoint, &resp); err != nil {
			return nil, err
		}
		for _, f := range resp.Files {
			if strings.HasPrefix(f.Name, "img_") && strings.HasSuffix(f.Name, ".jpg") {
				hash := strings.TrimSuffix(strings.TrimPrefix(f.Name, "img_"), ".jpg")
				if len(hash) == 64 {
					out[hash] = DriveFileMeta{ID: f.ID, Name: f.Name, SHA256: hash}
				}
			}
		}
		if resp.NextPageToken == "" {
			break
		}
		pageToken = resp.NextPageToken
	}
	return out, nil
}

func (c *DriveClient) DownloadBytes(accessToken, fileID string) ([]byte, error) {
	req, err := http.NewRequest("GET", fmt.Sprintf("%s/%s?alt=media", driveFilesURL, url.PathEscape(fileID)), nil)
	if err != nil {
		return nil, err
	}
	req.Header.Set("Authorization", "Bearer "+accessToken)
	resp, err := c.http.Do(req)
	if err != nil {
		return nil, err
	}
	defer resp.Body.Close()
	body, err := io.ReadAll(resp.Body)
	if err != nil {
		return nil, err
	}
	if resp.StatusCode < 200 || resp.StatusCode >= 300 {
		return nil, fmt.Errorf("unduh file Drive gagal (HTTP %d): %s", resp.StatusCode, string(body))
	}
	return body, nil
}

func (c *DriveClient) UploadSyncJSON(accessToken, existingFileID string, jsonBytes []byte, sha256Hex string) (*DriveFileMeta, error) {
	meta := map[string]any{
		"name": SyncFileName,
		"appProperties": map[string]string{
			"sha256": sha256Hex,
		},
	}
	if existingFileID == "" {
		meta["parents"] = []string{"appDataFolder"}
	}
	id, err := c.multipartUpload(accessToken, existingFileID, meta, "application/json; charset=UTF-8", jsonBytes)
	if err != nil {
		return nil, err
	}
	return &DriveFileMeta{ID: id, Name: SyncFileName, SHA256: sha256Hex}, nil
}

func (c *DriveClient) UploadImage(accessToken, hash string, jpegBytes []byte) (*DriveFileMeta, error) {
	name := "img_" + strings.ToLower(hash) + ".jpg"
	meta := map[string]any{
		"name":    name,
		"parents": []string{"appDataFolder"},
		"appProperties": map[string]string{
			"sha256": hash,
		},
	}
	id, err := c.multipartUpload(accessToken, "", meta, "image/jpeg", jpegBytes)
	if err != nil {
		return nil, err
	}
	return &DriveFileMeta{ID: id, Name: name, SHA256: hash}, nil
}

func (c *DriveClient) getJSON(accessToken, endpoint string, target any) error {
	req, err := http.NewRequest("GET", endpoint, nil)
	if err != nil {
		return err
	}
	req.Header.Set("Authorization", "Bearer "+accessToken)
	resp, err := c.http.Do(req)
	if err != nil {
		return err
	}
	defer resp.Body.Close()
	body, err := io.ReadAll(resp.Body)
	if err != nil {
		return err
	}
	if resp.StatusCode < 200 || resp.StatusCode >= 300 {
		return fmt.Errorf("Google Drive API error (HTTP %d): %s", resp.StatusCode, string(body))
	}
	return json.Unmarshal(body, target)
}

func (c *DriveClient) multipartUpload(accessToken, existingFileID string, meta any, contentType string, payload []byte) (string, error) {
	metaBytes, err := json.Marshal(meta)
	if err != nil {
		return "", err
	}
	var rnd [12]byte
	_, _ = rand.Read(rnd[:])
	boundary := "pundi_" + hex.EncodeToString(rnd[:])

	var buf bytes.Buffer
	buf.WriteString("--" + boundary + "\r\n")
	buf.WriteString("Content-Type: application/json; charset=UTF-8\r\n\r\n")
	buf.Write(metaBytes)
	buf.WriteString("\r\n--" + boundary + "\r\n")
	buf.WriteString("Content-Type: " + contentType + "\r\n\r\n")
	buf.Write(payload)
	buf.WriteString("\r\n--" + boundary + "--\r\n")

	method := "POST"
	endpoint := driveUploadURL + "?uploadType=multipart&fields=id,name"
	if existingFileID != "" {
		method = "PATCH"
		endpoint = fmt.Sprintf("%s/%s?uploadType=multipart&fields=id,name", driveUploadURL, url.PathEscape(existingFileID))
	}

	req, err := http.NewRequest(method, endpoint, &buf)
	if err != nil {
		return "", err
	}
	req.Header.Set("Authorization", "Bearer "+accessToken)
	req.Header.Set("Content-Type", "multipart/related; boundary="+boundary)

	resp, err := c.http.Do(req)
	if err != nil {
		return "", err
	}
	defer resp.Body.Close()
	body, err := io.ReadAll(resp.Body)
	if err != nil {
		return "", err
	}
	if resp.StatusCode < 200 || resp.StatusCode >= 300 {
		return "", fmt.Errorf("upload Google Drive gagal (HTTP %d): %s", resp.StatusCode, string(body))
	}
	var res struct {
		ID string `json:"id"`
	}
	if err := json.Unmarshal(body, &res); err != nil {
		return "", err
	}
	return res.ID, nil
}
