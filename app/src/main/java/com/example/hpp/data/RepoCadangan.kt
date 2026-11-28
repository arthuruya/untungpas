package com.example.hpp.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.example.hpp.domain.Aksi
import com.example.hpp.domain.AturanDilanggar
import com.example.hpp.domain.Izin
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Backup and restore of the database file, Pemilik only. */
class RepoCadangan(
    context: Context,
    private val db: BasisData,
    private val sesi: Sesi,
) {
    private val context = context.applicationContext
    private val berkas get() = File(db.openHelper.readableDatabase.path!!)
    private val calon get() = File(context.cacheDir, "pulihkan.db")

    suspend fun cadangkan(tujuan: Uri) = withContext(Dispatchers.IO) {
        Izin.wajib(sesi.pelaku(), Aksi.BACKUP_PULIHKAN)
        // Move everything from the write-ahead log into the one file that is copied.
        db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use {
            if (!it.moveToFirst() || it.getInt(0) != 0) gagal("Database sedang sibuk. Coba lagi.")
        }
        val keluar = context.contentResolver.openOutputStream(tujuan, "wt") ?: gagal("Berkas tidak bisa ditulis.")
        keluar.use { hasil -> berkas.inputStream().use { it.copyTo(hasil) } }
        Unit
    }

    /** Copies [sumber] aside and checks it. Nothing is overwritten yet. */
    suspend fun periksa(sumber: Uri) = withContext(Dispatchers.IO) {
        Izin.wajib(sesi.pelaku(), Aksi.BACKUP_PULIHKAN)
        val masuk = context.contentResolver.openInputStream(sumber) ?: gagal("Berkas tidak bisa dibaca.")
        masuk.use { asal -> calon.outputStream().use { asal.copyTo(it) } }
        if (!sah(calon)) {
            calon.delete()
            gagal("Ini bukan berkas backup UntungPas yang utuh. Data Anda tidak diubah.")
        }
    }

    /**
     * Replaces the database with the file accepted by [periksa]. The database is
     * closed afterwards, so the app must be restarted.
     */
    suspend fun pulihkan() = withContext(Dispatchers.IO) {
        Izin.wajib(sesi.pelaku(), Aksi.BACKUP_PULIHKAN)
        if (!calon.exists() || !sah(calon)) gagal("Pilih berkas backup lagi.")
        val tujuan = berkas
        val baru = File(tujuan.path + ".baru")
        calon.copyTo(baru, overwrite = true)
        db.close()
        File(tujuan.path + "-wal").delete()
        File(tujuan.path + "-shm").delete()
        if (!baru.renameTo(tujuan)) gagal("Pemulihan gagal. Data lama tidak diganti. Tutup lalu buka lagi aplikasi.")
        calon.delete()
        sesi.setelahPulihkan()
    }

    /** Same schema as this app, undamaged, readable values and an active Pemilik. */
    private fun sah(file: File): Boolean = runCatching {
        // A handler that does nothing: the default one deletes a damaged file.
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY) {}.use { lain ->
            fun SQLiteDatabase.baris(sql: String) = rawQuery(sql, null).use { kursor ->
                buildList {
                    while (kursor.moveToNext()) add((0 until kursor.columnCount).map { kursor.getString(it) })
                }
            }
            val sekarang = db.openHelper.readableDatabase
            fun milikSendiri(sql: String) = sekarang.query(sql).use { kursor ->
                buildList {
                    while (kursor.moveToNext()) add((0 until kursor.columnCount).map { kursor.getString(it) })
                }
            }

            lain.version == sekarang.version &&
                lain.baris("PRAGMA integrity_check") == listOf(listOf("ok")) &&
                lain.baris("PRAGMA foreign_key_check").isEmpty() &&
                // Tables, indexes, views and triggers: nothing missing and nothing extra.
                lain.baris(SKEMA) == milikSendiri(SKEMA) &&
                lain.baris(IDENTITAS) == milikSendiri(IDENTITAS) &&
                lain.baris(NILAI_ASING).single().single() == "0" &&
                lain.baris("SELECT COUNT(*) FROM pengguna WHERE peran = 'pemilik' AND aktif = 1")
                    .single().single() != "0"
        }
    }.getOrDefault(false)

    private fun gagal(pesan: String): Nothing = throw AturanDilanggar("cadangan", pesan)

    private companion object {
        const val SKEMA = "SELECT type, name, sql FROM sqlite_master " +
            "WHERE name NOT IN ('android_metadata', 'room_master_table', 'sqlite_sequence') " +
            "AND sql IS NOT NULL ORDER BY type, name"
        const val IDENTITAS = "SELECT identity_hash FROM room_master_table"
        const val NILAI_ASING = "SELECT " +
            "(SELECT COUNT(*) FROM pengguna WHERE peran NOT IN ('pemilik','operator','keuangan','manajer')) + " +
            "(SELECT COUNT(*) FROM batch_produksi WHERE status NOT IN ('draft','lengkap') " +
            "OR mode_bop NOT IN ('langsung','persentase_btkl')) + " +
            "(SELECT COUNT(*) FROM resep WHERE mode_bop NOT IN ('langsung','persentase_btkl'))"
    }
}
