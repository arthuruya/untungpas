package com.example.hpp.domain

import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** [hargaSatuan] null keeps the row's snapshot, or copies the master price for a new row. */
data class IsianBahan(
    val bahanBakuId: Long,
    val qty: BigDecimal,
    val hargaSatuan: BigDecimal? = null,
    /** The "ada bahan berubah?" answer. */
    val perbaruiMaster: Boolean = false,
)

data class IsianBatch(
    val produkId: Long,
    val resepId: Long? = null,
    val tanggal: String,
    val jumlahDiproduksi: Long,
    val jumlahReject: Long = 0,
    val bahan: List<IsianBahan>,
    val tenagaKerja: List<BarisKerja> = emptyList(),
    val modeBop: ModeBop? = null,
    val bopPersentase: BigDecimal? = null,
    val bopItem: List<BarisBop> = emptyList(),
)

/** A Log aktivitas entry; it is about the batch unless [bahanBakuId] is set. */
data class CatatanLog(val aksi: String, val keterangan: String? = null, val bahanBakuId: Long? = null)

/** Everything one save or delete changes. The data layer applies it in one transaction. */
data class Rencana(
    val batch: Batch,
    /** To add to each bahan's stok. */
    val perubahanStok: Map<Long, BigDecimal> = emptyMap(),
    val hargaMasterBaru: Map<Long, BigDecimal> = emptyMap(),
    val log: List<CatatanLog>,
    /** Null for a Draft. */
    val hasil: HasilHpp? = null,
)

object AturanBatch {
    /**
     * Create ([lama] null) or edit a batch.
     *
     * - It becomes Lengkap once it has tenaga kerja rows and a BOP mode, and never goes back.
     * - On Lengkap an empty markup is copied from the Produk's markup default.
     * - Only those who may fill BTKL/BOP change them; for others they are kept as they are.
     * - Only those who may change prices set a row price or update the master price.
     *
     * [produk] is the Produk chosen in [isian]; [master] holds every bahan in its rows.
     */
    fun susun(
        pelaku: Pelaku,
        lama: Batch?,
        isian: IsianBatch,
        produk: MasterProduk,
        master: Map<Long, MasterBahan>,
    ): Rencana {
        if (lama == null) {
            Izin.wajib(pelaku, Aksi.CATAT_BATCH)
        } else if (!Izin.bolehUbahBatch(pelaku, lama.dibuatOleh)) {
            throw AksesDitolak()
        }
        val isiBiaya = Izin.boleh(pelaku.peran, Aksi.ISI_BTKL_BOP)
        val aturHarga = Izin.boleh(pelaku.peran, Aksi.UBAH_HARGA_BAHAN)

        periksaDasar(lama, isian, produk, master)

        val snapshot = lama?.bahan.orEmpty().groupBy { it.bahanBakuId }.mapValues { ArrayDeque(it.value) }
        val hargaMasterBaru = mutableMapOf<Long, BigDecimal>()
        val log = mutableListOf<CatatanLog>()
        val bahan = isian.bahan.map { baris ->
            val induk = master.getValue(baris.bahanBakuId)
            val hargaLama = snapshot[baris.bahanBakuId]?.removeFirstOrNull()?.hargaSatuan
            val diketik = baris.hargaSatuan.takeIf { aturHarga }
            if (diketik != null && baris.perbaruiMaster && diketik.compareTo(induk.hargaSatuan) != 0) {
                hargaMasterBaru[induk.id] = diketik
                log += CatatanLog(
                    "ubah_harga_bahan",
                    "Harga ${induk.nama}: ${induk.hargaSatuan.teks()} → ${diketik.teks()}",
                    induk.id,
                )
            }
            BarisBahan(baris.bahanBakuId, baris.qty, diketik ?: hargaLama ?: induk.hargaSatuan)
        }

        val sudahLengkap = lama?.status == StatusBatch.LENGKAP
        val tenagaKerja = if (isiBiaya) isian.tenagaKerja else lama?.tenagaKerja.orEmpty()
        val modeBop = if (isiBiaya) isian.modeBop else lama?.modeBop
        val persen = if (isiBiaya) isian.bopPersentase else lama?.bopPersentase
        val bopItem = if (isiBiaya) isian.bopItem else lama?.bopItem.orEmpty()

        if (isiBiaya) {
            periksaBiaya(tenagaKerja, modeBop, persen, bopItem)
            if (sudahLengkap && tenagaKerja.isEmpty()) {
                throw AturanDilanggar("tenaga_kerja", "Batch Lengkap harus tetap punya baris tenaga kerja.")
            }
            if (sudahLengkap && modeBop == null) {
                throw AturanDilanggar("mode_bop", "Batch Lengkap harus tetap punya mode BOP.")
            }
        }

        val lengkap = sudahLengkap || (isiBiaya && tenagaKerja.isNotEmpty() && modeBop != null)
        val batch = Batch(
            id = lama?.id ?: 0,
            produkId = isian.produkId,
            resepId = if (lama == null) isian.resepId else lama.resepId,
            tanggal = isian.tanggal,
            jumlahDiproduksi = isian.jumlahDiproduksi,
            jumlahReject = isian.jumlahReject,
            status = if (lengkap) StatusBatch.LENGKAP else StatusBatch.DRAFT,
            modeBop = modeBop,
            bopPersentase = persen.takeIf { modeBop == ModeBop.PERSENTASE_BTKL },
            markupPersen = lama?.markupPersen ?: produk.markupDefault.takeIf { lengkap },
            dibuatOleh = lama?.dibuatOleh ?: pelaku.id,
            diubahOleh = lama?.let { pelaku.id },
            bahan = bahan,
            tenagaKerja = tenagaKerja,
            bopItem = if (modeBop == ModeBop.LANGSUNG) bopItem else emptyList(),
        )

        val hasil = if (lengkap) batch.hitung(produk) else null
        val ringkasan = hasil?.let { "HPP/unit ${it.hppPerUnit.teks()}, harga jual ${it.hargaJual.teks()}" }
        log += CatatanLog(if (lama == null) "buat_batch" else "ubah_batch", ringkasan)
        if (lengkap && !sudahLengkap) log += CatatanLog("lengkapi_batch", ringkasan)

        return Rencana(
            batch = batch,
            perubahanStok = Stok.perubahan(lama?.bahan.orEmpty(), bahan),
            hargaMasterBaru = hargaMasterBaru,
            log = log,
            hasil = hasil,
        )
    }

