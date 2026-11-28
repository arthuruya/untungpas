# Membuka database UntungPas dengan DB Browser for SQLite

Database contoh: `app/src/main/assets/hpp.db`. Isinya usaha fiktif **Roti Bu Sari**.

Nama menu di bawah memakai bahasa Inggris. Jika DB Browser Anda berbahasa lain, urutan tab dan tombolnya sama.

## 0. Membuat ulang database (hanya jika perlu)

Buka Terminal di folder `android`, ketik `db/build.sh`, tekan Enter. Isi `hpp.db` dibuat ulang dari `db/schema.sql` dan `db/seed.sql`.

## 1. Membuka

Supaya berkas asli tidak berubah, **salin dulu** `hpp.db` ke folder lain (misalnya Desktop) dan buka salinannya.

1. Jalankan **DB Browser for SQLite**.
2. Klik **Open Database** di bagian atas.
3. Pilih salinan `hpp.db`, klik **Open**.

## 2. Melihat daftar tabel dan kolom

1. Klik tab **Database Structure**.
2. Klik segitiga di samping **Tables** untuk melihat 12 tabel.
3. Klik segitiga di samping nama tabel untuk melihat kolom dan tipenya.
4. **Views** berisi `v_...`: data yang sama, tetapi angkanya sudah mudah dibaca.

## 3. Melihat isi data

1. Klik tab **Browse Data**.
2. Di kotak pilihan **Table**, pilih misalnya `v_bahan_baku`.
3. Untuk menyaring, ketik di kotak **Filter** di bawah judul kolom (misalnya `menipis`).
4. Klik judul kolom untuk mengurutkan.

### Mengapa angka di tabel asli besar sekali?

Supaya hitungan tidak meleset, angka disimpan sebagai bilangan bulat:

| Jenis | Disimpan | Contoh |
|---|---|---|
| Uang | dikali 100 (sen) | `257732` = Rp2.577,32 |
| Jumlah bahan dan stok | dikali 1000 | `1500` = 1,5 kg |
| Persen dan jam | dikali 100 | `3000` = 30% |

Gunakan view `v_...` untuk membaca angka asli.

## 4. Menjalankan query

1. Klik tab **Execute SQL**.
2. Salin salah satu query di bawah ke kotak tulis.
3. Klik tombol **▶** (Execute all), atau tekan `Cmd+Return` (Windows: `Ctrl+Return`).
4. Hasil muncul di bawah kotak tulis.

Bahan yang menipis:

```sql
SELECT nama, stok, stok_minimum, satuan
FROM v_bahan_baku
WHERE keterangan_stok = 'menipis';
```

Biaya bahan baku (BBB) tiap batch:

```sql
SELECT batch_produksi_id AS batch, SUM(subtotal_rp) AS bbb
FROM v_pemakaian_bahan
GROUP BY batch_produksi_id;
```

Rincian bahan batch contoh (batch 1):

```sql
SELECT bahan, qty, satuan, harga_satuan_rp, subtotal_rp
FROM v_pemakaian_bahan
WHERE batch_produksi_id = 1;
```

Hasil HPP **tidak disimpan** di database; aplikasi menghitungnya setiap kali ditampilkan. Untuk batch 1: BBB Rp180.000 + BTKL Rp40.000 + BOP Rp30.000 = Rp250.000; dibagi 97 unit layak jual = Rp2.577,32.

## 5. Melihat hubungan antar tabel (ERD)

DB Browser **tidak menggambar diagram ERD**. Hubungan antar tabel dapat dilihat begini:

1. Buka tab **Database Structure**.
2. Lihat kolom **Schema** pada baris tabel (lebarkan jendela bila terpotong). Cari tulisan `FOREIGN KEY(...) REFERENCES ...`.
3. Atau jalankan query ini di tab **Execute SQL**:

```sql
SELECT m.name AS tabel, f."from" AS kolom, f."table" AS merujuk_ke, f.on_delete AS saat_dihapus
FROM sqlite_master m, pragma_foreign_key_list(m.name) f
WHERE m.type = 'table'
ORDER BY 1, 2;
```

Gambar hubungannya (tampil sebagai diagram di GitHub atau editor yang mendukung Mermaid):

```mermaid
erDiagram
    produk ||--o{ resep : punya
    produk ||--o{ batch_produksi : punya
    resep |o--o{ batch_produksi : mengisi
    resep ||--o{ resep_bahan : berisi
    resep ||--o{ resep_tenaga_kerja : berisi
    resep ||--o{ resep_bop_item : berisi
    bahan_baku ||--o{ resep_bahan : dipakai
    bahan_baku ||--o{ pemakaian_bahan : dipakai
    batch_produksi ||--o{ pemakaian_bahan : berisi
    batch_produksi ||--o{ baris_tenaga_kerja : berisi
    batch_produksi ||--o{ bop_item : berisi
    pengguna ||--o{ batch_produksi : mencatat
    pengguna |o--o{ log_aktivitas : melakukan
```

## 6. Akun demo

Password semuanya `contoh123`: `pemilik`, `operator`, `keuangan`, `manajer`. Di database hanya tersimpan hash-nya (PBKDF2), bukan password asli.

## Perhatian

- Jangan klik **Write Changes** pada berkas asli di `assets`. Jika terlanjur, jalankan `db/build.sh` lagi.
- Database yang sedang dipakai di HP berbeda dari berkas ini: data yang diketik di aplikasi tidak muncul di `assets/hpp.db`.
