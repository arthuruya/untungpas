# UntungPas: hasil grilling (28 November 2026)

Kosakata ada di [`../CONTEXT.md`](../CONTEXT.md). Gambar 4.1 (ERD) dan Tabel 2.1 hanya **contoh**, bukan skema yang wajib diikuti.

## Keputusan

| Topik | Keputusan |
|---|---|
| Nama | **UntungPas** (dipilih Claude atas permintaan "mudah diingat"). Package tetap `com.example.hpp`, belum untuk Play Store |
| Bentuk | Aplikasi Android, offline, satu perangkat, Bahasa Indonesia |
| Dasar domain | Model prototype web (`../../website/CONTEXT.md`, `RENCANA.md`), dilengkapi |
| Teknologi | Kotlin, Jetpack Compose, Material 3, Room. Penambahan dependency ini sudah disetujui. minSdk 26 |
| Peran | Pemilik (semua akses) + Operator, Keuangan, Manajer. Peran Administrator dihapus (28 November 2026); tugasnya dipegang Pemilik |
| Stok | Sederhana: stok, stok minimum, Tambah stok. Tanpa supplier, FIFO, atau rata-rata |
| Stok vs batch | Berkurang saat batch disimpan (termasuk Draft). Edit menyesuaikan selisih. Hapus mengembalikan. Stok minus boleh, dengan peringatan |
| Hapus batch | Draft oleh pembuatnya atau Pemilik (bukan Keuangan jika bukan pembuatnya); Lengkap hanya Pemilik atau Keuangan. Tercatat di log |
| Tambahan | Backup/pulihkan, bagikan PDF dan CSV, beranda ringkas, data contoh |
| Di luar cakupan | Catat penjualan/POS, foto produk |
| Database | `hpp.db` dibuat lewat `sqlite3`, **sudah berisi data contoh fiktif**, diperiksa di DB Browser, ditanam di `app/src/main/assets/` |
| Desain | Teal `#0F766E` default. Pilihan teal / oranye / navy; Terang / Gelap / Ikut sistem |
| Lupa password | Kode pemulihan untuk Pemilik; akun lain direset Pemilik |
| Folder | Android di `android/`, web Laravel tetap di `website/` sebagai arsip |

## Data contoh dan akun pertama

Diturunkan dari "DB sudah berisi contoh data" (usulan Claude, koreksi jika salah):

- Buka pertama kali: **Coba data contoh** atau **Mulai usaha saya**.
- Akun demo: `pemilik`, `operator`, `keuangan`, `manajer`; password `contoh123`.
- **Mulai usaha saya** (juga ada di Pengaturan, khusus Pemilik) menghapus semua data contoh termasuk akun demo, lalu membuat akun Pemilik dan kode pemulihan. Perlu konfirmasi.

## Hak akses

Pemilik boleh semua baris.

| Aksi | Operator | Keuangan | Manajer |
|---|---|---|---|
| Buat batch, isi pemakaian bahan | ya | ya | - |
| Isi BTKL dan BOP | - | ya | - |
| Ubah harga bahan baku | - | ya | - |
| Tambah stok | ya | ya | - |
| Buat dan ubah Resep | ya | ya | - |
| Baca semua data dan laporan | batch sendiri | ya | ya |
| Markup, kelipatan pembulatan | - | - | ya |
| Kelola produk dan bahan (selain harga) | ya | ya | - |
| Kelola pengguna | - | - | - |
| Backup dan pulihkan | - | - | - |

Pemilik tidak dapat menonaktifkan, menghapus, atau mengganti peran akunnya sendiri, sehingga selalu ada Pemilik aktif.

## Default dari Claude (belum dibantah)

- Uang disimpan sebagai INTEGER sen, jumlah sebagai seperseribu. Lihat [ADR 0001](adr/0001-angka-sebagai-integer.md).
- File backup tidak dienkripsi; berisi data usaha dan hash password.
- Pemilik hanya satu akun: akun baru hanya bisa Operator, Keuangan, atau Manajer.
- Akun yang sudah tercatat di batch atau log tidak bisa dihapus, hanya Nonaktif (perilaku web).
- Setelah pulihkan backup, tombol "Mulai usaha saya" tidak ditampilkan lagi, juga jika backup berisi data contoh (agar data asli tidak pernah terhapus).

## Belum diputuskan

- Syarat dosen dan deadline: tanyakan ke kelompok.
- ERD aplikasi berbeda dari Gambar 4.1 (ada Resep, stok, tanpa tabel hasil HPP). Makalah perlu disesuaikan atau perbedaannya dijelaskan.
- Kelipatan pembulatan dibaca dari Produk, tidak disalin ke batch: mengubahnya ikut mengubah harga jual batch lama (perilaku web).
- "Manajer baca semua" dan "Operator hanya batch sendiri" belum dikonfirmasi kelompok.
