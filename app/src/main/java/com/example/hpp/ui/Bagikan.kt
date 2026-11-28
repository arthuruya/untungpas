package com.example.hpp.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.hpp.R
import com.example.hpp.domain.Dokumen
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// A4 in points.
private const val LEBAR = 595
private const val TINGGI = 842
private const val TEPI = 40f
private const val LEBAR_NILAI = 150

private fun tulisPdf(context: Context, dokumen: Dokumen, file: File) {
    val huruf = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.DEFAULT
    fun cat(ukuran: Float, tebal: Boolean) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(huruf, if (tebal) Typeface.BOLD else Typeface.NORMAL)
        textSize = ukuran
        fontFeatureSettings = "tnum"
    }
    fun susun(teks: String, cat: TextPaint, lebar: Int, rata: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL) =
        StaticLayout.Builder.obtain(teks, 0, teks.length, cat, lebar).setAlignment(rata).build()

    val penuh = (LEBAR - 2 * TEPI).toInt()
    val pdf = PdfDocument()
    var nomor = 1
    var halaman = pdf.startPage(PdfDocument.PageInfo.Builder(LEBAR, TINGGI, nomor).create())
    var y = TEPI

    fun siapkan(tinggi: Float) {
        if (y + tinggi <= TINGGI - TEPI) return
        pdf.finishPage(halaman)
        halaman = pdf.startPage(PdfDocument.PageInfo.Builder(LEBAR, TINGGI, ++nomor).create())
        y = TEPI
    }

    fun gambar(isi: StaticLayout, x: Float) {
        halaman.canvas.save()
        halaman.canvas.translate(x, y)
        isi.draw(halaman.canvas)
        halaman.canvas.restore()
    }

    fun paragraf(teks: String, cat: TextPaint, jarak: Float) {
        val isi = susun(teks, cat, penuh)
        siapkan(isi.height + jarak)
        gambar(isi, TEPI)
        y += isi.height + jarak
    }

    paragraf(dokumen.judul, cat(18f, true), 4f)
    paragraf(dokumen.keterangan, cat(11f, false), 12f)
    dokumen.bagian.forEach { bagian ->
        siapkan(60f) // a heading never ends a page
        y += 8f
        paragraf(bagian.judul, cat(13f, true), 6f)
        bagian.baris.forEach { baris ->
            val label = susun(baris.label, cat(11f, baris.tebal), penuh - LEBAR_NILAI - 12)
            val nilai = susun(baris.nilai, cat(11f, baris.tebal), LEBAR_NILAI, Layout.Alignment.ALIGN_OPPOSITE)
            val tinggi = maxOf(label.height, nilai.height).toFloat()
            siapkan(tinggi + 4f)
            gambar(label, TEPI)
            gambar(nilai, LEBAR - TEPI - LEBAR_NILAI)
            y += tinggi + 4f
        }
    }
    pdf.finishPage(halaman)
    file.outputStream().use { pdf.writeTo(it) }
    pdf.close()
}

/** Files to share live in the cache, the only folder the FileProvider exposes. */
private suspend fun bagikan(context: Context, nama: String, jenis: String, tulis: (File) -> Unit) {
    val file = withContext(Dispatchers.IO) {
        val folder = File(context.cacheDir, "bagikan").apply { mkdirs() }
        File(folder, nama).also(tulis)
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.berkas", file)
    val kirim = Intent(Intent.ACTION_SEND)
        .setType(jenis)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    kirim.clipData = ClipData.newRawUri(nama, uri)
    context.startActivity(Intent.createChooser(kirim, "Bagikan $nama"))
}

suspend fun bagikanPdf(context: Context, nama: String, dokumen: Dokumen) =
    bagikan(context, nama, "application/pdf") { tulisPdf(context, dokumen, it) }

suspend fun bagikanCsv(context: Context, nama: String, isi: String) =
    bagikan(context, nama, "text/csv") { it.writeText(isi) }
