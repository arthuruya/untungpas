package com.example.hpp.domain

data class BarisDokumen(val label: String, val nilai: String, val tebal: Boolean = false)

data class Bagian(val judul: String, val baris: List<BarisDokumen>)

/** A report as plain text, drawn the same way on screen and in the PDF. */
data class Dokumen(val judul: String, val keterangan: String, val bagian: List<Bagian>)

object LaporanBatch {
    /**
     * Laporan Rincian Biaya, HPP and Harga Jual of one batch. A Draft has no HPP,
     * so only its rows are listed. [bahan] maps an id to nama and satuan.
     */
    fun susun(
        batch: Batch,
        produk: MasterProduk,
        namaProduk: String,
        satuan: String,
        bahan: Map<Long, Pair<String, String>>,
    ): Dokumen {
        val hasil = if (batch.status == StatusBatch.LENGKAP) batch.hitung(produk) else null
        val rincian = buildList {
            batch.bahan.forEach {
                val (nama, ukuran) = bahan[it.bahanBakuId] ?: ("" to "")
                add(
                    BarisDokumen(
                        "$nama: ${Format.angka(it.qty)} $ukuran × ${Format.rupiah(it.hargaSatuan)}",
                        Format.rupiah(it.qty * it.hargaSatuan),
                    ),
                )
            }
            hasil?.let { add(BarisDokumen("Total BBB", Format.rupiah(it.bbb), true)) }
            batch.tenagaKerja.forEach {
                add(
                    BarisDokumen(
                        "${it.keterangan}: ${Format.angka(it.jam)} jam × ${Format.rupiah(it.tarifPerJam)}",
                        Format.rupiah(it.jam * it.tarifPerJam),
                    ),
                )
            }
            hasil?.let { add(BarisDokumen("Total BTKL", Format.rupiah(it.btkl), true)) }
            batch.bopItem.forEach { add(BarisDokumen(it.keterangan, Format.rupiah(it.nominal))) }
            hasil?.let {
                val persen = batch.bopPersentase.takeIf { batch.modeBop == ModeBop.PERSENTASE_BTKL }
                val label = if (persen != null) "Total BOP (${Format.angka(persen)}% dari BTKL)" else "Total BOP"
                add(BarisDokumen(label, Format.rupiah(it.bop), true))
            }
        }

        val bagian = mutableListOf(Bagian("Laporan Rincian Biaya", rincian))
        if (hasil != null) {
            bagian += Bagian(
                "Laporan HPP",
                listOf(
                    BarisDokumen("Total HPP", Format.rupiah(hasil.totalHpp)),
                    BarisDokumen("Jumlah diproduksi", "${hasil.jumlahDiproduksi} $satuan"),
                    BarisDokumen("Reject", "${hasil.jumlahReject} $satuan"),
                    BarisDokumen("Unit layak jual", "${hasil.unitLayakJual} $satuan"),
                    BarisDokumen("HPP per $satuan", Format.rupiah(hasil.hppPerUnit), true),
                ),
            )
            bagian += Bagian(
                "Laporan Harga Jual",
                listOf(
                    BarisDokumen("HPP per $satuan", Format.rupiah(hasil.hppPerUnit)),
                    BarisDokumen("Markup", "${Format.angka(hasil.markupPersen)}%"),
                    BarisDokumen("Dibulatkan ke atas kelipatan", Format.rupiah(hasil.kelipatanPembulatan)),
                    BarisDokumen("Harga jual", Format.rupiah(hasil.hargaJual), true),
                    BarisDokumen("Laba per $satuan", Format.rupiah(hasil.labaPerUnit)),
                ),
            )
        }
        return Dokumen(
            judul = "$namaProduk, batch #${batch.id}",
            keterangan = "${Format.tanggal(batch.tanggal)} · ${batch.status.label}",
            bagian = bagian,
        )
    }
}
