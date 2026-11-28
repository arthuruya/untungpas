package com.example.hpp.domain

object AturanPengguna {
    private const val PANJANG_PASSWORD = 8

    fun periksaPassword(password: String) {
        if (password.length < PANJANG_PASSWORD) {
            throw AturanDilanggar("password", "Password paling sedikit $PANJANG_PASSWORD karakter.")
        }
    }

    /** Nobody can lock themselves out, so an active Pemilik always remains. */
    fun periksaUbah(pelaku: Pelaku, targetId: Long, peranBaru: Peran, aktifBaru: Boolean) {
        Izin.wajib(pelaku, Aksi.KELOLA_PENGGUNA)
        if (targetId != pelaku.id) return
        if (peranBaru != pelaku.peran) throw AturanDilanggar("peran", "Anda tidak bisa mengganti peran akun sendiri.")
        if (!aktifBaru) throw AturanDilanggar("aktif", "Anda tidak bisa menonaktifkan akun sendiri.")
    }

    fun periksaHapus(pelaku: Pelaku, targetId: Long, pernahDipakai: Boolean) {
        Izin.wajib(pelaku, Aksi.KELOLA_PENGGUNA)
        if (targetId == pelaku.id) throw AturanDilanggar("hapus", "Anda tidak bisa menghapus akun sendiri.")
        if (pernahDipakai) throw AturanDilanggar("hapus", "Akun ini sudah dipakai. Jadikan Nonaktif saja.")
    }
}
