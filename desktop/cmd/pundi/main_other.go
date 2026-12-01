//go:build !windows

package main

import (
	"fmt"
	"log"
	"net"
	"net/http"
	"os"
	"os/signal"
	"syscall"
	"time"

	"id.pundi.desktop/internal/server"
	"id.pundi.desktop/internal/store"
	psync "id.pundi.desktop/internal/sync"
	"id.pundi.desktop/ui"
)

func main() {
	dataDir, err := store.DefaultDataDir()
	if err != nil {
		log.Fatalf("gagal menentukan folder data: %v", err)
	}
	st, err := store.Open(dataDir)
	if err != nil {
		log.Fatalf("gagal membuka penyimpanan lokal: %v", err)
	}

	oauth := psync.NewOAuthManager(dataDir)
	drive := psync.NewDriveClient()
	coord := psync.NewCoordinator(st, oauth, drive)

	srv, err := server.New(st, coord, ui.Files)
	if err != nil {
		log.Fatalf("gagal inisialisasi server lokal: %v", err)
	}

	ln, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		log.Fatalf("gagal listen port lokal: %v", err)
	}
	httpSrv := &http.Server{
		Handler:           srv.Handler(),
		ReadHeaderTimeout: 10 * time.Second,
	}
	go func() {
		if err := httpSrv.Serve(ln); err != nil && err != http.ErrServerClosed {
			log.Printf("http serve error: %v", err)
		}
	}()

	coord.TriggerForegroundSync()

	url := fmt.Sprintf("http://%s/", ln.Addr().String())
	fmt.Printf("Pundi berjalan pada %s\nTekan Ctrl+C untuk berhenti.\n", url)

	sigCh := make(chan os.Signal, 1)
	signal.Notify(sigCh, syscall.SIGINT, syscall.SIGTERM)
	<-sigCh
	_ = httpSrv.Close()
}
