package com.example.hpp.data

import androidx.room.withTransaction
import com.example.hpp.domain.AksesDitolak
import com.example.hpp.domain.Aksi
import com.example.hpp.domain.AturanDilanggar
import com.example.hpp.domain.AturanPengguna
import com.example.hpp.domain.Izin
import com.example.hpp.domain.KataSandi
import com.example.hpp.domain.KodePemulihan
import com.example.hpp.domain.Peran
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

class RepoAkun(private val db: BasisData, private val sesi: Sesi) {
    fun pantau(id: Long): Flow<Pengguna?> = db.pengguna().pantau(id)

    suspend fun masuk(username: String, password: String) {
        val akun = db.pengguna().denganUsername(username.trim().lowercase())
        val cocok = akun != null && withContext(Dispatchers.Default) { KataSandi.cocok(password, akun.passwordHash) }
        if (akun == null || !cocok) throw AturanDilanggar("password", "Nama pengguna atau password salah.")
        if (!akun.aktif) throw AturanDilanggar("password", "Akun ini Nonaktif. Hubungi Pemilik.")
        sesi.masuk(akun.id)
    }

    fun keluar() = sesi.keluar()

    fun cobaDataContoh() = sesi.tandaiPilihanAwal(pakaiDataContoh = true)

    /**
     * "Mulai usaha saya": erases every row, Data contoh and demo accounts included,
     * and creates the first Pemilik. Returns the Kode pemulihan, shown only now.
     * Free on first launch; afterwards only a signed-in Pemilik may do it.
     */
    suspend fun mulaiUsahaSaya(nama: String, username: String, password: String): String {
        if (sesi.sudahPilihAwal.value) {
            Izin.wajib(sesi.pelaku(), Aksi.HAPUS_DATA_CONTOH)
            // Never wipe a real business.
            if (!sesi.dataContoh.value) throw AksesDitolak("Data contoh sudah dihapus.")
        }
        val namaBersih = nama.trim()
        val usernameBersih = username.trim().lowercase()
        AturanPengguna.periksaIdentitas(namaBersih, usernameBersih)
        AturanPengguna.periksaPassword(password)

        val kode = KodePemulihan.buat()
        val akun = withContext(Dispatchers.Default) {
            Pengguna(
                nama = namaBersih,
                username = usernameBersih,
                passwordHash = KataSandi.buatHash(password),
                peran = Peran.PEMILIK,
                kodePemulihanHash = KataSandi.buatHash(KodePemulihan.rapikan(kode)),
            )
        }
        val id = db.withTransaction {
            val sql = db.openHelper.writableDatabase
            // Children first, so the RESTRICT foreign keys hold.
            URUTAN_HAPUS.forEach { sql.execSQL("DELETE FROM $it") }
            sql.execSQL("DELETE FROM sqlite_sequence")
            db.pengguna().tambah(akun)
        }
        sesi.tandaiPilihanAwal(pakaiDataContoh = false)
        sesi.masuk(id)
        return kode
    }

    // --- Kelola pengguna ---

    fun daftar(): Flow<List<Pengguna>> = flow {
        Izin.wajib(sesi.pelaku(), Aksi.KELOLA_PENGGUNA)
        emitAll(db.pengguna().semua())
    }

    /** Create ([id] 0) or edit an account. A blank [password] keeps the old one. */
    suspend fun simpanPengguna(
        id: Long,
        nama: String,
        username: String,
        peran: Peran,
        aktif: Boolean,
        password: String,
    ) {
        val pelaku = sesi.pelaku()
        AturanPengguna.periksaUbah(pelaku, id, peran, aktif)
        val namaBersih = nama.trim()
        val usernameBersih = username.trim().lowercase()
        AturanPengguna.periksaIdentitas(namaBersih, usernameBersih)
        if (id == 0L || password.isNotEmpty()) AturanPengguna.periksaPassword(password)
        val hash = if (password.isEmpty()) null else withContext(Dispatchers.Default) { KataSandi.buatHash(password) }

        db.withTransaction {
            val lain = db.pengguna().denganUsername(usernameBersih)
            if (lain != null && lain.id != id) throw AturanDilanggar("username", "Nama pengguna sudah dipakai.")
            val lama = if (id == 0L) null else wajibPengguna(id)
            val baru = Pengguna(
                id = id,
                nama = namaBersih,
                username = usernameBersih,
                passwordHash = hash ?: lama!!.passwordHash,
                peran = peran,
                aktif = aktif,
                kodePemulihanHash = lama?.kodePemulihanHash,
            )
            val idBaru = if (lama == null) db.pengguna().tambah(baru) else id.also { db.pengguna().ubah(baru) }
            val status = if (aktif) "aktif" else "nonaktif"
            db.catat(
                pelaku.id, if (lama == null) "buat_user" else "ubah_user", "pengguna", idBaru,
                "$namaBersih (${peran.label}, $status)",
            )
        }
    }

    /** Only a never-used account is deleted; a used one is made Nonaktif. */
    suspend fun hapusPengguna(id: Long) = db.withTransaction {
        val pelaku = sesi.pelaku()
        val akun = wajibPengguna(id)
        AturanPengguna.periksaHapus(pelaku, id, db.pengguna().pernahDipakai(id))
        db.pengguna().hapus(id)
        db.catat(pelaku.id, "hapus_user", "pengguna", id, akun.nama)
    }

    private suspend fun wajibPengguna(id: Long) =
        db.pengguna().ambil(id) ?: throw AturanDilanggar("pengguna", "Akun tidak ditemukan.")

    /** Lupa password: only the Pemilik has a Kode pemulihan. */
    suspend fun pulihkanPassword(username: String, kode: String, passwordBaru: String) {
        AturanPengguna.periksaPassword(passwordBaru)
        val akun = db.pengguna().denganUsername(username.trim().lowercase())
        val hash = akun?.takeIf { it.peran == Peran.PEMILIK && it.aktif }?.kodePemulihanHash
        val cocok = hash != null &&
            withContext(Dispatchers.Default) { KataSandi.cocok(KodePemulihan.rapikan(kode), hash) }
        if (akun == null || !cocok) throw AturanDilanggar("kode", "Nama pengguna atau kode pemulihan salah.")

        val baru = withContext(Dispatchers.Default) { KataSandi.buatHash(passwordBaru) }
        db.withTransaction {
            db.pengguna().ubah(akun.copy(passwordHash = baru))
            db.catat(akun.id, "ubah_user", "pengguna", akun.id, "Password dipulihkan dengan kode pemulihan")
        }
    }

    private companion object {
        val URUTAN_HAPUS = listOf(
            "log_aktivitas", "pemakaian_bahan", "baris_tenaga_kerja", "bop_item", "batch_produksi",
            "resep_bahan", "resep_tenaga_kerja", "resep_bop_item", "resep",
            "bahan_baku", "produk", "pengguna",
        )
    }
}
