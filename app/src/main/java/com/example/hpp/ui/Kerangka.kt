package com.example.hpp.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.hpp.R
import com.example.hpp.Wadah
import com.example.hpp.data.Pengguna
import com.example.hpp.domain.Aksi
import com.example.hpp.domain.Izin
import com.example.hpp.domain.Pelaku

/** The bottom bar. [perlu] hides what the role may not open. */
enum class Tujuan(val rute: String, val label: String, @DrawableRes val ikon: Int, val perlu: Aksi?) {
    BERANDA("beranda", "Beranda", R.drawable.ic_beranda, null),
    PRODUKSI("produksi", "Produksi", R.drawable.ic_produksi, Aksi.BACA_DATA),
    BAHAN("bahan", "Bahan", R.drawable.ic_bahan, Aksi.BACA_DATA),
    LAPORAN("laporan", "Laporan", R.drawable.ic_laporan, Aksi.BACA_LAPORAN),
    LAINNYA("lainnya", "Lainnya", R.drawable.ic_lainnya, null),
}

/** What every screen needs. */
class Konteks(
    val w: Wadah,
    val akun: Pengguna,
    val buka: (String) -> Unit,
    val kembali: () -> Unit,
    val mulaiUsahaSaya: () -> Unit,
) {
    val pelaku = Pelaku(akun.id, akun.peran)

    fun boleh(aksi: Aksi) = Izin.boleh(akun.peran, aksi)
}

private fun NavBackStackEntry.angka(nama: String) = arguments?.getLong(nama) ?: 0L

@Composable
fun Kerangka(w: Wadah, akun: Pengguna, mulaiUsahaSaya: () -> Unit) {
    val nav = rememberNavController()
    val entri by nav.currentBackStackEntryAsState()
    val rute = entri?.destination?.route ?: Tujuan.BERANDA.rute
    val tab = Tujuan.entries.filter { it.perlu == null || Izin.boleh(akun.peran, it.perlu) }
    val k = Konteks(w, akun, { nav.navigate(it) }, { nav.popBackStack() }, mulaiUsahaSaya)

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (tab.any { it.rute == rute }) {
                NavigationBar {
                    tab.forEach { tujuan ->
                        NavigationBarItem(
                            selected = tujuan.rute == rute,
                            onClick = {
                                nav.navigate(tujuan.rute) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(painterResource(tujuan.ikon), contentDescription = null) },
                            label = { Text(tujuan.label, maxLines = 1) },
                        )
                    }
                }
            }
        },
    ) { sela ->
        NavHost(
            nav,
            startDestination = Tujuan.BERANDA.rute,
            modifier = Modifier.padding(sela).consumeWindowInsets(sela),
        ) {
            fun angka(vararg nama: String) = nama.map { navArgument(it) { type = NavType.LongType } }

            composable("beranda") { Beranda(k) }
            composable("produksi") { DaftarBatch(k) }
            composable("bahan") { DaftarBahan(k) }
            composable("laporan") { Laporan(k) }
            composable("log") { LogAktivitasLayar(k) }
            composable("pengguna") { DaftarPengguna(k) }
            composable("pengguna-form/{id}", angka("id")) { IsiPengguna(k, it.angka("id")) }
            composable("pengaturan") { Pengaturan(k) }
            composable("lainnya") { Lainnya(k) }
            composable("batch/{id}", angka("id")) { DetailBatch(k, it.angka("id")) }
            composable("batch-form/{id}/{resep}", angka("id", "resep")) {
                IsiBatch(k, it.angka("id"), it.angka("resep")) { idTersimpan ->
                    nav.popBackStack()
                    if (nav.currentBackStackEntry?.destination?.route != "batch/{id}") {
                        nav.navigate("batch/$idTersimpan")
                    }
                }
            }
            composable("bahan-form/{id}", angka("id")) { IsiBahan(k, it.angka("id")) }
            composable("produk") { DaftarProduk(k) }
            composable("produk-form/{id}", angka("id")) { IsiProduk(k, it.angka("id")) }
            composable("markup/{id}", angka("id")) { IsiMarkupProduk(k, it.angka("id")) }
            composable("resep") { DaftarResep(k) }
        }
    }
}
