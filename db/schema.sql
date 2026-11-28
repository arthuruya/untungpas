-- UntungPas database schema. Tables and indexes are copied from Room's export
-- (app/schemas/.../1.json); change data/Entitas.kt and this file together.
-- Scaled integers (docs/adr/0001): uang x100 (sen), qty/stok x1000, persen/jam x100.

PRAGMA foreign_keys = ON;
PRAGMA user_version = 1;

CREATE TABLE IF NOT EXISTS `pengguna` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nama` TEXT NOT NULL, `username` TEXT NOT NULL, `password_hash` TEXT NOT NULL, `peran` TEXT NOT NULL, `aktif` INTEGER NOT NULL, `kode_pemulihan_hash` TEXT);
CREATE UNIQUE INDEX IF NOT EXISTS `index_pengguna_username` ON `pengguna` (`username`);

CREATE TABLE IF NOT EXISTS `produk` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nama` TEXT NOT NULL, `satuan` TEXT NOT NULL, `markup_default` INTEGER NOT NULL, `kelipatan_pembulatan` INTEGER NOT NULL, `aktif` INTEGER NOT NULL);

CREATE TABLE IF NOT EXISTS `bahan_baku` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nama` TEXT NOT NULL, `satuan` TEXT NOT NULL, `harga_satuan` INTEGER NOT NULL, `stok` INTEGER NOT NULL, `stok_minimum` INTEGER NOT NULL, `aktif` INTEGER NOT NULL);

CREATE TABLE IF NOT EXISTS `resep` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `produk_id` INTEGER NOT NULL, `nama` TEXT NOT NULL, `hasil_standar` INTEGER NOT NULL, `mode_bop` TEXT, `bop_persentase` INTEGER, FOREIGN KEY(`produk_id`) REFERENCES `produk`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT );
CREATE INDEX IF NOT EXISTS `index_resep_produk_id` ON `resep` (`produk_id`);

CREATE TABLE IF NOT EXISTS `resep_bahan` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `resep_id` INTEGER NOT NULL, `bahan_baku_id` INTEGER NOT NULL, `qty` INTEGER NOT NULL, FOREIGN KEY(`resep_id`) REFERENCES `resep`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`bahan_baku_id`) REFERENCES `bahan_baku`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT );
CREATE INDEX IF NOT EXISTS `index_resep_bahan_resep_id` ON `resep_bahan` (`resep_id`);
CREATE INDEX IF NOT EXISTS `index_resep_bahan_bahan_baku_id` ON `resep_bahan` (`bahan_baku_id`);

CREATE TABLE IF NOT EXISTS `resep_tenaga_kerja` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `resep_id` INTEGER NOT NULL, `keterangan` TEXT NOT NULL, `jam` INTEGER NOT NULL, `tarif_per_jam` INTEGER NOT NULL, FOREIGN KEY(`resep_id`) REFERENCES `resep`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE );
CREATE INDEX IF NOT EXISTS `index_resep_tenaga_kerja_resep_id` ON `resep_tenaga_kerja` (`resep_id`);

CREATE TABLE IF NOT EXISTS `resep_bop_item` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `resep_id` INTEGER NOT NULL, `keterangan` TEXT NOT NULL, `nominal` INTEGER NOT NULL, FOREIGN KEY(`resep_id`) REFERENCES `resep`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE );
CREATE INDEX IF NOT EXISTS `index_resep_bop_item_resep_id` ON `resep_bop_item` (`resep_id`);

CREATE TABLE IF NOT EXISTS `batch_produksi` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `produk_id` INTEGER NOT NULL, `resep_id` INTEGER, `tanggal` TEXT NOT NULL, `jumlah_diproduksi` INTEGER NOT NULL, `jumlah_reject` INTEGER NOT NULL, `status` TEXT NOT NULL, `mode_bop` TEXT, `bop_persentase` INTEGER, `markup_persen` INTEGER, `dibuat_oleh` INTEGER NOT NULL, `dibuat_pada` TEXT NOT NULL, `diubah_oleh` INTEGER, `diubah_pada` TEXT, FOREIGN KEY(`produk_id`) REFERENCES `produk`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`resep_id`) REFERENCES `resep`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`dibuat_oleh`) REFERENCES `pengguna`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , FOREIGN KEY(`diubah_oleh`) REFERENCES `pengguna`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT );
CREATE INDEX IF NOT EXISTS `index_batch_produksi_tanggal_produk_id` ON `batch_produksi` (`tanggal`, `produk_id`);
CREATE INDEX IF NOT EXISTS `index_batch_produksi_produk_id` ON `batch_produksi` (`produk_id`);
CREATE INDEX IF NOT EXISTS `index_batch_produksi_resep_id` ON `batch_produksi` (`resep_id`);
CREATE INDEX IF NOT EXISTS `index_batch_produksi_dibuat_oleh` ON `batch_produksi` (`dibuat_oleh`);
CREATE INDEX IF NOT EXISTS `index_batch_produksi_diubah_oleh` ON `batch_produksi` (`diubah_oleh`);

CREATE TABLE IF NOT EXISTS `pemakaian_bahan` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `batch_produksi_id` INTEGER NOT NULL, `bahan_baku_id` INTEGER NOT NULL, `qty` INTEGER NOT NULL, `harga_satuan` INTEGER NOT NULL, FOREIGN KEY(`batch_produksi_id`) REFERENCES `batch_produksi`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`bahan_baku_id`) REFERENCES `bahan_baku`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT );
CREATE INDEX IF NOT EXISTS `index_pemakaian_bahan_batch_produksi_id` ON `pemakaian_bahan` (`batch_produksi_id`);
CREATE INDEX IF NOT EXISTS `index_pemakaian_bahan_bahan_baku_id` ON `pemakaian_bahan` (`bahan_baku_id`);

CREATE TABLE IF NOT EXISTS `baris_tenaga_kerja` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `batch_produksi_id` INTEGER NOT NULL, `keterangan` TEXT NOT NULL, `jam` INTEGER NOT NULL, `tarif_per_jam` INTEGER NOT NULL, FOREIGN KEY(`batch_produksi_id`) REFERENCES `batch_produksi`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE );
CREATE INDEX IF NOT EXISTS `index_baris_tenaga_kerja_batch_produksi_id` ON `baris_tenaga_kerja` (`batch_produksi_id`);

CREATE TABLE IF NOT EXISTS `bop_item` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `batch_produksi_id` INTEGER NOT NULL, `keterangan` TEXT NOT NULL, `nominal` INTEGER NOT NULL, FOREIGN KEY(`batch_produksi_id`) REFERENCES `batch_produksi`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE );
CREATE INDEX IF NOT EXISTS `index_bop_item_batch_produksi_id` ON `bop_item` (`batch_produksi_id`);

CREATE TABLE IF NOT EXISTS `log_aktivitas` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `pengguna_id` INTEGER, `aksi` TEXT NOT NULL, `subjek_jenis` TEXT, `subjek_id` INTEGER, `keterangan` TEXT, `dibuat_pada` TEXT NOT NULL, FOREIGN KEY(`pengguna_id`) REFERENCES `pengguna`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL );
CREATE INDEX IF NOT EXISTS `index_log_aktivitas_pengguna_id` ON `log_aktivitas` (`pengguna_id`);

-- Views for DB Browser: the same rows with unscaled, readable values.
-- The app does not use them; HPP is always computed in Kotlin, never stored.

CREATE VIEW v_pengguna AS
SELECT id, nama, username, peran, aktif FROM pengguna;

CREATE VIEW v_produk AS
SELECT id, nama, satuan,
       markup_default / 100.0 AS markup_default_persen,
       kelipatan_pembulatan / 100.0 AS kelipatan_pembulatan_rp,
       aktif
FROM produk;

CREATE VIEW v_bahan_baku AS
SELECT id, nama, satuan,
       harga_satuan / 100.0 AS harga_satuan_rp,
       stok / 1000.0 AS stok,
       stok_minimum / 1000.0 AS stok_minimum,
       CASE WHEN aktif = 1 AND stok <= stok_minimum THEN 'menipis' ELSE '' END AS keterangan_stok,
       aktif
FROM bahan_baku;

CREATE VIEW v_resep AS
SELECT r.id, r.nama, p.nama AS produk, r.hasil_standar, r.mode_bop,
       r.bop_persentase / 100.0 AS bop_persen
FROM resep r JOIN produk p ON p.id = r.produk_id;

CREATE VIEW v_resep_bahan AS
SELECT rb.id, rb.resep_id, r.nama AS resep, b.nama AS bahan,
       rb.qty / 1000.0 AS qty, b.satuan
FROM resep_bahan rb
JOIN resep r ON r.id = rb.resep_id
JOIN bahan_baku b ON b.id = rb.bahan_baku_id;

CREATE VIEW v_resep_tenaga_kerja AS
SELECT id, resep_id, keterangan, jam / 100.0 AS jam,
       tarif_per_jam / 100.0 AS tarif_per_jam_rp
FROM resep_tenaga_kerja;

CREATE VIEW v_resep_bop_item AS
SELECT id, resep_id, keterangan, nominal / 100.0 AS nominal_rp
FROM resep_bop_item;

CREATE VIEW v_batch_produksi AS
SELECT bp.id, bp.tanggal, p.nama AS produk, bp.status,
       bp.jumlah_diproduksi, bp.jumlah_reject, bp.mode_bop,
       bp.bop_persentase / 100.0 AS bop_persen,
       bp.markup_persen / 100.0 AS markup_persen,
       bp.resep_id,
       d.nama AS dibuat_oleh, bp.dibuat_pada,
       u.nama AS diubah_oleh, bp.diubah_pada
FROM batch_produksi bp
JOIN produk p ON p.id = bp.produk_id
JOIN pengguna d ON d.id = bp.dibuat_oleh
LEFT JOIN pengguna u ON u.id = bp.diubah_oleh;

CREATE VIEW v_pemakaian_bahan AS
SELECT pb.id, pb.batch_produksi_id, b.nama AS bahan,
       pb.qty / 1000.0 AS qty, b.satuan,
       pb.harga_satuan / 100.0 AS harga_satuan_rp,
       pb.qty * pb.harga_satuan / 100000.0 AS subtotal_rp
FROM pemakaian_bahan pb JOIN bahan_baku b ON b.id = pb.bahan_baku_id;

CREATE VIEW v_baris_tenaga_kerja AS
SELECT id, batch_produksi_id, keterangan, jam / 100.0 AS jam,
       tarif_per_jam / 100.0 AS tarif_per_jam_rp,
       jam * tarif_per_jam / 10000.0 AS subtotal_rp
FROM baris_tenaga_kerja;

CREATE VIEW v_bop_item AS
SELECT id, batch_produksi_id, keterangan, nominal / 100.0 AS nominal_rp
FROM bop_item;

CREATE VIEW v_log_aktivitas AS
SELECT l.id, l.dibuat_pada, p.nama AS pengguna, l.aksi, l.subjek_jenis, l.subjek_id, l.keterangan
FROM log_aktivitas l LEFT JOIN pengguna p ON p.id = l.pengguna_id;
