//go:build windows

package main

import (
	"fmt"
	"net"
	"net/http"
	"syscall"
	"time"
	"unsafe"

	"github.com/jchv/go-webview2"
	"id.pundi.desktop/internal/server"
	"id.pundi.desktop/internal/store"
	psync "id.pundi.desktop/internal/sync"
	"id.pundi.desktop/ui"
)

func main() {
	enableDPIAwareness()
	dataDir, err := store.DefaultDataDir()
	if err != nil {
		showError("Pundi Error", fmt.Sprintf("Gagal menentukan folder data: %v", err))
		return
	}
	st, err := store.Open(dataDir)
	if err != nil {
		showError("Pundi Error", fmt.Sprintf("Gagal membuka database lokal: %v", err))
		return
	}

	oauth := psync.NewOAuthManager(dataDir)
	drive := psync.NewDriveClient()
	coord := psync.NewCoordinator(st, oauth, drive)

	srv, err := server.New(st, coord, ui.Files)
	if err != nil {
		showError("Pundi Error", fmt.Sprintf("Gagal memulai layanan lokal: %v", err))
		return
	}

	ln, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		showError("Pundi Error", fmt.Sprintf("Gagal membuka port lokal: %v", err))
		return
	}
	httpSrv := &http.Server{
		Handler:           srv.Handler(),
		ReadHeaderTimeout: 10 * time.Second,
	}
	go func() {
		_ = httpSrv.Serve(ln)
	}()
	defer httpSrv.Close()

	coord.TriggerForegroundSync()

	url := fmt.Sprintf("http://%s/", ln.Addr().String())
	w := webview2.NewWithOptions(webview2.WebViewOptions{
		Debug:     false,
		AutoFocus: true,
		WindowOptions: webview2.WindowOptions{
			Title:  "Pundi — Catatan Celengan",
			Width:  1120,
			Height: 740,
			IconId: 1,
			Center: true,
		},
	})
	if w == nil {
		_ = psync.OpenBrowser(url)
		select {}
	}
	defer w.Destroy()
	w.SetSize(1120, 740, webview2.HintNone)
	wc := attachCustomWindow(w, st.Snapshot().Settings.ThemeMode == "DARK")
	srv.SetWindowController(wc)
	w.Navigate(url)
	w.Run()
}

func showError(title, msg string) {
	user32 := syscall.NewLazyDLL("user32.dll")
	msgBox := user32.NewProc("MessageBoxW")
	tPtr, _ := syscall.UTF16PtrFromString(title)
	mPtr, _ := syscall.UTF16PtrFromString(msg)
	_, _, _ = msgBox.Call(0, uintptr(unsafe.Pointer(mPtr)), uintptr(unsafe.Pointer(tPtr)), 0x10)
}
