package com.baimsg.ui.theme

import android.util.Log
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.text.googlefonts.isAvailableOnDevice
import com.baimsg.framework.designsystem.R
import com.baimsg.type.theme.BuiltInFontFamily

// Set of Material typography styles to start with

private val googleFontsProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

@Composable
public fun googleFontsAvailable(): Boolean {
    val context = LocalContext.current

    return runCatching {
        googleFontsProvider.isAvailableOnDevice(context.applicationContext)
    }.getOrElse {
        it.printStackTrace()
        if (it is IllegalStateException) Log.e(
            "Typography",
            "Google Fonts certificates don't match. Is the user using a VPN?"
        )
        false
    }
}

private val poppinsFonts = listOf(
    Font(R.font.dm_sans_regular, weight = FontWeight.Normal),
    Font(R.font.dm_sans_medium, weight = FontWeight.Medium),
    Font(R.font.dm_sans_bold, weight = FontWeight.Bold),
)


private val poppinsFontFamily = FontFamily(poppinsFonts)
private fun googleFontsFamilyFrom(font: BuiltInFontFamily) = font.googleFont?.let {
    FontFamily(
        listOf(
            Font(
                googleFont = it,
                fontProvider = googleFontsProvider,
                weight = FontWeight.Light
            ),
            Font(
                googleFont = it,
                fontProvider = googleFontsProvider,
                weight = FontWeight.Normal
            ),
            Font(
                googleFont = it,
                fontProvider = googleFontsProvider,
                weight = FontWeight.Medium
            ),
            Font(
                googleFont = it,
                fontProvider = googleFontsProvider,
                weight = FontWeight.SemiBold
            ),
            Font(
                googleFont = it,
                fontProvider = googleFontsProvider,
                weight = FontWeight.Bold
            )
        ) + poppinsFonts
    )
}

internal fun typographyOf(
    fontFamily: BuiltInFontFamily,
): Typography {

    val default = Typography()

    val fontFamily = when {
        fontFamily == BuiltInFontFamily.System -> FontFamily.Default
        fontFamily.googleFont != null -> googleFontsFamilyFrom(fontFamily)
        else -> poppinsFontFamily
    }

    return Typography(
        displayLarge = default.displayLarge.copy(fontFamily = fontFamily),
        displayMedium = default.displayMedium.copy(fontFamily = fontFamily),
        displaySmall = default.displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = default.headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = default.headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = default.headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = default.titleLarge.copy(fontFamily = fontFamily),
        titleMedium = default.titleMedium.copy(fontFamily = fontFamily),
        titleSmall = default.titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = default.bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = default.bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = default.bodySmall.copy(fontFamily = fontFamily),
        labelLarge = default.labelLarge.copy(fontFamily = fontFamily),
        labelMedium = default.labelMedium.copy(fontFamily = fontFamily),
        labelSmall = default.labelSmall.copy(fontFamily = fontFamily),
    )
}