# Menjalankan UntungPas di laptop (Windows atau Mac)

Yang dibutuhkan:

- **Android Studio** dan **DB Browser for SQLite** (sudah diunduh).
- **Internet** untuk pertama kali (unduhannya beberapa GB). Setelah terpasang, aplikasinya sendiri berjalan tanpa internet.
- Ruang kosong di laptop kira-kira 15 GB.

Nama menu di Android Studio berbahasa Inggris dan bisa sedikit berbeda antarversi.

## 1. Mengambil kode aplikasi

Pilih salah satu.

**Cara A: dikirimi berkas ZIP** (paling mudah). Minta ZIP dari pemilik proyek, lalu kerjakan nomor 3 dan 4 pada daftar Cara B.

**Cara B: unduh dari GitHub.** Repositorinya privat, jadi pemilik harus menambahkan akun GitHub Anda dulu (GitHub → repo `untungpas` → **Settings** → **Collaborators** → **Add people**).

1. Terima undangan yang masuk ke email, lalu buka <https://github.com/arthuruya/untungpas>.
2. Klik tombol hijau **Code** → **Download ZIP**.
3. Ekstrak ZIP. Windows: klik kanan → **Extract All**. Mac: klik dua kali.
4. Taruh foldernya di tempat yang namanya sederhana, misalnya `Documents`. Hindari folder OneDrive.

Folder yang benar adalah folder yang di dalamnya langsung ada `app`, `gradle`, dan `settings.gradle.kts`.

## 2. Menyiapkan Android Studio

1. Pasang Android Studio, lalu buka.
2. Di jendela **Setup Wizard**, pilih **Standard**, setujui semua lisensi (**Accept**), klik **Finish**. Tunggu unduhan selesai.
3. Jika ada tawaran **Update**, pasang. Proyek ini butuh Android Studio **versi terbaru**.

## 3. Membuka proyek

1. Di layar awal Android Studio, klik **Open**.
2. Pilih folder proyek tadi, klik **OK** / **Open**.
3. Jika muncul pertanyaan **Trust project**, pilih **Trust**.
4. Tunggu **Gradle Sync** di bagian bawah sampai selesai. Pertama kali bisa 5 sampai 20 menit. Jangan ditutup.
5. Jika muncul tautan biru seperti **Install missing SDK** atau **Install missing platform**, klik dan ikuti sampai selesai.
6. Jika ditawari **Upgrade** untuk Gradle atau Android Gradle Plugin, **tolak** (tutup saja).

## 4. Membuat HP virtual (emulator)

1. Buka **Device Manager** (ikon HP di sisi kanan, atau menu **Tools** → **Device Manager**).
2. Klik **+** → **Create Virtual Device**.
3. Pilih **Phone** → **Pixel 7** → **Next**.
4. Pilih gambar sistem **API 35** (atau yang lebih baru). Klik ikon unduh bila belum ada.
5. Klik **Finish**.

## 5. Menjalankan aplikasi

1. Di bagian atas, pastikan pilihan konfigurasi **app** dan perangkatnya **Pixel 7**.
2. Klik tombol **▶ Run** (segitiga hijau).
3. Tunggu. Emulator menyala, lalu UntungPas terbuka sendiri.

## 6. Mencoba aplikasi

1. Pilih **Coba data contoh** (usaha fiktif Roti Bu Sari).
2. Masuk dengan salah satu akun. Password semuanya `contoh123`.

| Username | Peran |
|---|---|
| `pemilik` | Semua akses |
| `operator` | Mencatat produksi dan bahan |
| `keuangan` | Biaya, harga bahan, laporan |
| `manajer` | Membaca laporan, mengatur markup |

Jangan pilih **Mulai usaha saya** kalau ingin tetap memakai data contoh: pilihan itu menghapus semuanya.

## 7. Mengambil tangkapan layar

Klik ikon **kamera** di bilah samping emulator. Gambar tersimpan di laptop (biasanya di Desktop).

## 8. Melihat database

Ikuti [PANDUAN-DB-BROWSER.md](PANDUAN-DB-BROWSER.md). Berkasnya ada di `app/src/main/assets/hpp.db`. Salin dulu, lalu buka salinannya.

## Opsional: pakai HP Android asli

Jika emulator terlalu berat (Android minimal versi 8):

1. Di HP: **Pengaturan** → **Tentang ponsel** → ketuk **Nomor bentukan** (Build number) 7 kali.
2. Buka **Opsi pengembang**, nyalakan **Debugging USB**.
3. Sambungkan dengan kabel USB, pilih **Izinkan** di HP.
4. Di Android Studio, pilih nama HP Anda di daftar perangkat, klik **▶ Run**.

## Jika ada masalah

| Gejala | Yang dilakukan |
|---|---|
| Sync gagal karena unduhan | Periksa internet, lalu **File** → **Sync Project with Gradle Files** |
| Pesan tentang versi Android Gradle Plugin tidak didukung | **Perbarui Android Studio** (Windows: **Help** → **Check for Updates**; Mac: menu **Android Studio** → **Check for Updates**) |
| Pesan `SDK location not found` | Hapus berkas `local.properties` di folder proyek, tutup lalu buka lagi proyeknya |
| Emulator tidak menyala atau sangat lambat | Tutup aplikasi lain; di Windows pastikan virtualisasi aktif; atau pakai HP asli |
| Masih gagal | Foto pesan error yang berwarna merah dan kirimkan ke pemilik proyek |
