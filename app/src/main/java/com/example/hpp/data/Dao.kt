package com.example.hpp.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** A batch with all its rows. */
data class BatchDenganBaris(
    @Embedded val batch: BatchProduksi,
    @Relation(parentColumn = "id", entityColumn = "batch_produksi_id") val bahan: List<PemakaianBahan>,
    @Relation(parentColumn = "id", entityColumn = "batch_produksi_id") val tenagaKerja: List<BarisTenagaKerja>,
    @Relation(parentColumn = "id", entityColumn = "batch_produksi_id") val bopItem: List<BopItem>,
)

data class ResepDenganBaris(
    @Embedded val resep: Resep,
    @Relation(parentColumn = "id", entityColumn = "resep_id") val bahan: List<ResepBahan>,
    @Relation(parentColumn = "id", entityColumn = "resep_id") val tenagaKerja: List<ResepTenagaKerja>,
    @Relation(parentColumn = "id", entityColumn = "resep_id") val bopItem: List<ResepBopItem>,
)

data class LogDenganNama(
    @Embedded val log: LogAktivitas,
    @ColumnInfo(name = "nama_pengguna") val namaPengguna: String?,
)

@Dao
interface PenggunaDao {
    @Query("SELECT * FROM pengguna WHERE id = :id")
    suspend fun ambil(id: Long): Pengguna?

    @Query("SELECT * FROM pengguna WHERE id = :id")
    fun pantau(id: Long): Flow<Pengguna?>

    @Query("SELECT * FROM pengguna ORDER BY nama")
    fun semua(): Flow<List<Pengguna>>

    @Query("SELECT * FROM pengguna WHERE username = :username")
    suspend fun denganUsername(username: String): Pengguna?

    @Insert
    suspend fun tambah(pengguna: Pengguna): Long

    @Update
    suspend fun ubah(pengguna: Pengguna)

    @Query(
        "SELECT EXISTS(SELECT 1 FROM batch_produksi WHERE dibuat_oleh = :id OR diubah_oleh = :id) " +
            "OR EXISTS(SELECT 1 FROM log_aktivitas WHERE pengguna_id = :id)",
    )
    suspend fun pernahDipakai(id: Long): Boolean

    @Query("DELETE FROM pengguna WHERE id = :id")
    suspend fun hapus(id: Long)
}

@Dao
interface ProdukDao {
    @Query("SELECT * FROM produk ORDER BY aktif DESC, nama")
    fun semua(): Flow<List<Produk>>

    @Query("SELECT * FROM produk WHERE id = :id")
    suspend fun ambil(id: Long): Produk?

    @Query(
        "SELECT EXISTS(SELECT 1 FROM batch_produksi WHERE produk_id = :id) " +
            "OR EXISTS(SELECT 1 FROM resep WHERE produk_id = :id)",
    )
    suspend fun pernahDipakai(id: Long): Boolean

    @Insert
    suspend fun tambah(produk: Produk): Long

    @Update
    suspend fun ubah(produk: Produk)

    @Query("DELETE FROM produk WHERE id = :id")
    suspend fun hapus(id: Long)
}

@Dao
interface BahanDao {
    @Query("SELECT * FROM bahan_baku ORDER BY aktif DESC, nama")
    fun semua(): Flow<List<BahanBaku>>

    @Query("SELECT * FROM bahan_baku WHERE id = :id")
    suspend fun ambil(id: Long): BahanBaku?

    @Query(
        "SELECT EXISTS(SELECT 1 FROM pemakaian_bahan WHERE bahan_baku_id = :id) " +
            "OR EXISTS(SELECT 1 FROM resep_bahan WHERE bahan_baku_id = :id)",
    )
    suspend fun pernahDipakai(id: Long): Boolean

    @Insert
    suspend fun tambah(bahan: BahanBaku): Long

    @Update
    suspend fun ubah(bahan: BahanBaku)

    @Query("DELETE FROM bahan_baku WHERE id = :id")
    suspend fun hapus(id: Long)
}

@Dao
interface BatchDao {
    @Transaction
    @Query("SELECT * FROM batch_produksi ORDER BY tanggal DESC, id DESC")
    fun semua(): Flow<List<BatchDenganBaris>>

    @Transaction
    @Query("SELECT * FROM batch_produksi WHERE id = :id")
    suspend fun ambil(id: Long): BatchDenganBaris?

    @Transaction
    @Query("SELECT * FROM batch_produksi WHERE id = :id")
    fun pantau(id: Long): Flow<BatchDenganBaris?>

    @Insert
    suspend fun tambah(batch: BatchProduksi): Long

    @Update
    suspend fun ubah(batch: BatchProduksi)

    @Query("DELETE FROM batch_produksi WHERE id = :id")
    suspend fun hapus(id: Long)

    @Query("DELETE FROM pemakaian_bahan WHERE batch_produksi_id = :batchId")
    suspend fun hapusBahan(batchId: Long)

    @Query("DELETE FROM baris_tenaga_kerja WHERE batch_produksi_id = :batchId")
    suspend fun hapusTenagaKerja(batchId: Long)

    @Query("DELETE FROM bop_item WHERE batch_produksi_id = :batchId")
    suspend fun hapusBopItem(batchId: Long)

    @Insert
    suspend fun tambahBahan(baris: List<PemakaianBahan>)

    @Insert
    suspend fun tambahTenagaKerja(baris: List<BarisTenagaKerja>)

    @Insert
    suspend fun tambahBopItem(baris: List<BopItem>)
}

@Dao
interface ResepDao {
    @Transaction
    @Query("SELECT * FROM resep ORDER BY nama")
    fun semua(): Flow<List<ResepDenganBaris>>

    @Transaction
    @Query("SELECT * FROM resep WHERE id = :id")
    suspend fun ambil(id: Long): ResepDenganBaris?

    @Insert
    suspend fun tambah(resep: Resep): Long

    @Update
    suspend fun ubah(resep: Resep)

    @Query("DELETE FROM resep WHERE id = :id")
    suspend fun hapus(id: Long)

    @Insert
    suspend fun tambahBahan(baris: List<ResepBahan>)

    @Insert
    suspend fun tambahTenagaKerja(baris: List<ResepTenagaKerja>)

    @Insert
    suspend fun tambahBopItem(baris: List<ResepBopItem>)
}

@Dao
interface LogDao {
    @Insert
    suspend fun tambah(log: LogAktivitas)

    @Query("SELECT * FROM log_aktivitas ORDER BY id DESC")
    suspend fun semua(): List<LogAktivitas>

    @Query(
        "SELECT l.*, p.nama AS nama_pengguna FROM log_aktivitas l " +
            "LEFT JOIN pengguna p ON p.id = l.pengguna_id ORDER BY l.id DESC LIMIT :batas",
    )
    fun terbaru(batas: Int): Flow<List<LogDenganNama>>
}
