package com.example.hpp.data

import androidx.room.withTransaction
import com.example.hpp.domain.AksesDitolak
import com.example.hpp.domain.Aksi
import com.example.hpp.domain.AturanBatch
import com.example.hpp.domain.AturanDilanggar
import com.example.hpp.domain.BarisRekap
import com.example.hpp.domain.FilterRekap
import com.example.hpp.domain.IsianBatch
import com.example.hpp.domain.Izin
import com.example.hpp.domain.Peran
import com.example.hpp.domain.Rencana
import java.math.BigDecimal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/** Batch produksi and Resep. Every write is one transaction. */
class RepoBatch(private val db: BasisData, private val sesi: Sesi) {
    /** The batches this Pengguna may see; an Operator sees only their own. */
    fun daftar(): Flow<List<BatchDenganBaris>> = flow {
        val pelaku = sesi.pelaku()
        Izin.wajib(pelaku, Aksi.BACA_DATA)
        emitAll(
            db.batch().semua().map { semua ->
                semua.filter { Izin.bolehLihatBatch(pelaku, it.batch.dibuatOleh) }
            },
        )
    }

    fun pantau(id: Long): Flow<BatchDenganBaris?> = flow {
        val pelaku = sesi.pelaku()
        emitAll(
            db.batch().pantau(id).map { satu ->
                satu?.takeIf { Izin.bolehLihatBatch(pelaku, it.batch.dibuatOleh) }
            },
        )
    }

    suspend fun ambil(id: Long): BatchDenganBaris {
        val satu = wajibBatch(id)
        if (!Izin.bolehLihatBatch(sesi.pelaku(), satu.batch.dibuatOleh)) throw AksesDitolak()
        return satu
    }

    /** Create ([id] null) or edit a batch, moving stok and master prices with it. */
    suspend fun simpan(id: Long?, isian: IsianBatch): Long = db.withTransaction {
        val pelaku = sesi.pelaku()
        val tersimpan = id?.let { wajibBatch(it) }
        val produk = db.produk().ambil(isian.produkId) ?: throw AturanDilanggar("produk", "Pilih produk.")
        val master = isian.bahan.map { it.bahanBakuId }.distinct()
            .mapNotNull { db.bahan().ambil(it) }
            .associate { it.id to it.keMaster() }
        // A Resep deleted meanwhile, or one of another Produk, is not linked.
        val resepId = isian.resepId?.takeIf { db.resep().ambil(it)?.resep?.produkId == isian.produkId }

        val rencana = AturanBatch.susun(
            pelaku,
            tersimpan?.keDomain(),
            isian.copy(resepId = resepId),
            produk.keMaster(),
            master,
        )
        val batch = rencana.batch
        val waktu = sekarang()
        val baris = BatchProduksi(
            id = batch.id,
            produkId = batch.produkId,
            resepId = batch.resepId,
            tanggal = batch.tanggal,
            jumlahDiproduksi = batch.jumlahDiproduksi,
            jumlahReject = batch.jumlahReject,
            status = batch.status,
            modeBop = batch.modeBop,
            bopPersentase = batch.bopPersentase?.kePersen(),
            markupPersen = batch.markupPersen?.kePersen(),
            dibuatOleh = batch.dibuatOleh,
            dibuatPada = tersimpan?.batch?.dibuatPada ?: waktu,
            diubahOleh = batch.diubahOleh,
            diubahPada = tersimpan?.let { waktu },
        )
        val batchId = if (tersimpan == null) {
            db.batch().tambah(baris)
        } else {
            db.batch().ubah(baris)
            db.batch().hapusBahan(baris.id)
            db.batch().hapusTenagaKerja(baris.id)
            db.batch().hapusBopItem(baris.id)
            baris.id
        }
        db.batch().tambahBahan(
            batch.bahan.map {
                PemakaianBahan(
                    batchProduksiId = batchId,
                    bahanBakuId = it.bahanBakuId,
                    qty = it.qty.keQty(),
                    hargaSatuan = it.hargaSatuan.keUang(),
                )
            },
        )
        db.batch().tambahTenagaKerja(
            batch.tenagaKerja.map {
                BarisTenagaKerja(
                    batchProduksiId = batchId,
                    keterangan = it.keterangan.trim(),
                    jam = it.jam.keJam(),
                    tarifPerJam = it.tarifPerJam.keUang(),
                )
            },
        )
        db.batch().tambahBopItem(
            batch.bopItem.map {
                BopItem(batchProduksiId = batchId, keterangan = it.keterangan.trim(), nominal = it.nominal.keUang())
            },
        )
        terapkan(rencana, pelaku.id, batchId)
        batchId
    }

    suspend fun hapus(id: Long) = db.withTransaction {
        val pelaku = sesi.pelaku()
        val rencana = AturanBatch.hapus(pelaku, wajibBatch(id).keDomain())
        db.batch().hapus(id)
        terapkan(rencana, pelaku.id, id)
    }

    suspend fun aturMarkup(id: Long, markupPersen: BigDecimal) = db.withTransaction {
        val pelaku = sesi.pelaku()
        val lama = wajibBatch(id)
        val rencana = AturanBatch.aturMarkup(pelaku, lama.keDomain(), markupPersen)
        db.batch().ubah(
            lama.batch.copy(
                markupPersen = markupPersen.kePersen(),
                diubahOleh = pelaku.id,
                diubahPada = sekarang(),
            ),
        )
        terapkan(rencana, pelaku.id, id)
    }

