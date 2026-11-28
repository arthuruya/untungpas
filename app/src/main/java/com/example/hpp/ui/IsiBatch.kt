package com.example.hpp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import com.example.hpp.data.BahanBaku
import com.example.hpp.data.ResepDenganBaris
import com.example.hpp.data.jam
import com.example.hpp.data.keDomain
import com.example.hpp.data.keMaster
import com.example.hpp.data.persen
import com.example.hpp.data.qty
import com.example.hpp.data.uang
import com.example.hpp.domain.Aksi
import com.example.hpp.domain.Format
import com.example.hpp.domain.ModeBop
import com.example.hpp.domain.StatusBatch
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/** A new form filled from a Resep: qty and costs from the Resep, prices from the master. */
fun formDariResep(resep: ResepDenganBaris, bahan: List<BahanBaku>): FormBatch {
    val (aktif, nonaktif) = resep.bahan.sortedBy { it.id }
        .partition { baris -> bahan.any { it.id == baris.bahanBakuId && it.aktif } }
    val namaNonaktif = nonaktif.mapNotNull { baris -> bahan.firstOrNull { it.id == baris.bahanBakuId }?.nama }
    return FormBatch(
        produkId = resep.resep.produkId,
        resepId = resep.resep.id,
        tanggal = LocalDate.now().toString(),
        diproduksi = resep.resep.hasilStandar.toString(),
        bahan = aktif.map { BarisBahanForm(it.bahanBakuId, Format.isian(it.qty.qty())) }
            .ifEmpty { listOf(BarisBahanForm()) },
        catatan = if (namaNonaktif.isEmpty()) {
            ""
        } else {
            "Bahan Nonaktif tidak dimasukkan: ${namaNonaktif.joinToString()}."
        },
    ).denganBiaya(resep)
}

private fun FormBatch.denganBiaya(resep: ResepDenganBaris) = copy(
    kerja = resep.tenagaKerja.sortedBy { it.id }.map {
        BarisKerjaForm(it.keterangan, Format.isian(it.jam.jam()), Format.isian(it.tarifPerJam.uang()))
    },
    modeBop = resep.resep.modeBop,
    persen = resep.resep.bopPersentase?.let { Format.isian(it.persen()) }.orEmpty(),
    bop = resep.bopItem.sortedBy { it.id }.map { BarisBopForm(it.keterangan, Format.isian(it.nominal.uang())) },
)

private suspend fun muatForm(k: Konteks, id: Long, resepId: Long): FormBatch {
    if (id == 0L) {
        val resep = if (resepId == 0L) null else k.w.batch.ambilResep(resepId)
        return resep?.let { formDariResep(it, k.w.master.bahan().first()) }
            ?: FormBatch(tanggal = LocalDate.now().toString())
    }
    val satu = k.w.batch.ambil(id)
    val batch = satu.keDomain()
    val bolehHarga = k.boleh(Aksi.UBAH_HARGA_BAHAN)
    val form = FormBatch(
        produkId = batch.produkId,
        resepId = batch.resepId,
        tanggal = batch.tanggal,
        diproduksi = batch.jumlahDiproduksi.toString(),
        reject = batch.jumlahReject.toString(),
        bahan = batch.bahan.map {
            val harga = Format.isian(it.hargaSatuan)
            BarisBahanForm(it.bahanBakuId, Format.isian(it.qty), if (bolehHarga) harga else "", harga)
        },
        kerja = batch.tenagaKerja.map {
            BarisKerjaForm(it.keterangan, Format.isian(it.jam), Format.isian(it.tarifPerJam))
        },
        modeBop = batch.modeBop,
        persen = batch.bopPersentase?.let(Format::isian).orEmpty(),
        bop = batch.bopItem.map { BarisBopForm(it.keterangan, Format.isian(it.nominal)) },
    )
    // An Operator's Draft from a Resep: offer the Resep's BTKL and BOP to whoever completes it.
    val belumDiisi = batch.status == StatusBatch.DRAFT && form.kerja.isEmpty() && form.modeBop == null
    val resep = batch.resepId?.takeIf { belumDiisi && k.boleh(Aksi.ISI_BTKL_BOP) }
        ?.let { k.w.batch.ambilResep(it) }
    return resep?.let { form.denganBiaya(it) } ?: form
}

private fun <T> List<T>.ganti(i: Int, nilai: T) = toMutableList().also { it[i] = nilai }.toList()

private fun <T> List<T>.buang(i: Int) = filterIndexed { j, _ -> j != i }

