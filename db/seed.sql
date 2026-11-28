-- Data contoh: usaha fiktif "Roti Bu Sari". Every password is contoh123.
-- Numbers are scaled: uang x100, qty/stok x1000, persen/jam x100.

PRAGMA foreign_keys = ON;
BEGIN;

INSERT INTO pengguna (id, nama, username, password_hash, peran, aktif, kode_pemulihan_hash) VALUES
  (1, 'Sari (Pemilik)', 'pemilik', 'pbkdf2_sha256$210000$ZH6RX/OIIXb2ca2p9CZr6Q==$GJeHuKpM3xtYVbwUn4odyxWKjV8caZlgttLlwcu7iCo=', 'pemilik', 1, NULL),
  (2, 'Budi (Operator)', 'operator', 'pbkdf2_sha256$210000$j9N51VtDu0Ag1bLvnOGILg==$qA0xhSO1r4+qR4NZ++bazeZIrLRiOEw61joIqLP+bq0=', 'operator', 1, NULL),
  (3, 'Dewi (Keuangan)', 'keuangan', 'pbkdf2_sha256$210000$a7SmhVjidB9ZJtT6VPkYOQ==$EKl3dr7i/flrX/1XTPqMlsEcMNgslt41bdv6teP/I20=', 'keuangan', 1, NULL),
  (4, 'Rina (Manajer)', 'manajer', 'pbkdf2_sha256$210000$HjxRJyYn4TV+yYcTB0a84w==$tuRwX1bAc41iOso+r3iF4/vBEsChiLhj7zGIeOxjpT8=', 'manajer', 1, NULL);

INSERT INTO produk (id, nama, satuan, markup_default, kelipatan_pembulatan, aktif) VALUES
  (1, 'Roti coklat', 'pcs', 3000, 10000, 1),   -- markup 30%, kelipatan Rp100
  (2, 'Donat gula',  'pcs', 2500, 50000, 1);   -- markup 25%, kelipatan Rp500

-- harga_satuan is the current master price; Coklat batang is menipis.
INSERT INTO bahan_baku (id, nama, satuan, harga_satuan, stok, stok_minimum, aktif) VALUES
  (1, 'Tepung terigu',   'kg',     1300000, 25000, 10000, 1),
  (2, 'Coklat batang',   'kg',     2000000,  1500,  2000, 1),
  (3, 'Gula pasir',      'kg',     1600000,  8000,  3000, 1),
  (4, 'Telur',           'kg',     2800000,  5000,  2000, 1),
  (5, 'Mentega',         'kg',     3600000,  3000,  1000, 1),
  (6, 'Ragi instan',     'bungkus', 500000, 12000,  5000, 1),
  (7, 'Gas elpiji 3 kg', 'tabung', 2200000,  2000,  1000, 1),
  (8, 'Pewarna lama',    'botol',   900000,     0,     0, 0);

INSERT INTO resep (id, produk_id, nama, hasil_standar, mode_bop, bop_persentase) VALUES
  (1, 1, 'Roti coklat 100 pcs', 100, 'langsung', NULL);
INSERT INTO resep_bahan (id, resep_id, bahan_baku_id, qty) VALUES
  (1, 1, 1, 10000),
  (2, 1, 2, 3000);
INSERT INTO resep_tenaga_kerja (id, resep_id, keterangan, jam, tarif_per_jam) VALUES
  (1, 1, 'Pembuat adonan dan pemanggang', 400, 1000000);
INSERT INTO resep_bop_item (id, resep_id, keterangan, nominal) VALUES
  (1, 1, 'Gas dan listrik', 3000000);

