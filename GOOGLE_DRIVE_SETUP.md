# Panduan Pengaturan Sinkronisasi Google Drive Pundi

Dokumen ini menjelaskan cara menyiapkan Google Cloud OAuth **satu kali saja** agar pengguna aplikasi **Pundi Android (`.apk`)** dan **Pundi Desktop Windows (`.exe`)** dapat menekan tombol **Hubungkan Google Drive** tanpa server backend tambahan.

## Kenapa Aman & Ringan?

- Pundi hanya meminta izin **`https://www.googleapis.com/auth/drive.appdata`** (cakupan **non-sensitif**, khusus folder tersembunyi `appDataFolder` milik aplikasi ini sendiri). Pundi **tidak bisa** melihat atau mengubah file pribadi lain di Google Drive pengguna.
- **Zero wasted upload:** Sebelum mengirim data, Pundi mengecek `appProperties.sha256` metadata file `pundi-sync.json` dan status perubahan lokal (`isDirty`). Jika tidak ada perubahan, tidak ada unggahan maupun unduhan.
- **Foto terkompresi terpisah:** Foto target dikompres ke JPEG maksimal `800px` dengan nama `img_<sha256>.jpg`, sehingga setoran/penarikan harian tidak pernah mengunggah ulang foto.

---

## Langkah 1: Buat Project & Aktifkan Google Drive API

1. Buka [Google Cloud Console](https://console.cloud.google.com/).
2. Buat project baru (misalnya `Pundi-Celengan`).
3. Masuk ke **APIs & Services -> Library**, cari **Google Drive API**, lalu klik **Enable**.

## Langkah 2: Atur OAuth Consent Screen

1. Masuk ke **Google Auth Platform / OAuth consent screen**.
2. Pilih User Type **External** lalu lengkapi nama aplikasi (`Pundi`), email dukungan, dan kontak developer.
3. Pada bagian **Data Access / Scopes**, tambahkan scope:
   - `https://www.googleapis.com/auth/drive.appdata`
4. Selama belum dipublikasikan ke semua akun publik, tambahkan email akun Google Anda pada **Test users** (atau klik **Publish App** ke mode Production agar semua user bisa login tanpa verifikasi berat karena hanya memakai scope `drive.appdata`).

## Langkah 3: Buat OAuth Client untuk Android (`.apk`)

Di **Clients / Credentials -> Create OAuth client ID**:
- **Application type:** `Android`
- **Package name:** `id.pundi.app`
- **SHA-1 certificate fingerprint:**
  ```text
  16:C2:85:F5:79:FC:C6:D6:4D:9B:87:07:C9:02:B6:80:4C:1A:D5:7B
  ```
- Klik **Create**. Android menggunakan Google Play Services Auth sehingga otomatis mengenali aplikasi dari kombinasi `id.pundi.app` + SHA-1 tanpa perlu menanam secret di APK.

## Langkah 4: Buat OAuth Client untuk Windows Desktop (`.exe`)

Di **Clients / Credentials -> Create OAuth client ID**:
- **Application type:** `Desktop app`
- **Name:** `Pundi Desktop Windows`
- Catat **Client ID** (misalnya `123456-xxx.apps.googleusercontent.com`) dan **Client Secret**.

Pasang **Client ID** dan **Client Secret** tersebut saat build (jangan pernah commit file JSON ke repository publik):
1. **Via GitHub Secrets (saat build di GitHub Actions):**
   Tambahkan secret di repository GitHub (`Settings -> Secrets and variables -> Actions`):
   - `GOOGLE_DESKTOP_CLIENT_ID`
   - `GOOGLE_DESKTOP_CLIENT_SECRET`
   Workflow `.github/workflows/build-release.yml` otomatis menyuntikkannya ke binary `.exe` lewat `-ldflags`.
2. **Via build lokal:**
   Suntikkan dengan flag `-ldflags="-X id.pundi.desktop/internal/sync.DefaultClientID=... -X id.pundi.desktop/internal/sync.DefaultClientSecret=..."` agar pengguna tinggal menekan **Hubungkan Google Drive** tanpa konfigurasi manual apa pun.
