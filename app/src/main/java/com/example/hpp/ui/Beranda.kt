package com.example.hpp.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.hpp.data.keDomain
import com.example.hpp.data.keMaster
import com.example.hpp.data.qty
import com.example.hpp.domain.Format
import com.example.hpp.domain.StatusBatch
import com.example.hpp.domain.Stok

@Composable
fun Beranda(k: Konteks) {
    val bahan = pantau { k.w.master.bahan() }.orEmpty()
    val produk = pantau { k.w.master.produk() }.orEmpty()
    val batch = pantau { k.w.batch.daftar() }.orEmpty()

    Layar("Beranda") {
        Text("Halo, ${k.akun.nama}", style = MaterialTheme.typography.titleLarge)

        Judul("Stok menipis")
        val menipis = bahan.filter { it.aktif && Stok.menipis(it.stok.qty(), it.stokMinimum.qty()) }
        if (menipis.isEmpty()) Penjelasan("Tidak ada bahan yang menipis.")
        menipis.forEach {
            Kartu(klik = { k.buka("bahan") }) {
                Angkanya(it.nama, "${Format.angka(it.stok.qty())} ${it.satuan}")
                Penjelasan("Menipis: batas ${Format.angka(it.stokMinimum.qty())} ${it.satuan}")
            }
        }

        Judul("Batch Draft", "Batch yang belum diisi biaya tenaga kerja dan overhead.")
        val draft = batch.filter { it.batch.status == StatusBatch.DRAFT }
        if (draft.isEmpty()) Penjelasan("Tidak ada batch Draft.")
        draft.forEach { satu ->
            Kartu(klik = { k.buka("batch/${satu.batch.id}") }) {
                val nama = produk.firstOrNull { it.id == satu.batch.produkId }?.nama.orEmpty()
                Text("#${satu.batch.id} $nama")
                Penjelasan("${Format.tanggal(satu.batch.tanggal)} · ${satu.batch.jumlahDiproduksi} unit")
            }
        }

        Judul("HPP dan harga jual terbaru", "HPP per unit: biaya membuat satu produk yang layak jual.")
        // The list is already newest first, so the first Lengkap batch per Produk wins.
        val terbaru = batch.filter { it.batch.status == StatusBatch.LENGKAP }.distinctBy { it.batch.produkId }
        if (terbaru.isEmpty()) Penjelasan("Belum ada batch Lengkap.")
        terbaru.forEach { satu ->
            val induk = produk.firstOrNull { it.id == satu.batch.produkId } ?: return@forEach
            val hasil = satu.keDomain().hitung(induk.keMaster())
            Kartu(klik = { k.buka("batch/${satu.batch.id}") }) {
                Text(induk.nama, style = MaterialTheme.typography.titleMedium)
                Angkanya("HPP per ${induk.satuan}", Format.rupiah(hasil.hppPerUnit))
                Angkanya("Harga jual", Format.rupiah(hasil.hargaJual), tebal = true)
                Penjelasan("Dari batch ${Format.tanggal(satu.batch.tanggal)}")
            }
        }
    }
}