-- 1: contoh hitung (total Rp250.000, 100 dibuat, 3 reject, harga jual Rp3.400)
-- 2: dari Resep, harga tepung naik     3: BOP persentase BTKL     4: masih Draft
INSERT INTO batch_produksi (id, produk_id, resep_id, tanggal, jumlah_diproduksi, jumlah_reject, status,
    mode_bop, bop_persentase, markup_persen, dibuat_oleh, dibuat_pada, diubah_oleh, diubah_pada) VALUES
  (1, 1, NULL, '2026-11-16', 100, 3, 'lengkap', 'langsung', NULL, 3000, 2, '2026-11-16 07:00:00', 3, '2026-11-16 15:00:00'),
  (2, 1, 1,    '2026-11-20', 100, 0, 'lengkap', 'langsung', NULL, 3000, 3, '2026-11-20 15:00:00', NULL, NULL),
  (3, 2, NULL, '2026-11-24',  60, 2, 'lengkap', 'persentase_btkl', 5000, 4000, 3, '2026-11-24 15:00:00', 4, '2026-11-24 16:00:00'),
  (4, 1, NULL, '2026-11-27',  80, 1, 'draft', NULL, NULL, NULL, 2, '2026-11-27 07:00:00', NULL, NULL);

INSERT INTO pemakaian_bahan (id, batch_produksi_id, bahan_baku_id, qty, harga_satuan) VALUES
  (1, 1, 1, 10000, 1200000),
  (2, 1, 2,  3000, 2000000),
  (3, 2, 1, 10000, 1300000),
  (4, 2, 2,  3000, 2000000),
  (5, 3, 1,  5000, 1300000),
  (6, 3, 3,  2000, 1600000),
  (7, 3, 7,   500, 2200000),
  (8, 4, 1,  8000, 1300000),
  (9, 4, 2,  2500, 2000000);

INSERT INTO baris_tenaga_kerja (id, batch_produksi_id, keterangan, jam, tarif_per_jam) VALUES
  (1, 1, 'Pembuat adonan dan pemanggang', 400, 1000000),
  (2, 2, 'Pembuat adonan dan pemanggang', 400, 1000000),
  (3, 3, 'Borongan membuat donat',        100, 6000000);

INSERT INTO bop_item (id, batch_produksi_id, keterangan, nominal) VALUES
  (1, 1, 'Gas dan listrik', 3000000),
  (2, 2, 'Gas dan listrik', 3000000);

INSERT INTO log_aktivitas (id, pengguna_id, aksi, subjek_jenis, subjek_id, keterangan, dibuat_pada) VALUES
  (1, 2, 'buat_batch',        'batch_produksi', 1, NULL, '2026-11-16 07:00:00'),
  (2, 3, 'ubah_batch',        'batch_produksi', 1, 'HPP/unit 2577.32, harga jual 3400.00', '2026-11-16 15:00:00'),
  (3, 3, 'lengkapi_batch',    'batch_produksi', 1, 'HPP/unit 2577.32, harga jual 3400.00', '2026-11-16 15:00:00'),
  (4, 3, 'buat_resep',        'resep',          1, 'Dari batch #1', '2026-11-17 09:00:00'),
  (5, 3, 'ubah_harga_bahan',  'bahan_baku',     1, 'Harga Tepung terigu: 12000.00 → 13000.00', '2026-11-20 15:00:00'),
  (6, 3, 'buat_batch',        'batch_produksi', 2, 'HPP/unit 2600.00, harga jual 3400.00', '2026-11-20 15:00:00'),
  (7, 3, 'lengkapi_batch',    'batch_produksi', 2, 'HPP/unit 2600.00, harga jual 3400.00', '2026-11-20 15:00:00'),
  (8, 3, 'buat_batch',        'batch_produksi', 3, 'HPP/unit 3413.79, harga jual 4500.00', '2026-11-24 15:00:00'),
  (9, 3, 'lengkapi_batch',    'batch_produksi', 3, 'HPP/unit 3413.79, harga jual 4500.00', '2026-11-24 15:00:00'),
  (10, 4, 'ubah_markup_batch', 'batch_produksi', 3, 'Markup batch #3: 40.00%', '2026-11-24 16:00:00'),
  (11, 2, 'buat_batch',       'batch_produksi', 4, NULL, '2026-11-27 07:00:00');

COMMIT;
