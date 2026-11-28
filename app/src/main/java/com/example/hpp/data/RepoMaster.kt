package com.example.hpp.data

import androidx.room.withTransaction
import com.example.hpp.domain.Aksi
import com.example.hpp.domain.Angka
import com.example.hpp.domain.AturanDilanggar
import com.example.hpp.domain.Izin
import com.example.hpp.domain.Pelaku
import com.example.hpp.domain.Stok
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/** Produk and Bahan baku. */
class RepoMaster(private val db: BasisData, private val sesi: Sesi) {
    fun produk(): Flow<List<Produk>> = bacaData { db.produk().semua() }

    fun bahan(): Flow<List<BahanBaku>> = bacaData { db.bahan().semua() }

    private fun <T> bacaData(sumber: () -> Flow<T>): Flow<T> = flow {
        Izin.wajib(sesi.pelaku(), Aksi.BACA_DATA)
        emitAll(sumber())
    }

    private suspend fun <T> sebagai(aksi: Aksi, kerja: suspend (Pelaku) -> T): T = db.withTransaction {
        val pelaku = sesi.pelaku()
        Izin.wajib(pelaku, aksi)
        kerja(pelaku)
    }

    private fun wajibNama(nama: String, satuan: String) {
        if (nama.isBlank()) throw AturanDilanggar("nama", "Isi nama.")
        if (satuan.isBlank()) throw AturanDilanggar("satuan", "Isi satuan.")
    }

    /** A new Produk starts with markup 30% and kelipatan Rp100; the Manajer changes them. */
    suspend fun simpanProduk(id: Long?, nama: String, satuan: String, aktif: Boolean): Long =
        sebagai(Aksi.KELOLA_PRODUK_BAHAN) { pelaku ->
            wajibNama(nama, satuan)
            val lama = id?.let { wajibProduk(it) }
            val baru = lama?.copy(nama = nama.trim(), satuan = satuan.trim(), aktif = aktif)
                ?: Produk(
                    nama = nama.trim(),
                    satuan = satuan.trim(),
                    markupDefault = MARKUP_AWAL,
                    kelipatanPembulatan = KELIPATAN_AWAL,
                    aktif = aktif,
                )
            val idBaru = if (lama == null) db.produk().tambah(baru) else lama.id.also { db.produk().ubah(baru) }
            db.catat(pelaku.id, if (lama == null) "buat_produk" else "ubah_produk", "produk", idBaru, baru.nama)
            idBaru
        }

    suspend fun aturMarkupProduk(id: Long, markupPersen: BigDecimal, kelipatan: BigDecimal) =
        sebagai(Aksi.ATUR_MARKUP) { pelaku ->
            Angka.PERSEN.periksa(markupPersen, "markup_persen")
            Angka.UANG.periksa(kelipatan, "kelipatan_pembulatan")
            if (kelipatan < BigDecimal.ONE || kelipatan.remainder(BigDecimal.ONE).signum() != 0) {
                throw AturanDilanggar("kelipatan_pembulatan", "Isi rupiah bulat, paling sedikit 1.")
            }
            val produk = wajibProduk(id)
            db.produk().ubah(
                produk.copy(markupDefault = markupPersen.kePersen(), kelipatanPembulatan = kelipatan.keUang()),
            )
            val bulat = kelipatan.setScale(0, RoundingMode.UNNECESSARY).toPlainString()
            db.catat(
                pelaku.id, "ubah_markup_produk", "produk", id,
                "${produk.nama}: markup ${markupPersen.setScale(2).toPlainString()}%, kelipatan $bulat",
            )
        }

    suspend fun hapusProduk(id: Long) = sebagai(Aksi.KELOLA_PRODUK_BAHAN) { pelaku ->
        val produk = wajibProduk(id)
        if (db.produk().pernahDipakai(id)) {
            throw AturanDilanggar("hapus", "Produk sudah dipakai. Jadikan Nonaktif saja.")
        }
        db.produk().hapus(id)
        db.catat(pelaku.id, "hapus_produk", "produk", id, produk.nama)
    }

    /**
     * [hargaSatuan] is kept as it is (0 for a new bahan) unless the Pengguna may change
     * prices. Stok starts at 0 and moves only through Tambah stok and batches.
     */
    suspend fun simpanBahan(
        id: Long?,
        nama: String,
        satuan: String,
        stokMinimum: BigDecimal,
        aktif: Boolean,
        hargaSatuan: BigDecimal?,
    ): Long = sebagai(Aksi.KELOLA_PRODUK_BAHAN) { pelaku ->
        wajibNama(nama, satuan)
        Angka.QTY.periksa(stokMinimum, "stok_minimum")
        val lama = id?.let { wajibBahan(it) }
        val harga = hargaSatuan?.takeIf { Izin.boleh(pelaku.peran, Aksi.UBAH_HARGA_BAHAN) }
            ?.also { Angka.UANG.periksa(it, "harga_satuan") }
            ?.keUang()
            ?: lama?.hargaSatuan
            ?: 0
        val baru = BahanBaku(
            id = lama?.id ?: 0,
            nama = nama.trim(),
            satuan = satuan.trim(),
            hargaSatuan = harga,
            stok = lama?.stok ?: 0,
            stokMinimum = stokMinimum.keQty(),
            aktif = aktif,
        )
        val idBaru = if (lama == null) db.bahan().tambah(baru) else lama.id.also { db.bahan().ubah(baru) }
        db.catat(pelaku.id, if (lama == null) "buat_bahan" else "ubah_bahan", "bahan_baku", idBaru, baru.nama)
        if (lama != null && lama.hargaSatuan != harga) {
            db.catat(
                pelaku.id, "ubah_harga_bahan", "bahan_baku", idBaru,
                "Harga ${baru.nama}: ${lama.hargaSatuan.uang().toPlainString()} → ${harga.uang().toPlainString()}",
            )
        }
        idBaru
    }

    suspend fun tambahStok(id: Long, jumlah: BigDecimal) = db.withTransaction {
        val pelaku = sesi.pelaku()
        val bahan = wajibBahan(id)
        val stok = Stok.tambah(pelaku, bahan.stok.qty(), jumlah)
        db.bahan().ubah(bahan.copy(stok = stok.keQty()))
        db.catat(
            pelaku.id, "tambah_stok", "bahan_baku", id,
            "${bahan.nama}: +${jumlah.stripTrailingZeros().toPlainString()} ${bahan.satuan}",
        )
    }

    suspend fun hapusBahan(id: Long) = sebagai(Aksi.KELOLA_PRODUK_BAHAN) { pelaku ->
        val bahan = wajibBahan(id)
        if (db.bahan().pernahDipakai(id)) {
            throw AturanDilanggar("hapus", "Bahan sudah dipakai. Jadikan Nonaktif saja.")
        }
        db.bahan().hapus(id)
        db.catat(pelaku.id, "hapus_bahan", "bahan_baku", id, bahan.nama)
    }

    private suspend fun wajibProduk(id: Long) =
        db.produk().ambil(id) ?: throw AturanDilanggar("produk", "Produk tidak ditemukan.")

    private suspend fun wajibBahan(id: Long) =
        db.bahan().ambil(id) ?: throw AturanDilanggar("bahan", "Bahan tidak ditemukan.")

    private companion object {
        const val MARKUP_AWAL = 3000L // 30%
        const val KELIPATAN_AWAL = 10000L // Rp100
    }
}
