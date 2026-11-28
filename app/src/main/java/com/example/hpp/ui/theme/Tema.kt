package com.example.hpp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Theme colour chosen in Pengaturan. Teal is the default. */
enum class WarnaTema(val label: String) {
    TEAL("Teal"), ORANYE("Oranye"), NAVY("Navy");

    companion object {
        fun dari(nama: String) = entries.firstOrNull { it.name == nama } ?: TEAL
    }
}

enum class ModeTema(val label: String) {
    SISTEM("Ikut sistem"), TERANG("Terang"), GELAP("Gelap");

    companion object {
        fun dari(nama: String) = entries.firstOrNull { it.name == nama } ?: SISTEM
    }
}

/** The tonal steps of one theme colour; every text pair below meets 4.5:1. */
private class Palet(
    val utama: Color,
    val wadah: Color,
    val diAtasWadah: Color,
    val utamaGelap: Color,
    val diAtasUtamaGelap: Color,
    val wadahGelap: Color,
    val diAtasWadahGelap: Color,
)

private fun palet(warna: WarnaTema) = when (warna) {
    WarnaTema.TEAL -> Palet(
        Color(0xFF0F766E), Color(0xFFCCFBF1), Color(0xFF134E4A),
        Color(0xFF5EEAD4), Color(0xFF042F2E), Color(0xFF115E59), Color(0xFFCCFBF1),
    )
    WarnaTema.ORANYE -> Palet(
        Color(0xFFC2410C), Color(0xFFFFEDD5), Color(0xFF7C2D12),
        Color(0xFFFDBA74), Color(0xFF431407), Color(0xFF9A3412), Color(0xFFFFEDD5),
    )
    WarnaTema.NAVY -> Palet(
        Color(0xFF1E3A8A), Color(0xFFDBEAFE), Color(0xFF1E3A8A),
        Color(0xFF93C5FD), Color(0xFF0B1F4D), Color(0xFF1E40AF), Color(0xFFDBEAFE),
    )
}

private fun skemaTerang(p: Palet) = lightColorScheme(
    primary = p.utama,
    onPrimary = Color.White,
    primaryContainer = p.wadah,
    onPrimaryContainer = p.diAtasWadah,
    secondary = p.utama,
    onSecondary = Color.White,
    secondaryContainer = p.wadah,
    onSecondaryContainer = p.diAtasWadah,
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFF8FAFC),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFEAEFF5),
    surfaceContainerHighest = Color(0xFFE2E8F0),
    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFFCBD5E1),
    error = Color(0xFFB91C1C),
    onError = Color.White,
)

private fun skemaGelap(p: Palet) = darkColorScheme(
    primary = p.utamaGelap,
    onPrimary = p.diAtasUtamaGelap,
    primaryContainer = p.wadahGelap,
    onPrimaryContainer = p.diAtasWadahGelap,
    secondary = p.utamaGelap,
    onSecondary = p.diAtasUtamaGelap,
    secondaryContainer = p.wadahGelap,
    onSecondaryContainer = p.diAtasWadahGelap,
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF0B1120),
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Color(0xFF334155),
    onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceContainerLowest = Color(0xFF060A14),
    surfaceContainerLow = Color(0xFF111827),
    surfaceContainer = Color(0xFF162032),
    surfaceContainerHigh = Color(0xFF1E293B),
    surfaceContainerHighest = Color(0xFF263449),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFF334155),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A),
)

@Composable
fun ModeTema.gelap() = when (this) {
    ModeTema.SISTEM -> isSystemInDarkTheme()
    ModeTema.TERANG -> false
    ModeTema.GELAP -> true
}

@Composable
fun TemaUntungPas(
    warna: WarnaTema = WarnaTema.TEAL,
    mode: ModeTema = ModeTema.SISTEM,
    isi: @Composable () -> Unit,
) {
    val gelap = mode.gelap()
    val p = palet(warna)
    MaterialTheme(
        colorScheme = if (gelap) skemaGelap(p) else skemaTerang(p),
        typography = Tipografi,
        content = isi,
    )
}
