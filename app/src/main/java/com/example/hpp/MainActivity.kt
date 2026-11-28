package com.example.hpp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.hpp.ui.UntungPas
import com.example.hpp.ui.theme.TemaUntungPas

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val wadah = (application as Aplikasi).wadah
        setContent { TemaUntungPas { UntungPas(wadah) } }
    }
}