    private suspend fun terapkan(rencana: Rencana, penggunaId: Long, batchId: Long) {
        rencana.perubahanStok.forEach { (bahanId, selisih) ->
            val bahan = db.bahan().ambil(bahanId) ?: return@forEach
            db.bahan().ubah(bahan.copy(stok = (bahan.stok.qty() + selisih).keQty()))
        }
        rencana.hargaMasterBaru.forEach { (bahanId, harga) ->
            val bahan = db.bahan().ambil(bahanId) ?: return@forEach
            db.bahan().ubah(bahan.copy(hargaSatuan = harga.keUang()))
        }
        rencana.log.forEach {
            val bahanId = it.bahanBakuId
            if (bahanId != null) {
                db.catat(penggunaId, it.aksi, "bahan_baku", bahanId, it.keterangan)
            } else {
                db.catat(penggunaId, it.aksi, "batch_produksi", batchId, it.keterangan)
            }
        }
    }

    private suspend fun wajibBatch(id: Long) =
        db.batch().ambil(id) ?: throw AturanDilanggar("batch", "Batch tidak ditemukan.")

    // --- Laporan ---

    /** Lengkap batches matching [filter], oldest first. */
    fun rekap(filter: FilterRekap): Flow<List<BarisRekap>> = flow {
        Izin.wajib(sesi.pelaku(), Aksi.BACA_LAPORAN)
        filter.periksa()
        emitAll(
            combine(db.batch().semua(), db.produk().semua()) { batch, produk ->
                val induk = produk.associateBy { it.id }
                batch.map { it.keDomain() }
                    .filter(filter::cocok)
                    .sortedWith(compareBy({ it.tanggal }, { it.id }))
                    .mapNotNull { satu ->
                        val p = induk[satu.produkId] ?: return@mapNotNull null
                        BarisRekap(satu, p.nama, satu.hitung(p.keMaster()))
                    }
            },
        )
    }

    fun log(batas: Int): Flow<List<LogDenganNama>> = flow {
        Izin.wajib(sesi.pelaku(), Aksi.BACA_LAPORAN)
        emitAll(db.log().terbaru(batas))
    }

    // --- Resep ---

    fun daftarResep(): Flow<List<ResepDenganBaris>> = flow {
        Izin.wajib(sesi.pelaku(), Aksi.BACA_DATA)
        emitAll(db.resep().semua())
    }

    suspend fun ambilResep(id: Long): ResepDenganBaris? = db.resep().ambil(id)

    /** Copies bahan (qty only), tenaga kerja, BOP setting and output of a batch. */
    suspend fun simpanResep(batchId: Long, nama: String): Long = db.withTransaction {
        val pelaku = sesi.pelaku()
        Izin.wajib(pelaku, Aksi.KELOLA_RESEP)
        val sumber = wajibBatch(batchId)
        if (pelaku.peran == Peran.OPERATOR && sumber.batch.dibuatOleh != pelaku.id) throw AksesDitolak()
        if (nama.isBlank()) throw AturanDilanggar("nama", "Isi nama resep.")

        val id = db.resep().tambah(
            Resep(
                produkId = sumber.batch.produkId,
                nama = nama.trim(),
                hasilStandar = sumber.batch.jumlahDiproduksi,
                modeBop = sumber.batch.modeBop,
                bopPersentase = sumber.batch.bopPersentase,
            ),
        )
        db.resep().tambahBahan(
            sumber.bahan.map { ResepBahan(resepId = id, bahanBakuId = it.bahanBakuId, qty = it.qty) },
        )
        db.resep().tambahTenagaKerja(
            sumber.tenagaKerja.map {
                ResepTenagaKerja(resepId = id, keterangan = it.keterangan, jam = it.jam, tarifPerJam = it.tarifPerJam)
            },
        )
        db.resep().tambahBopItem(
            sumber.bopItem.map { ResepBopItem(resepId = id, keterangan = it.keterangan, nominal = it.nominal) },
        )
        db.catat(pelaku.id, "buat_resep", "resep", id, "Dari batch #$batchId")
        id
    }

    suspend fun ubahResep(id: Long, nama: String, hasilStandar: Long) = db.withTransaction {
        val pelaku = sesi.pelaku()
        Izin.wajib(pelaku, Aksi.KELOLA_RESEP)
        if (nama.isBlank()) throw AturanDilanggar("nama", "Isi nama resep.")
        if (hasilStandar < 1) throw AturanDilanggar("hasil_standar", "Hasil standar paling sedikit 1.")
        val resep = db.resep().ambil(id)?.resep ?: throw AturanDilanggar("resep", "Resep tidak ditemukan.")
        db.resep().ubah(resep.copy(nama = nama.trim(), hasilStandar = hasilStandar))
        db.catat(pelaku.id, "ubah_resep", "resep", id, nama.trim())
    }

    suspend fun hapusResep(id: Long) = db.withTransaction {
        val pelaku = sesi.pelaku()
        Izin.wajib(pelaku, Aksi.KELOLA_RESEP)
        val resep = db.resep().ambil(id)?.resep ?: return@withTransaction
        db.resep().hapus(id)
        db.catat(pelaku.id, "hapus_resep", "resep", id, resep.nama)
    }
}