@Composable
fun IsiBatch(k: Konteks, id: Long, resepId: Long, tersimpan: (Long) -> Unit) {
    var form by rememberSaveable { mutableStateOf<FormBatch?>(null) }
    var diubah by rememberSaveable { mutableStateOf(false) }
    var tinggalkan by rememberSaveable { mutableStateOf(false) }
    val pelaksana = ingatPelaksana()
    val produk = pantau { k.w.master.produk() }.orEmpty()
    val bahan = pantau { k.w.master.bahan() }.orEmpty()
    val resep = pantau { k.w.batch.daftarResep() }.orEmpty()
    val lama = pantau(id) { k.w.batch.pantau(id) }
    val isiBiaya = k.boleh(Aksi.ISI_BTKL_BOP)
    val bolehHarga = k.boleh(Aksi.UBAH_HARGA_BAHAN)
    val judul = if (id == 0L) "Batch baru" else "Ubah batch #$id"

    LaunchedEffect(Unit) { if (form == null) form = muatForm(k, id, resepId) }
    BackHandler(enabled = diubah) { tinggalkan = true }

    val isi = form
    if (isi == null) {
        Layar(judul, kembali = k.kembali) {}
        return
    }
    fun ubah(baru: FormBatch) {
        form = baru
        diubah = true
    }
    val galat = pelaksana.galat
    val induk = produk.firstOrNull { it.id == isi.produkId }
    // A Nonaktif master stays selectable only where this batch already uses it.
    val bahanLama = lama?.bahan?.map { it.bahanBakuId }.orEmpty()

    Layar(
        judul,
        kembali = { if (diubah) tinggalkan = true else k.kembali() },
        aksiUtama = "Simpan batch",
        pelaksana = pelaksana,
        padaAksiUtama = {
            val (isian, salah) = isi.periksa()
            if (isian == null) {
                pelaksana.galat = salah
                pelaksana.pesan = "Periksa kembali isian yang ditandai."
            } else {
                pelaksana.jalankan { tersimpan(k.w.batch.simpan(id.takeIf { it != 0L }, isian)) }
            }
        },
    ) {
        if (id == 0L && resep.isNotEmpty()) {
            Pilihan(
                "Pakai resep (boleh dikosongkan)",
                resep.firstOrNull { it.resep.id == isi.resepId }?.resep?.nama.orEmpty(),
                resep.filter { satu -> produk.any { it.id == satu.resep.produkId && it.aktif } },
                { it.resep.nama },
                { ubah(formDariResep(it, bahan).copy(tanggal = isi.tanggal)) },
                bantuan = "Resep mengisi form otomatis; Anda tetap bisa mengubahnya.",
            )
        }
        if (isi.catatan.isNotEmpty()) Peringatan(isi.catatan)
        Pilihan(
            "Produk", induk?.nama.orEmpty(),
            produk.filter { it.aktif || it.id == lama?.batch?.produkId }, { it.nama },
            { ubah(isi.copy(produkId = it.id, resepId = null)) },
            galat = galat["produk"],
        )
        PilihTanggal("Tanggal produksi", isi.tanggal) { ubah(isi.copy(tanggal = it)) }
        Bidang(
            "Jumlah diproduksi", isi.diproduksi, { ubah(isi.copy(diproduksi = it)) },
            galat = galat["diproduksi"] ?: galat["jumlah_diproduksi"], papanKetik = KeyboardType.Number,
        )
        Bidang(
            "Reject (tidak layak jual)", isi.reject, { ubah(isi.copy(reject = it)) },
            galat = galat["reject"] ?: galat["jumlah_reject"], papanKetik = KeyboardType.Number,
        )

        Judul("Bahan baku dipakai", PENJELASAN_BBB)
        galat["bahan"]?.let { Peringatan(it) }
        if (id == 0L && isi.resepId != null && bolehHarga) {
            Kartu {
                Text("Ada bahan yang harganya berubah?", style = MaterialTheme.typography.titleMedium)
                Penjelasan("Ketik harga baru pada bahan yang berubah, lalu nyalakan ini agar harga bahan baku ikut diperbarui.")
                Sakelar("Perbarui harga bahan baku", isi.perbaruiMaster) { ubah(isi.copy(perbaruiMaster = it)) }
            }
        }
        isi.bahan.forEachIndexed { i, baris ->
            val master = bahan.firstOrNull { it.id == baris.bahanId }
            fun jadi(baru: BarisBahanForm) = ubah(isi.copy(bahan = isi.bahan.ganti(i, baru)))
            Kartu {
                Pilihan(
                    "Bahan ${i + 1}", master?.nama.orEmpty(),
                    bahan.filter { it.aktif || it.id in bahanLama }, { "${it.nama} (${it.satuan})" },
                    // Another bahan: the old price no longer applies.
                    { if (it.id != baris.bahanId) jadi(BarisBahanForm(it.id, baris.qty)) },
                    galat = galat["bahan.$i.id"],
                )
                Bidang(
                    "Jumlah dipakai" + master?.let { " (${it.satuan})" }.orEmpty(),
                    baris.qty, { jadi(baris.copy(qty = it)) },
                    galat = galat["bahan.$i.qty"],
                    bantuan = master?.let { "Stok saat ini ${Format.angka(it.stok.qty())} ${it.satuan}" },
                    papanKetik = KeyboardType.Decimal,
                )
                if (bolehHarga) {
                    BidangUang(
                        "Harga satuan (Rp)", baris.harga, { jadi(baris.copy(harga = it)) },
                        galat = galat["bahan.$i.harga"],
                        bantuan = master?.let { "Kosong = harga bahan ${Format.rupiah(it.hargaSatuan.uang())}" },
                    )
                } else if (master != null) {
                    val harga = Format.baca(baris.hargaAwal) ?: master.hargaSatuan.uang()
                    Penjelasan("Harga satuan ${Format.rupiah(harga)}")
                }
                if (isi.bahan.size > 1) TombolHapus("Hapus baris") { ubah(isi.copy(bahan = isi.bahan.buang(i))) }
            }
        }
        TombolLain("Tambah bahan") { ubah(isi.copy(bahan = isi.bahan + BarisBahanForm())) }

        if (isiBiaya) {
            Judul("Tenaga kerja", PENJELASAN_BTKL)
            galat["tenaga_kerja"]?.let { Peringatan(it) }
            isi.kerja.forEachIndexed { i, baris ->
                fun jadi(baru: BarisKerjaForm) = ubah(isi.copy(kerja = isi.kerja.ganti(i, baru)))
                Kartu {
                    Bidang(
                        "Pekerjaan", baris.keterangan, { jadi(baris.copy(keterangan = it)) },
                        galat = galat["kerja.$i.keterangan"],
                    )
                    Bidang(
                        "Jam kerja", baris.jam, { jadi(baris.copy(jam = it)) },
                        galat = galat["kerja.$i.jam"], papanKetik = KeyboardType.Decimal,
                    )
                    BidangUang("Tarif per jam (Rp)", baris.tarif, { jadi(baris.copy(tarif = it)) }, galat = galat["kerja.$i.tarif"])
                    TombolHapus("Hapus baris") { ubah(isi.copy(kerja = isi.kerja.buang(i))) }
                }
            }
            TombolLain("Tambah tenaga kerja") { ubah(isi.copy(kerja = isi.kerja + BarisKerjaForm())) }

            Judul("Overhead (BOP)", PENJELASAN_BOP)
            galat["mode_bop"]?.let { Peringatan(it) }
            ModeBop.entries.forEach { mode ->
                FilterChip(
                    selected = isi.modeBop == mode,
                    onClick = {
                        val bop = if (mode == ModeBop.LANGSUNG && isi.bop.isEmpty()) listOf(BarisBopForm()) else isi.bop
                        ubah(isi.copy(modeBop = mode, bop = bop))
                    },
                    label = {
                        Text(if (mode == ModeBop.LANGSUNG) "Isi nominal biaya" else "Persen dari upah (BTKL)")
                    },
                )
            }
            if (isi.modeBop == ModeBop.PERSENTASE_BTKL) {
                Bidang(
                    "Persentase dari BTKL (%)", isi.persen, { ubah(isi.copy(persen = it)) },
                    galat = galat["persen"] ?: galat["bop_persentase"], papanKetik = KeyboardType.Decimal,
                )
            }
            if (isi.modeBop == ModeBop.LANGSUNG) {
                isi.bop.forEachIndexed { i, baris ->
                    fun jadi(baru: BarisBopForm) = ubah(isi.copy(bop = isi.bop.ganti(i, baru)))
                    Kartu {
                        Bidang(
                            "Nama biaya", baris.keterangan, { jadi(baris.copy(keterangan = it)) },
                            galat = galat["bop.$i.keterangan"],
                        )
                        BidangUang("Nominal (Rp)", baris.nominal, { jadi(baris.copy(nominal = it)) }, galat = galat["bop.$i.nominal"])
                        TombolHapus("Hapus baris") { ubah(isi.copy(bop = isi.bop.buang(i))) }
                    }
                }
                TombolLain("Tambah biaya overhead") { ubah(isi.copy(bop = isi.bop + BarisBopForm())) }
            }
        } else {
            Penjelasan("BTKL dan BOP diisi oleh Bagian keuangan.")
        }

        val pratinjau = isi.pratinjau(
            induk?.keMaster(),
            { dicari -> bahan.firstOrNull { it.id == dicari }?.hargaSatuan?.uang() },
            lama?.batch?.markupPersen?.persen(),
        )
        if (pratinjau != null) {
            val hasil = pratinjau.hasil
            Judul("Perkiraan", "Berubah mengikuti isian di atas.")
            Kartu {
                Angkanya("BBB", Format.rupiah(hasil.bbb))
                // BTKL and BOP an Operator cannot edit still count towards the totals.
                if (isiBiaya || hasil.btkl > BigDecimal.ZERO) {
                    Angkanya("BTKL", Format.rupiah(hasil.btkl))
                    Angkanya("BOP", Format.rupiah(hasil.bop))
                    Angkanya("Total HPP", Format.rupiah(hasil.totalHpp), tebal = true)
                    if (pratinjau.jumlahLengkap && isi.kerja.isNotEmpty() && isi.modeBop != null && induk != null) {
                        Angkanya("HPP per ${induk.satuan}", Format.rupiah(hasil.hppPerUnit))
                        Angkanya("Harga jual", Format.rupiah(hasil.hargaJual), tebal = true)
                    }
                }
            }
        }
    }

    if (tinggalkan) {
        Konfirmasi("Buang isian?", "Perubahan belum disimpan.", "Buang", batal = { tinggalkan = false }) {
            tinggalkan = false
            k.kembali()
        }
    }
}
