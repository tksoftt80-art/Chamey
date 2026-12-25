package app.chamey.android.designsystem.tokens

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.chamey.android.R

val ChameySansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
)

val ChameyDisplayFamily = FontFamily(
    Font(R.font.fraunces_variable, FontWeight.SemiBold),
)

data class ChameyTypeScale(
    val display: TextStyle,
    val title: TextStyle,
    val h1: TextStyle,
    val h2: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val callout: TextStyle,
    val caption: TextStyle,
    val micro: TextStyle,
    val stat: TextStyle,
)

object ChameyTypeTokens {
    val scale = ChameyTypeScale(
        display = TextStyle(
            fontFamily = ChameyDisplayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 34.sp,
            lineHeight = 40.sp,
        ),
        title = TextStyle(
            fontFamily = ChameySansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 28.sp,
            lineHeight = 34.sp,
        ),
        h1 = TextStyle(
            fontFamily = ChameySansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 24.sp,
            lineHeight = 30.sp,
        ),
        h2 = TextStyle(
            fontFamily = ChameySansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
        ),
        body = TextStyle(
            fontFamily = ChameySansFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        ),
        bodyStrong = TextStyle(
            fontFamily = ChameySansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        ),
        callout = TextStyle(
            fontFamily = ChameySansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        caption = TextStyle(
            fontFamily = ChameySansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        ),
        micro = TextStyle(
            fontFamily = ChameySansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            lineHeight = 14.sp,
        ),
        stat = TextStyle(
            fontFamily = ChameySansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 28.sp,
            lineHeight = 32.sp,
            fontFeatureSettings = "tnum",
        ),
    )
}
