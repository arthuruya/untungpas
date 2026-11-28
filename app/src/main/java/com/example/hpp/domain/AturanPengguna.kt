package com.example.hpp.domain

object AturanPengguna {
    private const val PANJANG_PASSWORD = 8
    private val POLA_USERNAME = Regex("[a-z0-9._]{3,30}")

    fun periksaIdentitas(nama: String, username: String) {
        if (nama.isBlank()) throw AturanDilanggar("nama", "Isi nama.")
        if (!username.matches(POLA_USERNAME)) {
            throw AturanDilanggar("username", "3 sampai 30 huruf kecil, angka, titik, atau garis bawah.")
        }
    }

    fun periksaPassword(password: String) {
        if (password.length < PANJANG_PASSWORD) {
            throw AturanDilanggar("password", "Password paling sedikit $PANJANG_PASSWORD karakter.")
        }
    }

    /**
     * Nobody can lock themselves out, so an active Pemilik always remains.
     * There is one Pemilik; other accounts get the other roles. [targetId] 0 is a new account.
     */
    fun periksaUbah(pelaku: Pelaku, targetId: Long, peranBaru: Peran, aktifBaru: Boolean) {
        Izin.wajib(pelaku, Aksi.KELOLA_PENGGUNA)
        if (targetId != pelaku.id) {
            if (peranBaru == Peran.PEMILIK) throw AturanDilanggar("peran", "Pemilik hanya satu akun.")
            return
        }
        if (peranBaru != pelaku.peran) throw AturanDilanggar("peran", "Anda tidak bisa mengganti peran akun sendiri.")
        if (!aktifBaru) throw AturanDilanggar("aktif", "Anda tidak bisa menonaktifkan akun sendiri.")
    }

    fun periksaHapus(pelaku: Pelaku, targetId: Long, pernahDipakai: Boolean) {
        Izin.wajib(pelaku, Aksi.KELOLA_PENGGUNA)
        if (targetId == pelaku.id) throw AturanDilanggar("hapus", "Anda tidak bisa menghapus akun sendiri.")
        if (pernahDipakai) throw AturanDilanggar("hapus", "Akun ini sudah dipakai. Jadikan Nonaktif saja.")
    }
}
