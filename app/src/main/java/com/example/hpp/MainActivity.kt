package com.example.hpp

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.hpp.ui.UntungPas
import com.example.hpp.ui.theme.ModeTema
import com.example.hpp.ui.theme.TemaUntungPas
import com.example.hpp.ui.theme.WarnaTema
import com.example.hpp.ui.theme.gelap

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val wadah = (application as Aplikasi).wadah
        setContent {
            val warna by wadah.sesi.warna.collectAsState()
            val pilihanMode by wadah.sesi.mode.collectAsState()
            val mode = ModeTema.dari(pilihanMode)
            val gelap = mode.gelap()
            // The status bar icons follow the theme chosen here, not the system's.
            LaunchedEffect(gelap) {
                val bar = if (gelap) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(bar, bar)
            }
            TemaUntungPas(WarnaTema.dari(warna), mode) { UntungPas(wadah) }
        }
    }
}
