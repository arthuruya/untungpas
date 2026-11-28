package com.example.hpp.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.example.hpp.R

// One variable font file covers every weight (supported from API 26).
@OptIn(ExperimentalTextApi::class)
private fun bobot(weight: FontWeight) = Font(
    R.font.plus_jakarta_sans,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val PlusJakartaSans = FontFamily(
    bobot(FontWeight.Normal),
    bobot(FontWeight.Medium),
    bobot(FontWeight.SemiBold),
    bobot(FontWeight.Bold),
)

private fun TextStyle.jakarta() = copy(fontFamily = PlusJakartaSans)

val Tipografi = Typography().run {
    Typography(
        displayLarge = displayLarge.jakarta(),
        displayMedium = displayMedium.jakarta(),
        displaySmall = displaySmall.jakarta(),
        headlineLarge = headlineLarge.jakarta(),
        headlineMedium = headlineMedium.jakarta(),
        headlineSmall = headlineSmall.jakarta(),
        titleLarge = titleLarge.jakarta().copy(fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.jakarta().copy(fontWeight = FontWeight.SemiBold),
        titleSmall = titleSmall.jakarta(),
        bodyLarge = bodyLarge.jakarta(),
        bodyMedium = bodyMedium.jakarta(),
        bodySmall = bodySmall.jakarta(),
        labelLarge = labelLarge.jakarta(),
        labelMedium = labelMedium.jakarta(),
        labelSmall = labelSmall.jakarta(),
    )
}

/** Money columns: equal-width digits so amounts line up. */
fun TextStyle.angkaTabular() = copy(fontFeatureSettings = "tnum")
