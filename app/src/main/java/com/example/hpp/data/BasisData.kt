package com.example.hpp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.hpp.domain.ModeBop
import com.example.hpp.domain.Peran
import com.example.hpp.domain.StatusBatch

/** Stores enums as their [kode], so the database reads well in DB Browser. */
class Konverter {
    @TypeConverter
    fun dariPeran(nilai: Peran): String = nilai.kode

    @TypeConverter
    fun kePeran(kode: String): Peran = Peran.entries.first { it.kode == kode }

    @TypeConverter
    fun dariStatus(nilai: StatusBatch): String = nilai.kode

    @TypeConverter
    fun keStatus(kode: String): StatusBatch = StatusBatch.entries.first { it.kode == kode }

    @TypeConverter
    fun dariModeBop(nilai: ModeBop?): String? = nilai?.kode

    @TypeConverter
    fun keModeBop(kode: String?): ModeBop? = kode?.let { dicari -> ModeBop.entries.first { it.kode == dicari } }
}

@Database(
    entities = [
        Pengguna::class,
        Produk::class,
        BahanBaku::class,
        Resep::class,
        ResepBahan::class,
        ResepTenagaKerja::class,
        ResepBopItem::class,
        BatchProduksi::class,
        PemakaianBahan::class,
        BarisTenagaKerja::class,
        BopItem::class,
        LogAktivitas::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Konverter::class)
abstract class BasisData : RoomDatabase() {
    abstract fun pengguna(): PenggunaDao

    abstract fun produk(): ProdukDao

    abstract fun bahan(): BahanDao

    abstract fun batch(): BatchDao

    abstract fun resep(): ResepDao

    abstract fun log(): LogDao

    companion object {
        const val NAMA_BERKAS = "hpp.db"

        /** First run copies assets/hpp.db (built by db/build.sh, with the Data contoh). */
        fun buka(context: Context, nama: String = NAMA_BERKAS): BasisData =
            Room.databaseBuilder(context.applicationContext, BasisData::class.java, nama)
                .createFromAsset(NAMA_BERKAS)
                .build()
    }
}
