package com.example.hpp.domain

import org.junit.Test

class AturanPenggunaTest {
    private val pemilik = Pelaku(1, Peran.PEMILIK)

    @Test
    fun namaDanUsernameDiperiksa() {
        ditolak("nama") { AturanPengguna.periksaIdentitas(" ", "sari") }
        ditolak("username") { AturanPengguna.periksaIdentitas("Sari", "Sa ri") }
        AturanPengguna.periksaIdentitas("Sari", "sari.2")
    }

    @Test
    fun pemilikHanyaSatuYaituAkunSendiri() {
        ditolak("peran") { AturanPengguna.periksaUbah(pemilik, 0, Peran.PEMILIK, true) }
        ditolak("peran") { AturanPengguna.periksaUbah(pemilik, 2, Peran.PEMILIK, true) }
        AturanPengguna.periksaUbah(pemilik, 1, Peran.PEMILIK, true)
        AturanPengguna.periksaUbah(pemilik, 0, Peran.OPERATOR, true)
    }

    @Test
    fun selainPemilikDitolak() {
        terlarang { AturanPengguna.periksaUbah(Pelaku(3, Peran.KEUANGAN), 0, Peran.OPERATOR, true) }
    }
}
