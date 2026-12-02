# Pundi

Catatan celengan pribadi yang simpel buat Android dan Windows. Semua data disimpan lokal di perangkat kamu terlebih dahulu, jadi tetap jalan normal meski lagi tidak ada internet. Kalau mau nyambung antar HP dan laptop, ada sinkronisasi opsional lewat Google Drive pribadi kamu sendiri.

## Unduh & Live Preview

- **Coba langsung di browser (Mobile & Desktop):** [https://alfavz.github.io/pundi/demo.html](https://alfavz.github.io/pundi/demo.html)
- **File instalasi `.apk` (Android) dan `.exe` (Windows x64):** tersedia di halaman [Releases](https://github.com/alfavz/pundi/releases).

## Preview Tampilan

Mau coba klik langsung tanpa instal? Buka [Live Interactive Preview](https://alfavz.github.io/pundi/demo.html).

### Windows Desktop (`.exe`)

| Tema Terang (Beranda) | Tema Gelap (Pengaturan & Sync) |
| --- | --- |
| ![Windows Light](docs/screenshots/desktop-light.png) | ![Windows Dark](docs/screenshots/desktop-dark.png) |

### Android Mobile (`.apk`)

<p>
  <img src="docs/screenshots/mobile-light.jpg" alt="Android Light" width="270" />
  <img src="docs/screenshots/mobile-dark.jpg" alt="Android Dark" width="270" />
</p>

## Fitur Utama

- Catat target tabungan dengan foto target (atau ikon bawaan + pilihan warna).
- Catat setoran, penarikan, riwayat transaksi, serta filter dan urutan celengan.
- Kalender tabungan untuk memantau aktivitas setor dan tarik per tanggal.
- Pengingat menabung berjadwal (di Android pakai notifikasi lokal, ikut tersinkron ke Desktop).
- Ekspor laporan PDF dan cadangan JSON (backup/restore manual kapan saja).
- Sinkronisasi pintar Google Drive (`appDataFolder`):
  - Tidak memakai server pihak ketiga.
  - Tidak ada upload sia-sia saat tidak ada perubahan data (`NO_OP`).
  - Foto target dikompres sekali dan disimpan terpisah berdasarkan hash konten, jadi setor/tarik harian tidak mengunggah ulang foto.
  - Tetap aman digabung kalau kedua perangkat sempat dipakai dalam kondisi offline.

## Struktur Project

- `app/` - Aplikasi Android (Kotlin + Jetpack Compose, minSdk 26, targetSdk 34).
- `desktop/` - Aplikasi Desktop Windows (Go + Edge WebView2, `CGO_ENABLED=0`, satu file `.exe`).
- `.github/workflows/build-release.yml` - Workflow GitHub Actions untuk build Android APK & Windows EXE.
- `GOOGLE_DRIVE_SETUP.md` - Catatan konfigurasi OAuth Google Cloud.
- `PRIVACY.md` - Kebijakan privasi aplikasi Pundi.

## Cara Build Lokal

### Android (`.apk`)

Butuh JDK 17 dan Android SDK 34:

```bash
gradle testDebugUnitTest --no-daemon --max-workers=1
gradle assembleRelease --no-daemon --max-workers=1
```

Catatan: file keystore rilis lokal sengaja di-ignore dari git agar tidak bocor ke publik. Jika build dari clone baru, sesuaikan `signingConfigs` di `app/build.gradle.kts` atau pakai GitHub Secrets.

### Windows Desktop (`.exe`)

Butuh Go 1.22+ (cross-compile dari Linux juga jalan tanpa CGO):

```bash
cd desktop
go test -v ./...
CGO_ENABLED=0 GOOS=windows GOARCH=amd64 go build \
  -ldflags="-s -w -H=windowsgui -X id.pundi.desktop/internal/sync.DefaultClientID=YOUR_CLIENT_ID -X id.pundi.desktop/internal/sync.DefaultClientSecret=YOUR_CLIENT_SECRET" \
  -o ../Pundi-v1.0-windows-x64.exe ./cmd/pundi
```

## Kebijakan Privasi & OAuth

Lihat [PRIVACY.md](./PRIVACY.md) dan panduan penyiapan Drive di [GOOGLE_DRIVE_SETUP.md](./GOOGLE_DRIVE_SETUP.md).