    /** Deleting gives every bahan back to stok. */
    fun hapus(pelaku: Pelaku, batch: Batch): Rencana {
        if (!Izin.bolehHapusBatch(pelaku, batch.status, batch.dibuatOleh)) throw AksesDitolak()
        return Rencana(
            batch = batch,
            perubahanStok = Stok.perubahan(batch.bahan, emptyList()),
            log = listOf(CatatanLog("hapus_batch", "${batch.status.label}, tanggal ${batch.tanggal}")),
        )
    }

    /** The Manajer's override of one batch's markup. */
    fun aturMarkup(pelaku: Pelaku, batch: Batch, markupPersen: BigDecimal): Rencana {
        if (!Izin.bolehAturMarkupBatch(pelaku, batch.status)) throw AksesDitolak()
        Angka.PERSEN.periksa(markupPersen, "markup_persen")
        return Rencana(
            batch = batch.copy(markupPersen = markupPersen, diubahOleh = pelaku.id),
            log = listOf(
                CatatanLog("ubah_markup_batch", "Markup batch #${batch.id}: ${markupPersen.teks()}%"),
            ),
        )
    }

    /** Rules that hold for every batch, Draft included. */
    private fun periksaDasar(
        lama: Batch?,
        isian: IsianBatch,
        produk: MasterProduk,
        master: Map<Long, MasterBahan>,
    ) {
        // A Nonaktif master stays on the batches that already use it.
        if (!produk.aktif && lama?.produkId != isian.produkId) {
            throw AturanDilanggar("produk", "Produk ini sudah Nonaktif.")
        }
        try {
            LocalDate.parse(isian.tanggal)
        } catch (e: DateTimeParseException) {
            throw AturanDilanggar("tanggal", "Tanggal tidak valid.")
        }
        HitungHpp.periksaJumlah(isian.jumlahDiproduksi, isian.jumlahReject)

        if (isian.bahan.isEmpty()) throw AturanDilanggar("bahan", "Isi paling sedikit satu bahan baku.")
        val dipakaiSebelumnya = lama?.bahan.orEmpty().map { it.bahanBakuId }.toSet()
        isian.bahan.forEach { baris ->
            val induk = master[baris.bahanBakuId] ?: throw AturanDilanggar("bahan", "Pilih bahan baku.")
            if (!induk.aktif && induk.id !in dipakaiSebelumnya) {
                throw AturanDilanggar("bahan", "${induk.nama} sudah Nonaktif.")
            }
            Angka.QTY.periksa(baris.qty, "qty", harusLebihDariNol = true)
            baris.hargaSatuan?.let { Angka.UANG.periksa(it, "harga_satuan") }
        }
    }

    private fun periksaBiaya(
        tenagaKerja: List<BarisKerja>,
        modeBop: ModeBop?,
        persen: BigDecimal?,
        bopItem: List<BarisBop>,
    ) {
        tenagaKerja.forEach {
            wajibDiisi(it.keterangan)
            Angka.JAM.periksa(it.jam, "jam", harusLebihDariNol = true)
            Angka.UANG.periksa(it.tarifPerJam, "tarif_per_jam")
        }
        when (modeBop) {
            ModeBop.PERSENTASE_BTKL -> Angka.PERSEN.periksa(
                persen ?: throw AturanDilanggar("bop_persentase", "Isi persentase BOP."),
                "bop_persentase",
            )
            ModeBop.LANGSUNG -> bopItem.forEach {
                wajibDiisi(it.keterangan)
                Angka.UANG.periksa(it.nominal, "nominal")
            }
            null -> Unit
        }
    }

    private fun wajibDiisi(keterangan: String) {
        if (keterangan.isBlank()) throw AturanDilanggar("keterangan", "Isi keterangan.")
    }

    /** Two decimals, as written in the Log aktivitas. */
    private fun BigDecimal.teks(): String = setScale(2).toPlainString()
}
