package com.muz.wiridtasbih.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp
import com.muz.wiridtasbih.R

/**
 * Fon khas Arab/Jawi (Noto Naskh Arabic) yang disimpan terus dalam APK.
 * Menyokong penuh baris harakat al-Quran dan huruf khas Jawi supaya paparan
 * sentiasa jelas, kemas, dan tidak bergantung kepada fon sistem telefon.
 */
object ArabicTypography {

    val NaskhFontFamily: FontFamily = FontFamily(
        Font(R.font.noto_naskh_arabic_regular, FontWeight.Normal),
        Font(R.font.noto_naskh_arabic_bold, FontWeight.Bold)
    )

    private val HarakatSafeLineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None
    )

    /**
     * Gaya teks Arab/Jawi dengan arah kanan-ke-kiri (RTL) sebenar
     * dan jarak baris luas (~1.95x) supaya harakat tidak bertindih atau terpotong.
     */
    fun arabicTextStyle(
        fontSizeSp: Float = 26f,
        fontWeight: FontWeight = FontWeight.Normal,
        textAlign: TextAlign = TextAlign.Right
    ): TextStyle {
        val clampedSize = fontSizeSp.coerceIn(18f, 44f)
        return TextStyle(
            fontFamily = NaskhFontFamily,
            fontWeight = fontWeight,
            fontSize = clampedSize.sp,
            lineHeight = (clampedSize * 1.95f).sp,
            letterSpacing = 0.sp,
            textAlign = textAlign,
            textDirection = TextDirection.Rtl,
            lineHeightStyle = HarakatSafeLineHeightStyle
        )
    }

    /**
     * Gaya teks Rumi (sebutan) dengan jarak baris selesa untuk bacaan di skrin kecil.
     */
    fun rumiTextStyle(
        fontSizeSp: Float = 15f,
        fontWeight: FontWeight = FontWeight.Medium
    ): TextStyle {
        val clampedSize = fontSizeSp.coerceIn(12f, 26f)
        return TextStyle(
            fontWeight = fontWeight,
            fontSize = clampedSize.sp,
            lineHeight = (clampedSize * 1.55f).sp,
            textDirection = TextDirection.Ltr
        )
    }

    /**
     * Gaya teks terjemahan Bahasa Melayu.
     */
    fun translationTextStyle(
        fontSizeSp: Float = 14f,
        fontWeight: FontWeight = FontWeight.Normal
    ): TextStyle {
        val clampedSize = fontSizeSp.coerceIn(12f, 24f)
        return TextStyle(
            fontWeight = fontWeight,
            fontSize = clampedSize.sp,
            lineHeight = (clampedSize * 1.55f).sp,
            textDirection = TextDirection.Ltr
        )
    }
}
