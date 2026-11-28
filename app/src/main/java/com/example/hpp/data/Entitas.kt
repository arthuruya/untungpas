package com.example.hpp.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.ForeignKey.Companion.CASCADE
import androidx.room.ForeignKey.Companion.RESTRICT
import androidx.room.ForeignKey.Companion.SET_NULL
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.hpp.domain.ModeBop
import com.example.hpp.domain.Peran
import com.example.hpp.domain.StatusBatch

/*
 * Numbers are scaled integers (docs/adr/0001):
 * money in sen (x100), bahan quantities x1000, persen and jam x100.
 * Dates are ISO text: "yyyy-MM-dd" and "yyyy-MM-dd HH:mm:ss".
 *
 * db/schema.sql mirrors these tables; change both together.
 */

@Entity(tableName = "pengguna", indices = [Index("username", unique = true)])
data class Pengguna(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nama: String,
    val username: String,
    @ColumnInfo(name = "password_hash") val passwordHash: String,
    val peran: Peran,
    val aktif: Boolean = true,
    @ColumnInfo(name = "kode_pemulihan_hash") val kodePemulihanHash: String? = null,
)

@Entity(tableName = "produk")
data class Produk(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nama: String,
    val satuan: String,
    @ColumnInfo(name = "markup_default") val markupDefault: Long,
    @ColumnInfo(name = "kelipatan_pembulatan") val kelipatanPembulatan: Long,
    val aktif: Boolean = true,
)

@Entity(tableName = "bahan_baku")
data class BahanBaku(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nama: String,
    val satuan: String,
    @ColumnInfo(name = "harga_satuan") val hargaSatuan: Long,
    val stok: Long,
    @ColumnInfo(name = "stok_minimum") val stokMinimum: Long,
    val aktif: Boolean = true,
)

@Entity(
    tableName = "resep",
    foreignKeys = [ForeignKey(Produk::class, ["id"], ["produk_id"], onDelete = RESTRICT)],
    indices = [Index("produk_id")],
)
data class Resep(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "produk_id") val produkId: Long,
    val nama: String,
    @ColumnInfo(name = "hasil_standar") val hasilStandar: Long,
    @ColumnInfo(name = "mode_bop") val modeBop: ModeBop? = null,
    @ColumnInfo(name = "bop_persentase") val bopPersentase: Long? = null,
)

@Entity(
    tableName = "resep_bahan",
    foreignKeys = [
        ForeignKey(Resep::class, ["id"], ["resep_id"], onDelete = CASCADE),
        ForeignKey(BahanBaku::class, ["id"], ["bahan_baku_id"], onDelete = RESTRICT),
    ],
    indices = [Index("resep_id"), Index("bahan_baku_id")],
)
data class ResepBahan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "resep_id") val resepId: Long,
    @ColumnInfo(name = "bahan_baku_id") val bahanBakuId: Long,
    val qty: Long,
)

@Entity(
    tableName = "resep_tenaga_kerja",
    foreignKeys = [ForeignKey(Resep::class, ["id"], ["resep_id"], onDelete = CASCADE)],
    indices = [Index("resep_id")],
)
data class ResepTenagaKerja(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "resep_id") val resepId: Long,
    val keterangan: String,
    val jam: Long,
    @ColumnInfo(name = "tarif_per_jam") val tarifPerJam: Long,
)

@Entity(
    tableName = "resep_bop_item",
    foreignKeys = [ForeignKey(Resep::class, ["id"], ["resep_id"], onDelete = CASCADE)],
    indices = [Index("resep_id")],
)
data class ResepBopItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "resep_id") val resepId: Long,
    val keterangan: String,
    val nominal: Long,
)

@Entity(
    tableName = "batch_produksi",
    foreignKeys = [
        ForeignKey(Produk::class, ["id"], ["produk_id"], onDelete = RESTRICT),
        ForeignKey(Resep::class, ["id"], ["resep_id"], onDelete = SET_NULL),
        ForeignKey(Pengguna::class, ["id"], ["dibuat_oleh"], onDelete = RESTRICT),
        ForeignKey(Pengguna::class, ["id"], ["diubah_oleh"], onDelete = RESTRICT),
    ],
    indices = [
        Index("tanggal", "produk_id"),
        Index("produk_id"),
        Index("resep_id"),
        Index("dibuat_oleh"),
        Index("diubah_oleh"),
    ],
)
data class BatchProduksi(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "produk_id") val produkId: Long,
    @ColumnInfo(name = "resep_id") val resepId: Long? = null,
    val tanggal: String,
    @ColumnInfo(name = "jumlah_diproduksi") val jumlahDiproduksi: Long,
    @ColumnInfo(name = "jumlah_reject") val jumlahReject: Long = 0,
    val status: StatusBatch = StatusBatch.DRAFT,
    @ColumnInfo(name = "mode_bop") val modeBop: ModeBop? = null,
    @ColumnInfo(name = "bop_persentase") val bopPersentase: Long? = null,
    @ColumnInfo(name = "markup_persen") val markupPersen: Long? = null,
    @ColumnInfo(name = "dibuat_oleh") val dibuatOleh: Long,
    @ColumnInfo(name = "dibuat_pada") val dibuatPada: String,
    @ColumnInfo(name = "diubah_oleh") val diubahOleh: Long? = null,
    @ColumnInfo(name = "diubah_pada") val diubahPada: String? = null,
)

@Entity(
    tableName = "pemakaian_bahan",
    foreignKeys = [
        ForeignKey(BatchProduksi::class, ["id"], ["batch_produksi_id"], onDelete = CASCADE),
        ForeignKey(BahanBaku::class, ["id"], ["bahan_baku_id"], onDelete = RESTRICT),
    ],
    indices = [Index("batch_produksi_id"), Index("bahan_baku_id")],
)
data class PemakaianBahan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "batch_produksi_id") val batchProduksiId: Long,
    @ColumnInfo(name = "bahan_baku_id") val bahanBakuId: Long,
    val qty: Long,
    /** Snapshot of the master price when the row was written. */
    @ColumnInfo(name = "harga_satuan") val hargaSatuan: Long,
)

@Entity(
    tableName = "baris_tenaga_kerja",
    foreignKeys = [ForeignKey(BatchProduksi::class, ["id"], ["batch_produksi_id"], onDelete = CASCADE)],
    indices = [Index("batch_produksi_id")],
)
data class BarisTenagaKerja(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "batch_produksi_id") val batchProduksiId: Long,
    val keterangan: String,
    val jam: Long,
    @ColumnInfo(name = "tarif_per_jam") val tarifPerJam: Long,
)

@Entity(
    tableName = "bop_item",
    foreignKeys = [ForeignKey(BatchProduksi::class, ["id"], ["batch_produksi_id"], onDelete = CASCADE)],
    indices = [Index("batch_produksi_id")],
)
data class BopItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "batch_produksi_id") val batchProduksiId: Long,
    val keterangan: String,
    val nominal: Long,
)

@Entity(
    tableName = "log_aktivitas",
    foreignKeys = [ForeignKey(Pengguna::class, ["id"], ["pengguna_id"], onDelete = SET_NULL)],
    indices = [Index("pengguna_id")],
)
data class LogAktivitas(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "pengguna_id") val penggunaId: Long?,
    val aksi: String,
    @ColumnInfo(name = "subjek_jenis") val subjekJenis: String? = null,
    @ColumnInfo(name = "subjek_id") val subjekId: Long? = null,
    val keterangan: String? = null,
    @ColumnInfo(name = "dibuat_pada") val dibuatPada: String,
)
