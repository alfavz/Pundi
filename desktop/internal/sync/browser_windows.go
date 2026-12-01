//go:build windows

package sync

import (
	"fmt"
	"syscall"
	"unsafe"
)

const swShowNormal = 1

var (
	modShell32       = syscall.NewLazyDLL("shell32.dll")
	procShellExecute = modShell32.NewProc("ShellExecuteW")
)

// OpenBrowser opens rawURL in the user's default Windows browser using ShellExecuteW.
func OpenBrowser(rawURL string) error {
	verbPtr, err := syscall.UTF16PtrFromString("open")
	if err != nil {
		return err
	}
	urlPtr, err := syscall.UTF16PtrFromString(rawURL)
	if err != nil {
		return err
	}
	r, _, callErr := procShellExecute.Call(
		0,
		uintptr(unsafe.Pointer(verbPtr)),
		uintptr(unsafe.Pointer(urlPtr)),
		0,
		0,
		uintptr(swShowNormal),
	)
	if r <= 32 {
		if callErr != nil && callErr != syscall.Errno(0) {
			return fmt.Errorf("ShellExecuteW gagal (%d): %w", r, callErr)
		}
		return fmt.Errorf("ShellExecuteW gagal (%d)", r)
	}
	return nil
}

func openBrowser(rawURL string) error {
	return OpenBrowser(rawURL)
}
