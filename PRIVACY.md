# Kebijakan Privasi Pundi

Terakhir diperbarui: 2 Desember 2026

Pundi adalah aplikasi pencatat tabungan/celengan pribadi untuk Android dan Windows yang dirancang dengan pendekatan lokal (*offline-first*). Kebijakan privasi ini menjelaskan data apa saja yang diakses dan bagaimana cara kerjanya.

## 1. Penyimpanan Data Lokal

Semua data celengan, nominal, catatan transaksi, pengingat, serta foto target disimpan secara lokal di perangkat Anda (SQLite & penyimpanan internal di Android, atau folder konfigurasi lokal di Windows). Developer tidak memiliki server backend untuk menyimpan atau membaca data tabungan Anda.

## 2. Sinkronisasi Google Drive (Opsional)

Jika Anda memilih untuk menekan tombol **Hubungkan Google Drive**, aplikasi hanya meminta izin akses:

- `https://www.googleapis.com/auth/drive.appdata`

Ruang lingkup (*scope*) ini **hanya** mengizinkan Pundi membaca dan menulis file miliknya sendiri (`pundi-sync.json` dan gambar terkompresi `img_*.jpg`) di folder tersembunyi khusus aplikasi (`appDataFolder`) pada akun Google Drive Anda sendiri.

Pundi **tidak dapat** melihat, membaca, mengubah, maupun menghapus file pribadi lain di Google Drive Anda.

## 3. Tanpa Pelacakan & Pihak Ketiga

- Tidak ada analitik, iklan, *tracking*, atau pengiriman data ke layanan pihak ketiga.
- Token akses Google Drive disimpan secara lokal menggunakan penyimpanan perangkat masing-masing (terenkripsi DPAPI di Windows, dikelola Google Play Services di Android).

## 4. Menghapus Data atau Mencabut Akses

- Anda dapat memutuskan sambungan Google Drive kapan saja lewat menu **Pengaturan** di dalam aplikasi.
- Anda juga dapat mencabut izin Pundi langsung melalui pengaturan akun Google Anda pada bagian **Third-party apps & services** (Akses aplikasi pihak ketiga).
- Menghapus aplikasi atau file data lokal akan menghapus seluruh catatan lokal di perangkat tersebut.

## 5. Kontak

Jika ada pertanyaan terkait privasi atau kode sumber aplikasi ini, silakan hubungi developer melalui halaman repository GitHub proyek ini.
