package com.example.hpp.domain

/** The signed-in Pengguna, as far as permission rules care. */
data class Pelaku(val id: Long, val peran: Peran)

/** Rows of the permission matrix. [peran] lists who may, besides Pemilik. */
enum class Aksi(vararg val peran: Peran) {
    CATAT_BATCH(Peran.OPERATOR, Peran.KEUANGAN),
    ISI_BTKL_BOP(Peran.KEUANGAN),
    UBAH_HARGA_BAHAN(Peran.KEUANGAN),
    TAMBAH_STOK(Peran.OPERATOR, Peran.KEUANGAN),
    KELOLA_RESEP(Peran.OPERATOR, Peran.KEUANGAN),

    /** Produk, bahan, Resep and batch screens; Operator sees own batches only. */
    BACA_DATA(Peran.OPERATOR, Peran.KEUANGAN, Peran.MANAJER),

    /** Rekapitulasi and Log aktivitas. */
    BACA_LAPORAN(Peran.KEUANGAN, Peran.MANAJER),
    ATUR_MARKUP(Peran.MANAJER),
    KELOLA_PRODUK_BAHAN(Peran.OPERATOR, Peran.KEUANGAN),
    KELOLA_PENGGUNA,
    BACKUP_PULIHKAN,

    /** "Mulai usaha saya" from Pengaturan. */
    HAPUS_DATA_CONTOH,
}

/** docs/KEPUTUSAN.md "Hak akses". Checked by the data layer, not only by the UI. */
object Izin {
    fun boleh(peran: Peran, aksi: Aksi): Boolean = peran == Peran.PEMILIK || peran in aksi.peran

    fun wajib(pelaku: Pelaku, aksi: Aksi) {
        if (!boleh(pelaku.peran, aksi)) throw AksesDitolak()
    }

    fun bolehLihatBatch(pelaku: Pelaku, dibuatOleh: Long): Boolean =
        boleh(pelaku.peran, Aksi.BACA_DATA) && (pelaku.peran != Peran.OPERATOR || pelaku.id == dibuatOleh)

    fun bolehUbahBatch(pelaku: Pelaku, dibuatOleh: Long): Boolean =
        boleh(pelaku.peran, Aksi.CATAT_BATCH) && (pelaku.peran != Peran.OPERATOR || pelaku.id == dibuatOleh)

    /** Draft: its creator or Pemilik. Lengkap: Pemilik or Bagian keuangan. */
    fun bolehHapusBatch(pelaku: Pelaku, status: StatusBatch, dibuatOleh: Long): Boolean = when {
        pelaku.peran == Peran.PEMILIK -> true
        status == StatusBatch.LENGKAP -> pelaku.peran == Peran.KEUANGAN
        else -> pelaku.id == dibuatOleh && boleh(pelaku.peran, Aksi.CATAT_BATCH)
    }

    /** A markup is overridden only once there is a harga jual. */
    fun bolehAturMarkupBatch(pelaku: Pelaku, status: StatusBatch): Boolean =
        status == StatusBatch.LENGKAP && boleh(pelaku.peran, Aksi.ATUR_MARKUP)
}
