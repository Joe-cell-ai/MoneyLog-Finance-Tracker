@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.openfinanceai

import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.provider.Settings
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.graphics.pdf.PdfRenderer
import android.graphics.Paint as AndroidPaint
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import androidx.fragment.app.FragmentActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.text.NumberFormat
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private var Green by mutableStateOf(Color(0xFF0284C7))
private var Mint by mutableStateOf(Color(0xFFE0F2FE))
private var IncomeGreen by mutableStateOf(Color(0xFF0E7490))
private var ExpenseRed by mutableStateOf(Color(0xFFD94F69))
private var SavingsBlue by mutableStateOf(Color(0xFF0284C7))
private var Ink by mutableStateOf(Color(0xFF0F2942))
private var Muted by mutableStateOf(Color(0xFF64748B))
private var Page by mutableStateOf(Color(0xFFF4FAFE))
private var IncomeTint by mutableStateOf(Color(0xFFCCFBF1))
private var ExpenseTint by mutableStateOf(Color(0xFFFFEEF1))
private var SkyTint by mutableStateOf(Color(0xFFE0F2FE))
private var PeachTint by mutableStateOf(Color(0xFFFFF1E6))
private var PinkTint by mutableStateOf(Color(0xFFFFEFF6))
private var LavenderTint by mutableStateOf(Color(0xFFF0EDFF))
private var Teal by mutableStateOf(Color(0xFF06B6D4))
private var Orange by mutableStateOf(Color(0xFFE69A45))
private var Purple by mutableStateOf(Color(0xFF8A63D2))
private var Blue by mutableStateOf(Color(0xFF0284C7))
private var AppDarkTheme by mutableStateOf(false)
internal var AppBlueGlass by mutableStateOf(false)
private var AppGlassTheme by mutableStateOf("Blue Glass")
private var GlassSurface by mutableStateOf(Color(0xDFFFFFFF))
private var GlassBorder by mutableStateOf(Color(0xA6FFFFFF))
internal fun appGlassSurface(): Color = if (AppBlueGlass) GlassSurface else if (AppDarkTheme) Color(0xFF1B2430) else Color.White
internal fun appGlassBorder(): Color = if (!AppBlueGlass) GlassBorder else when (AppGlassTheme) {
    "Purple Glass" -> Color(0xD9FFFFFF)
    "Emerald Glass" -> Color(0xC9F3FFF8)
    "Rose Glass" -> Color(0xD9FFFFFF)
    "Amber Glass" -> Color(0xD9FFFCF0)
    "Midnight Glass" -> Color(0xD9E6E9FF)
    else -> GlassBorder
}
internal fun appPageBrush(): Brush = if (AppBlueGlass) when (AppGlassTheme) {
    "Purple Glass" -> Brush.linearGradient(listOf(Color(0xFFF1E7FF), Color(0xFFAA83F5), Color(0xFF6254D9), Color(0xFFE9DFFF)))
    "Blue Cyan Glass" -> Brush.linearGradient(listOf(Color(0xFFE0F7FF), Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFFDDF7FF)))
    "Blue Cyan Purple Glass" -> Brush.linearGradient(listOf(Color(0xFF071638), Color(0xFF0B2B67), Color(0xFF123C78), Color(0xFF24124F)))
    "Light Glass" -> Brush.linearGradient(listOf(Color(0xFFF8FBFF), Color(0xFFDCEBFF), Color(0xFFBDEBFF), Color(0xFFE9DFFF)))
    "Ocean" -> Brush.linearGradient(listOf(Color(0xFFE5FBFF), Color(0xFF9BE8F2), Color(0xFF38A8D5), Color(0xFFD9F5FF)))
    "Emerald Glass" -> Brush.linearGradient(listOf(Color(0xFFD8FFF0), Color(0xFF35C9A1), Color(0xFF087E9B), Color(0xFFDDFBF1)))
    "Rose Glass" -> Brush.linearGradient(listOf(Color(0xFFFFE0F0), Color(0xFFF58AB8), Color(0xFF9270E8), Color(0xFFFFEAF5)))
    "Amber Glass" -> Brush.linearGradient(listOf(Color(0xFFFFE9C7), Color(0xFFFFB56B), Color(0xFFEF7D79), Color(0xFFFFF1D8)))
    "Midnight Glass" -> Brush.linearGradient(listOf(Color(0xFFDDE5FF), Color(0xFF879BEE), Color(0xFF686ACD), Color(0xFFE5DEFF)))
    "Blue Glass" -> Brush.linearGradient(listOf(Color(0xFFE0F7FF), Color(0xFF38A3E5), Color(0xFF9333EA), Color(0xFFFFD7F0)))
    else -> Brush.linearGradient(listOf(Color(0xFFB8F2FF), Color(0xFF16B5F4), Color(0xFF4D73F5), Color(0xFF9C79F7), Color(0xFFE5F5FF)))
} else SolidColor(Page)
internal fun appGlassAccentBrush(): Brush = when (AppGlassTheme) {
    "Purple Glass" -> Brush.horizontalGradient(listOf(Color(0xFF7048E8), Color(0xFFB14EFF)))
    "Blue Cyan Glass" -> Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF06B6D4)))
    "Blue Cyan Purple Glass" -> Brush.horizontalGradient(listOf(Color(0xFF06D9F2), Color(0xFF267BFF), Color(0xFFB13CFF)))
    "Light Glass" -> Brush.horizontalGradient(listOf(Color(0xFF168BFF), Color(0xFF06C6D8), Color(0xFF9B59E8)))
    "Ocean" -> Brush.horizontalGradient(listOf(Color(0xFF06B6D4), Color(0xFF0284C7)))
    "Blue Glass" -> Brush.horizontalGradient(listOf(Color(0xFF168BFF), Color(0xFF8B5CF6), Color(0xFFEC4899)))
    "Emerald Glass" -> Brush.horizontalGradient(listOf(Color(0xFF00A982), Color(0xFF087E9B)))
    "Rose Glass" -> Brush.horizontalGradient(listOf(Color(0xFFEF4C9B), Color(0xFF9657E8)))
    "Amber Glass" -> Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFEA5B64)))
    "Midnight Glass" -> Brush.horizontalGradient(listOf(Color(0xFF3949AB), Color(0xFF8B5CF6)))
    else -> Brush.horizontalGradient(listOf(Color(0xFF06B6D4), Color(0xFF2563EB), Color(0xFF9333EA)))
}
internal fun appGlassCardShape(): RoundedCornerShape = RoundedCornerShape(when (AppGlassTheme) {
    "Purple Glass" -> 30.dp
    "Emerald Glass" -> 18.dp
    "Rose Glass" -> 32.dp
    "Amber Glass" -> 20.dp
    "Midnight Glass" -> 14.dp
    else -> 25.dp
})
internal fun appGlassControlShape(): RoundedCornerShape = RoundedCornerShape(when (AppGlassTheme) {
    "Purple Glass" -> 24.dp
    "Emerald Glass" -> 12.dp
    "Rose Glass" -> 28.dp
    "Amber Glass" -> 16.dp
    "Midnight Glass" -> 10.dp
    else -> 18.dp
})
internal fun appGlassCardElevation(): androidx.compose.ui.unit.Dp = when (AppGlassTheme) {
    "Purple Glass" -> 7.dp
    "Emerald Glass" -> 2.dp
    "Rose Glass" -> 8.dp
    "Amber Glass" -> 4.dp
    "Midnight Glass" -> 1.dp
    else -> 5.dp
}
private fun appCardSurface(original: Color): Color = if (AppBlueGlass) when (AppGlassTheme) {
    "Purple Glass" -> Color(0xE8FBF8FF)
    "Emerald Glass" -> Color(0xDDF5FFF9)
    "Rose Glass" -> Color(0xE8FFF7FB)
    "Amber Glass" -> Color(0xE8FFFCF4)
    "Midnight Glass" -> Color(0xDDEEF0FF)
    "Blue Cyan Purple Glass" -> Color(0xE8102450)
    "Light Glass" -> Color(0xEFFFFFFF)
    "Ocean" -> Color(0xE8F2FDFF)
    else -> Color(0xDDFBFEFF)
} else original
private fun parseThemeAccentHex(raw: String, fallback: Color = Color(0xFF9333EA)): Color =
    runCatching { Color(android.graphics.Color.parseColor(raw)) }.getOrDefault(fallback)
private var AppCompactLayout by mutableStateOf(false)
private var AppFontScale by mutableStateOf(1f)

private fun applyAppearance(
    theme: String,
    accent: String,
    layout: String,
    fontSize: String,
    systemDark: Boolean = false,
    customAccentHex: String = "#9333EA"
) {
    val glassThemes = setOf("Blue Glass", "Purple Glass", "Blue Cyan Glass", "Blue Cyan Purple Glass", "Light Glass", "Ocean", "Emerald Glass", "Rose Glass", "Amber Glass", "Midnight Glass")
    AppBlueGlass = theme in glassThemes
    AppGlassTheme = if (AppBlueGlass) theme else "Blue Glass"
    GlassSurface = if (AppBlueGlass) when (theme) {
        "Blue Cyan Purple Glass" -> Color(0xE8102450)
        "Light Glass" -> Color(0xEFFFFFFF)
        "Ocean" -> Color(0xE8F2FDFF)
        "Purple Glass" -> Color(0xE8FBF8FF)
        "Emerald Glass" -> Color(0xDDF5FFF9)
        "Rose Glass" -> Color(0xE8FFF7FB)
        "Amber Glass" -> Color(0xE8FFFCF4)
        "Midnight Glass" -> Color(0xDDEEF0FF)
        else -> Color(0xDFFFFFFF)
    } else if (theme == "Dark" || (theme == "System" && systemDark)) Color(0xFF1B2430) else Color.White
    GlassBorder = if (AppBlueGlass) when (theme) {
        "Blue Cyan Purple Glass" -> Color(0xA65ADFFF)
        "Emerald Glass" -> Color(0xC9F3FFF8)
        "Amber Glass" -> Color(0xD9FFFCF0)
        "Midnight Glass" -> Color(0xD9E6E9FF)
        else -> Color(0xD9FFFFFF)
    } else Color(0xFFE1E7F0)
    val accentColor = when {
        AppBlueGlass -> when (theme) {
            "Purple Glass" -> Color(0xFF7547D8)
            "Emerald Glass" -> Color(0xFF078A78)
            "Rose Glass" -> Color(0xFFD94691)
            "Amber Glass" -> Color(0xFFD97732)
            "Midnight Glass" -> Color(0xFF9D8CFF)
            "Blue Cyan Glass" -> Color(0xFF0284C7)
            "Blue Cyan Purple Glass" -> Color(0xFF267BFF)
            else -> Color(0xFF168BFF)
        }
        theme == "Custom Colors" -> parseThemeAccentHex(customAccentHex)
        else -> when (accent) {
        "Green" -> Color(0xFF07966F)
        "Blue" -> Color(0xFF0284C7)
        "Purple" -> Color(0xFF8B4DE8)
        "Orange" -> Color(0xFFF59E0B)
        "Pink" -> Color(0xFFF472B6)
        "Cyan" -> Color(0xFF06B6D4)
        else -> Color(0xFF1D4ED8)
        }
    }
    AppDarkTheme = theme == "Dark" || theme == "Blue Cyan Purple Glass" || (theme == "System" && systemDark)
    AppCompactLayout = layout == "Compact"
    AppFontScale = when (fontSize) { "Small" -> 0.90f; "Large" -> 1.12f; else -> 1f }
    Green = accentColor
    Mint = accentColor.copy(alpha = if (AppDarkTheme) 0.24f else 0.12f)
    IncomeTint = Mint
    LavenderTint = Mint
    Page = if (AppDarkTheme) Color(0xFF07132D) else if (AppBlueGlass) Color(0xFFEAF6FF) else Color(0xFFF7F7FB)
    Ink = if (AppDarkTheme) Color(0xFFF1F5F2) else Color(0xFF172554)
    Muted = if (AppDarkTheme) Color(0xFFB0BBD0) else Color(0xFF78849A)
}
private fun currencyFormatter(locale: Locale): NumberFormat =
    NumberFormat.getCurrencyInstance(locale).apply {
        // Hide unnecessary trailing decimal zeros while preserving real fractional values.
        minimumFractionDigits = 0
        maximumFractionDigits = 2
    }

private var Money by mutableStateOf(currencyFormatter(Locale("en", "IN")))
private fun applyCurrency(currency: String) {
    Money = when (currency) {
        "USD ($)" -> currencyFormatter(Locale.US)
        "EUR (€)" -> currencyFormatter(Locale.GERMANY)
        else -> currencyFormatter(Locale("en", "IN"))
    }
}
private val CategoryPalette = listOf(Color(0xFF356AE6), Color(0xFF159765), Color(0xFF8953D8), Color(0xFFD97732), Color(0xFFDB4765), Color(0xFF148D91), Color(0xFFB18A16), Color(0xFF477DAD), Color(0xFFAF5AB5), Color(0xFF567A35), Color(0xFFCF5A36), Color(0xFF5470C6))
private fun categoryColor(category: String): Color = when (category.trim().lowercase(Locale.ROOT)) {
    "salary", "payroll", "wages" -> Color(0xFF356AE6)
    "business", "business income", "freelance" -> Color(0xFF159765)
    "gift", "gifts" -> Color(0xFF8953D8)
    "bills", "bills & utilities", "utilities", "electricity", "rent" -> Color(0xFFD97732)
    "shopping", "clothing" -> Color(0xFFDB4765)
    "food", "food & groceries", "food & drink", "groceries" -> Color(0xFF148D91)
    "transport", "fuel", "travel" -> Color(0xFFB18A16)
    "health", "medical" -> Color(0xFF477DAD)
    "education" -> Color(0xFFAF5AB5)
    "loan repayment", "emi" -> Color(0xFFCF5A36)
    "other income", "income" -> Color(0xFF5470C6)
    "food/takeout", "food/dining out", "food/coffee" -> Color(0xFF148D91)
    "transport/taxi", "transport/fuel", "transport/public transit" -> Color(0xFFB18A16)
    "utilities/electricity", "utilities/phone", "utilities/internet", "utilities/water", "utilities/gas" -> Color(0xFFD97732)
    "healthcare" -> Color(0xFF477DAD)
    "leisure", "leisure/travel" -> Color(0xFF6C63C9)
    "bills/credit card" -> Color(0xFFE05A47)
    "bank transfer" -> Color(0xFF3B82A6)
    "own account transfer" -> Color(0xFF6B7A99)
    "person-to-person" -> Color(0xFF5E8C31)
    "insurance" -> Color(0xFF2F8F83)
    else -> CategoryPalette[(category.trim().lowercase(Locale.ROOT).hashCode() and 0x7fffffff) % CategoryPalette.size]
}
private fun categoryTint(category: String): Color = categoryColor(category).copy(alpha = 0.12f)

internal fun financeIconKeyForName(name: String): String {
    // Brand matches must run before broad category keywords (for example Google Play before "play"/entertainment).
    val value = name.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), " ").trim()
    val words = value.split(' ').filter { it.isNotBlank() }.toSet()
    fun hasToken(vararg candidates: String): Boolean = candidates.any { it in words }
    return when {
        listOf("cred", "cred app").any { value == it || value.startsWith("$it ") } -> "brand_cred"
        value.contains("own account") -> "transfer"
        value.contains("person to person") || hasToken("p2p") -> "person"
        value.contains("credit card") -> "card"
        listOf("google play", "play store").any { value.contains(it) } -> "brand_google_play"
        value == "amazon pay" || value.startsWith("amazon pay ") -> "brand_amazon_pay"
        value == "amazon" || value.startsWith("amazon ") -> "brand_amazon"
        listOf("apple pay").any { value.contains(it) } -> "brand_apple_pay"
        listOf("google pay", "gpay", "g pay").any { value == it || value.contains(it) } -> "brand_google_pay"
        listOf("paypal", "pay pal").any { value.contains(it) } -> "brand_paypal"
        listOf("phonepe", "phone pe").any { value.contains(it) } -> "brand_phonepe"
        listOf("paytm").any { value.contains(it) } -> "brand_paytm"
        listOf("swiggy").any { value.contains(it) } -> "brand_swiggy"
        listOf("zomato").any { value.contains(it) } -> "brand_zomato"
        listOf("netflix").any { value.contains(it) } -> "brand_netflix"
        listOf("spotify").any { value.contains(it) } -> "brand_spotify"
        listOf("uber").any { value == it || value.startsWith("uber ") } -> "brand_uber"
        listOf("ola").any { value == it || value.startsWith("ola ") } -> "brand_ola"
        listOf("flipkart").any { value.contains(it) } -> "brand_flipkart"
        listOf("myntra").any { value.contains(it) } -> "brand_myntra"
        listOf("hotstar", "jio cinema").any { value.contains(it) } -> "brand_streaming"
        (value.contains("pet care") || hasToken("pet", "pets", "vet", "animal")) -> "pets"
        listOf("restaurant", "food", "dining", "coffee", "cafe").any { value.contains(it) } -> "food"
        listOf("grocery", "groceries", "supermarket").any { value.contains(it) } -> "groceries"
        listOf("fuel", "petrol", "diesel", "gas station").any { value.contains(it) } -> "fuel"
        listOf("flight", "air travel", "airplane").any { value.contains(it) } -> "flight"
        listOf("hotel", "stay", "accommodation").any { value.contains(it) } -> "hotel"
        (value.contains("public transit") || value.contains("transport") || hasToken("bus", "train", "metro", "taxi", "cab", "car", "bike", "vehicle")) -> "transport"
        listOf("health", "medical", "medicine", "hospital", "doctor", "pharmacy").any { value.contains(it) } -> "health"
        listOf("education", "school", "college", "course", "tuition", "books").any { value.contains(it) } -> "education"
        listOf("travel", "trip", "vacation").any { value.contains(it) } -> "travel"
        listOf("home", "household", "rent", "furniture").any { value.contains(it) } -> "home"
        listOf("salary", "income", "payroll", "wages", "freelance").any { value.contains(it) } -> "income"
        listOf("bill", "utility", "electricity", "water", "internet", "phone").any { value.contains(it) } -> "bills"
        listOf("shopping", "clothing", "online", "mall", "supplies").any { value.contains(it) } -> "shopping"
        listOf("credit", "debit", "card").any { value.contains(it) } -> "card"
        listOf("cash").any { value.contains(it) } -> "cash"
        listOf("upi", "wallet", "payment").any { value.contains(it) } -> "payments"
        listOf("bank", "loan", "emi", "repayment").any { value.contains(it) } -> "bank"
        listOf("work", "business", "office").any { value.contains(it) } -> "work"
        listOf("subscription", "membership").any { value.contains(it) } -> "subscription"
        listOf("gift", "donation").any { value.contains(it) } -> "gift"
        listOf("fitness", "gym", "sport").any { value.contains(it) } -> "fitness"
        listOf("movie", "music", "entertainment", "game", "leisure").any { value.contains(it) } -> "entertainment"
        else -> "app"
    }
}

private fun financeIcon(key: String): ImageVector = when (key) {
    "food", "brand_swiggy", "brand_zomato" -> Icons.Default.Restaurant
    "groceries", "shopping", "brand_amazon", "brand_amazon_pay", "brand_flipkart", "brand_myntra" -> Icons.Default.ShoppingCart
    "fuel" -> Icons.Default.LocalGasStation
    "transport", "brand_uber", "brand_ola" -> Icons.Default.DirectionsCar
    "health" -> Icons.Default.LocalHospital
    "education" -> Icons.Default.School
    "flight" -> Icons.Default.Flight
    "hotel" -> Icons.Default.Hotel
    "travel" -> Icons.Default.Luggage
    "home" -> Icons.Default.Home
    "income" -> Icons.Default.Payments
    "bills" -> Icons.Default.Receipt
    "card", "brand_cred" -> Icons.Default.CreditCard
    "cash" -> Icons.Default.AccountBalanceWallet
    "payments", "brand_google_pay", "brand_phonepe", "brand_paytm" -> Icons.Default.Payments
    "brand_apple_pay" -> Icons.Default.PhoneIphone
    "brand_paypal" -> Icons.Default.AccountBalanceWallet
    "brand_google_play" -> Icons.Default.PlayCircle
    "brand_netflix", "brand_streaming" -> Icons.Default.Movie
    "brand_spotify" -> Icons.Default.MusicNote
    "bank" -> Icons.Default.AccountBalance
    "work" -> Icons.Default.Work
    "subscription" -> Icons.Default.Subscriptions
    "gift" -> Icons.Default.CardGiftcard
    "fitness" -> Icons.Default.FitnessCenter
    "pets" -> Icons.Default.Pets
    "transfer" -> Icons.Default.SwapHoriz
    "person" -> Icons.Default.Person
    "entertainment" -> Icons.Default.Movie
    else -> Icons.Default.Apps
}

@Composable
private fun FinanceIconDisplay(key: String, tint: Color, modifier: Modifier = Modifier) {
    // Bundled vector brand assets render offline and are shared by management and transaction forms.
    val brandDrawable = when (key) {
        "brand_cred" -> R.drawable.brand_cred
        "brand_amazon" -> R.drawable.brand_amazon
        "brand_amazon_pay" -> R.drawable.brand_amazonpay
        "brand_myntra" -> R.drawable.brand_myntra
        "brand_flipkart" -> R.drawable.brand_flipkart
        "brand_google_play" -> R.drawable.brand_googleplay
        "brand_apple_pay" -> R.drawable.brand_applepay
        "brand_google_pay" -> R.drawable.brand_googlepay
        "brand_paypal" -> R.drawable.brand_paypal
        "brand_phonepe" -> R.drawable.brand_phonepe
        "brand_paytm" -> R.drawable.brand_paytm
        "brand_swiggy" -> R.drawable.brand_swiggy
        "brand_zomato" -> R.drawable.brand_zomato
        "brand_netflix" -> R.drawable.brand_netflix
        "brand_spotify" -> R.drawable.brand_spotify
        "brand_uber" -> R.drawable.brand_uber
        "brand_ola" -> R.drawable.brand_ola
        else -> null
    }
    if (brandDrawable != null) {
        Image(
            painter = painterResource(id = brandDrawable),
            contentDescription = key.removePrefix("brand_").replace('_', ' '),
            modifier = modifier
        )
    } else {
        Icon(financeIcon(key), null, tint = tint, modifier = modifier)
    }
}

private val FINANCE_ITEM_COLORS = listOf(Color(0xFF7048E8), Color(0xFFEF476F), Color(0xFFF28C28), Color(0xFFE9B824), Color(0xFF26A69A), Color(0xFF20B9C6), Color(0xFF2785E8))
private fun savedFinanceColor(context: Context, type: String, name: String): Color {
    val key = "${type}_color_index_${name.trim().lowercase(Locale.ROOT)}"
    val index = context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE).getInt(key, -1)
    return FINANCE_ITEM_COLORS.getOrNull(index) ?: if (type == "category") categoryColor(name) else Color(0xFF8953D8)
}
private val FINANCE_ICON_OPTIONS = listOf(
    "food", "groceries", "fuel", "transport", "health", "education",
    "travel", "home", "income", "bills", "shopping", "card", "cash",
    "payments", "bank", "work", "subscription", "gift", "fitness",
    "pets", "entertainment", "app", "flight", "hotel",
    "brand_cred", "brand_google_play", "brand_amazon", "brand_amazon_pay", "brand_apple_pay",
    "brand_google_pay", "brand_paypal", "brand_phonepe", "brand_paytm",
    "brand_swiggy", "brand_zomato", "brand_netflix", "brand_spotify",
    "brand_uber", "brand_ola", "brand_flipkart", "brand_myntra", "brand_streaming"
)
private fun financeIconLabel(key: String): String = when (key) {
    "brand_cred" -> "CRED"
    "brand_google_play" -> "Google Play"
    "brand_amazon" -> "Amazon"
    "brand_amazon_pay" -> "Amazon Pay"
    "brand_apple_pay" -> "Apple Pay"
    "brand_google_pay" -> "Google Pay"
    "brand_paypal" -> "PayPal"
    "brand_phonepe" -> "PhonePe"
    "brand_paytm" -> "Paytm"
    "brand_swiggy" -> "Swiggy"
    "brand_zomato" -> "Zomato"
    "brand_netflix" -> "Netflix"
    "brand_spotify" -> "Spotify"
    "brand_uber" -> "Uber"
    "brand_ola" -> "Ola"
    "brand_flipkart" -> "Flipkart"
    "brand_myntra" -> "Myntra"
    "brand_streaming" -> "Streaming"
    else -> key.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

private fun savedFinanceIconKey(context: Context, type: String, name: String): String {
    val key = "${type}_icon_${name.trim().lowercase(Locale.ROOT)}"
    return context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
        .getString(key, null) ?: financeIconKeyForName(name)
}

@Composable
private fun FinanceIconPicker(selectedKey: String, onSelect: (String) -> Unit, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var draftSelectedKey by remember(selectedKey) { mutableStateOf(selectedKey) }
    var selectedGroup by remember { mutableStateOf("All") }
    val groups = listOf("All", "Food", "Travel", "Shopping", "Health", "Other")
    fun belongsToGroup(key: String): String = when (key) {
        "food", "groceries", "brand_swiggy", "brand_zomato" -> "Food"
        "travel", "transport", "fuel", "flight", "hotel", "brand_uber", "brand_ola" -> "Travel"
        "shopping", "card", "cash", "payments", "brand_cred", "brand_google_play", "brand_amazon", "brand_amazon_pay", "brand_apple_pay", "brand_google_pay", "brand_paypal", "brand_phonepe", "brand_paytm", "brand_flipkart", "brand_myntra" -> "Shopping"
        "health", "fitness", "pets" -> "Health"
        else -> "Other"
    }
    val visibleIcons = FINANCE_ICON_OPTIONS.filter {
        (financeIconLabel(it).contains(query.trim(), ignoreCase = true) ||
            it.contains(query.trim().replace(' ', '_'), ignoreCase = true)) &&
            (selectedGroup == "All" || belongsToGroup(it) == selectedGroup)
    }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            shape = RoundedCornerShape(26.dp),
            color = if (AppDarkTheme) Color(0xFF1B2230) else Color(0xFFFCFBFF)
        ) {
            Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.Default.ArrowBack, "Back", tint = Ink) }
                    Text("Select Category Icon", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Close", tint = Muted) }
                }
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                    singleLine = true, placeholder = { Text("Search icons...") },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = Color(0xFF5948F5)) },
                    shape = RoundedCornerShape(16.dp)
                )
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    groups.forEach { group ->
                        FilterChip(
                            selected = selectedGroup == group,
                            onClick = { selectedGroup = group },
                            label = { Text(group) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF5948F5),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    visibleIcons.chunked(4).forEach { rowKeys ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowKeys.forEach { key ->
                                val selected = draftSelectedKey == key
                                Column(
                                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                                        .background(if (selected) Color(0xFFECEAFF) else if (AppDarkTheme) Color(0xFF252E3D) else Color(0xFFF3F4FA))
                                        .border(if (selected) 2.dp else 1.dp, if (selected) Color(0xFF5948F5) else Color(0xFFE6E8F0), RoundedCornerShape(16.dp))
                                        .clickable { draftSelectedKey = key }.padding(vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(categoryColor(key).copy(alpha = .13f)), contentAlignment = Alignment.Center) {
                                        FinanceIconDisplay(key, categoryColor(key), Modifier.size(25.dp))
                                    }
                                    Text(financeIconLabel(key), color = Ink, fontSize = 10.sp, maxLines = 1)
                                }
                            }
                            repeat(4 - rowKeys.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    if (visibleIcons.isEmpty()) Text("No matching icons", color = Muted, fontSize = 12.sp)
                }
                Button(
                    onClick = { onSelect(draftSelectedKey) }, modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1677EA))
                ) { Text("Done", fontWeight = FontWeight.Bold) }
            }
        }
    }
}


private fun nextLoanScheduledDueDate(
    context: Context,
    loan: Loan,
    today: java.time.LocalDate = java.time.LocalDate.now()
): java.time.LocalDate? {
    val prefs = context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
    val importedDates = runCatching {
        val raw = prefs.getString("bank_schedule_${loan.lender}", null)
        if (raw.isNullOrBlank()) emptyList() else {
            val rows = JSONArray(raw)
            (0 until rows.length()).map { rows.getJSONObject(it).getString("date") }
        }
    }.getOrDefault(emptyList())

    val installmentDates = if (importedDates.isNotEmpty()) {
        importedDates
    } else {
        val firstDate = parseScheduleDate(loan.due)
            ?: runCatching { loan.startDate.takeIf { it.isNotBlank() }?.let { java.time.LocalDate.parse(it.take(10)) } }.getOrNull()
            ?: nextLoanDueDate(loan.due, today)
        val count = if (loan.totalPayments > 0L) loan.totalPayments.coerceIn(1L, 600L).toInt() else 60
        (0 until count).mapNotNull { index ->
            firstDate?.plusMonths(index.toLong())?.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH))
        }
    }

    return installmentDates.mapIndexedNotNull { index, originalLabel ->
        val displayLabel = prefs.getString("emi_rescheduled_${loan.lender}_${originalLabel}", originalLabel) ?: originalLabel
        val installmentDate = parseScheduleDate(displayLabel)
        val explicitlyPaid = prefs.getString("emi_status_${loan.lender}_${originalLabel}", null) == "Paid"
        val countedAsPaid = index < loan.paymentsMade && (installmentDate == null || !installmentDate.isAfter(today))
        if (!explicitlyPaid && !countedAsPaid) installmentDate else null
    }.firstOrNull()
}

private fun loanAccent(lender: String): Color = when {
    lender.contains("yes bank", true) -> Color(0xFFEF4444)
    lender.contains("fibe", true) -> Color(0xFFFF7A00)
    lender.contains("kreditbee", true) -> Color(0xFF8953E9)
    lender.contains("hdfc", true) -> Color(0xFF00A86B)
    lender.contains("icici", true) -> Color(0xFFB84DDB)
    lender.contains("axis", true) -> Color(0xFF0891B2)
    else -> CategoryPalette[(lender.trim().lowercase(Locale.ROOT).hashCode() and 0x7fffffff) % CategoryPalette.size]
}
private fun loanTint(lender: String): Color = loanAccent(lender).copy(alpha = if (AppDarkTheme) 0.22f else 0.12f)


internal data class Transaction(val title: String, val category: String, val date: String, val amount: Long, val income: Boolean, val source: String = "", val notificationKey: String = "", val captureStatus: String = "", val paymentMethod: String = "Not set", val notes: String = "", val tag: String = "", val loanLender: String = "", val emiInstallmentDate: String = "", val transactionKind: String = "", val loanPrincipalReduction: Long = 0L, val loanInterestPortion: Long = 0L, val loanPaymentCounted: Boolean = false, val loanAllocationRecorded: Boolean = false, val loanReceiptPrincipalAdded: Long = 0L, val categoryOrigin: String = CategoryOrigin.UNKNOWN, val loanId: String = "", val payeeName: String = "", val payeeContact: String = "", val payeeUpiId: String = "")
private data class Loan(val lender: String, val balance: Long, val emi: Long, val due: String, val annualRate: Double = 0.0, val originalPrincipal: Long = balance, val paymentsMade: Long = 0L, val totalPayments: Long = 0L, val borrowerName: String = "", val agreementNumber: String = "", val loanNumber: String = "", val startDate: String = "", val id: String = java.util.UUID.randomUUID().toString())

private data class EmiQuickAction(val lender: String, val originalDate: String, val amount: Long, val status: String)
@Composable
private fun EmiQuickActionRow(
    icon: ImageVector, title: String, subtitle: String, rowTint: Color, iconColor: Color,
    darkTheme: Boolean, textColor: Color, mutedColor: Color, onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (darkTheme) rowTint.copy(alpha = .16f) else rowTint.copy(alpha = .55f))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(iconColor.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = iconColor, modifier = Modifier.size(21.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = mutedColor, fontSize = 11.sp)
        }
        Icon(Icons.Default.ChevronRight, null, tint = mutedColor, modifier = Modifier.size(19.dp))
    }
}


private object AppLockRuntime {
    var isLocked by mutableStateOf(false)
    fun isConfigured(context: Context): Boolean = context
        .getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
        .getBoolean("app_lock_enabled", false)
    fun lockIfEnabled(context: Context) { if (isConfigured(context)) isLocked = true }
}

private fun scheduleAutomaticBackup(context: Context, updateExisting: Boolean = false): String {
    val prefs = context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
    val workManager = androidx.work.WorkManager.getInstance(context)
    workManager.cancelUniqueWork("moneylog_drive_backup_daily")
    val workName = "moneylog_automatic_backup"
    if (!prefs.getBoolean("automatic_backup_enabled", false)) {
        workManager.cancelUniqueWork(workName)
        return "Automatic backup is off."
    }
    val destination = prefs.getString("automatic_backup_destination", "device") ?: "device"
    val connected = when (destination) {
        "drive" -> !prefs.getString("drive_backup_tree_uri", null).isNullOrBlank()
        "onedrive" -> OneDriveAuth.hasRefreshToken(context) && BuildConfig.MICROSOFT_CLIENT_ID.isNotBlank()
        else -> !prefs.getString("device_backup_tree_uri", null).isNullOrBlank()
    }
    if (!connected) {
        workManager.cancelUniqueWork(workName)
        return when (destination) {
            "drive" -> "Connect a Google Drive folder to start automatic backup."
            "onedrive" -> "Connect OneDrive to start automatic backup."
            else -> "Choose a device backup folder to start automatic backup."
        }
    }
    val frequency = prefs.getString("automatic_backup_frequency", "daily") ?: "daily"
    val interval = when (frequency) { "weekly" -> 7L; "monthly" -> 30L; else -> 1L }
    val workerClass = if (destination == "onedrive") OneDriveBackupWorker::class.java else GoogleDriveBackupWorker::class.java
    val request = androidx.work.PeriodicWorkRequest.Builder(workerClass, interval, java.util.concurrent.TimeUnit.DAYS).build()
    val policy = if (updateExisting) androidx.work.ExistingPeriodicWorkPolicy.UPDATE else androidx.work.ExistingPeriodicWorkPolicy.KEEP
    workManager.enqueueUniquePeriodicWork(workName, policy, request)
    val destinationLabel = when (destination) {
        "drive" -> "Google Drive"
        "onedrive" -> "OneDrive"
        else -> "private device storage"
    }
    return "Automatic backup scheduled ${frequency} to $destinationLabel."
}

class MainActivity : FragmentActivity() {
    var pendingSharedPaymentText by mutableStateOf<String?>(null)
        private set
    var pendingSharedPaymentUri by mutableStateOf<Uri?>(null)
        private set

    fun consumePendingSharedPaymentText(): String? {
        val shared = pendingSharedPaymentText
        pendingSharedPaymentText = null
        return shared
    }

    fun consumePendingSharedPaymentUri(): Uri? {
        val shared = pendingSharedPaymentUri
        pendingSharedPaymentUri = null
        return shared
    }

    private fun sharedPaymentText(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        return intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.takeIf { it.isNotBlank() }
    }

    private fun sharedPaymentUri(intent: Intent?): Uri? {
        if (intent?.action != Intent.ACTION_SEND && intent?.action != Intent.ACTION_SEND_MULTIPLE) return null
        intent.clipData?.let { clip ->
            for (index in 0 until clip.itemCount) {
                clip.getItemAt(index).uri?.let { return it }
            }
        }
        if (intent.action == Intent.ACTION_SEND_MULTIPLE) {
            val multiple = if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
            }
            multiple?.firstOrNull()?.let { return it }
        }
        return if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
        }
    }
    fun authenticateDevice() {
        if (!AppLockRuntime.isLocked) return
        val biometricManager = BiometricManager.from(this)
        val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
        if (!keyguard.isDeviceSecure) {
            getSharedPreferences("open_finance_data", Context.MODE_PRIVATE).edit().putBoolean("app_lock_enabled", false).apply()
            AppLockRuntime.isLocked = false
            return
        }
        if (Build.VERSION.SDK_INT >= 30) {
            val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
            if (biometricManager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
                launchDeviceCredentialFallback()
                return
            }
            val info = BiometricPrompt.PromptInfo.Builder().setTitle("Unlock MoneyLog")
                .setSubtitle("Verify with biometrics or your device screen lock")
                .setAllowedAuthenticators(authenticators).build()
            showBiometricPrompt(info)
        } else {
            if (!keyguard.isDeviceSecure) return
            val info = BiometricPrompt.PromptInfo.Builder().setTitle("Unlock MoneyLog")
                .setSubtitle("Verify your identity").setNegativeButtonText("Use device PIN / pattern / password")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK).build()
            if (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS) showBiometricPrompt(info)
            else launchDeviceCredentialFallback()
        }
    }

    private fun showBiometricPrompt(info: BiometricPrompt.PromptInfo) {
        val prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { AppLockRuntime.isLocked = false }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON || errorCode == BiometricPrompt.ERROR_NO_BIOMETRICS || errorCode == BiometricPrompt.ERROR_HW_NOT_PRESENT || errorCode == BiometricPrompt.ERROR_LOCKOUT || errorCode == BiometricPrompt.ERROR_LOCKOUT_PERMANENT) launchDeviceCredentialFallback()
            }
        })
        prompt.authenticate(info)
    }

    private fun launchDeviceCredentialFallback() {
        val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
        keyguard.createConfirmDeviceCredentialIntent("Unlock MoneyLog", "Confirm your device PIN, pattern or password")?.let {
            startActivityForResult(it, 4411)
        }
    }

    @Deprecated("Deprecated in Android API; retained for device-credential fallback compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 4411 && resultCode == android.app.Activity.RESULT_OK) AppLockRuntime.isLocked = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingSharedPaymentText = sharedPaymentText(intent)
        pendingSharedPaymentUri = if (pendingSharedPaymentText == null) sharedPaymentUri(intent) else null
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 9001)
        }
        listOf(1005, 1008, 1010).forEach { EmiReminderReceiver.cancelReminder(this, it) }
        val lockPrefs = getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
        val deviceKeyguard = getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
        if (lockPrefs.getBoolean("app_lock_enabled", false)) {
            val migration = lockPrefs.edit().remove("app_lock_pin_hash").remove("app_lock_pin_salt")
            if (!deviceKeyguard.isDeviceSecure) migration.putBoolean("app_lock_enabled", false)
            migration.apply()
        }
        AppLockRuntime.isLocked = AppLockRuntime.isConfigured(this)
        setContent { FinanceApp() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingSharedPaymentText = sharedPaymentText(intent)
        pendingSharedPaymentUri = if (pendingSharedPaymentText == null) sharedPaymentUri(intent) else null
    }

    override fun onStop() {
        super.onStop()
        AppLockRuntime.lockIfEnabled(this)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FinanceApp() {
    val appearanceContext = LocalContext.current
    val appearancePreferences = remember { appearanceContext.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE) }
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    LaunchedEffect(Unit) {
        applyAppearance(
            appearancePreferences.getString("appearance_theme", "Light") ?: "Light",
            appearancePreferences.getString("appearance_accent", "Blue") ?: "Blue",
            appearancePreferences.getString("appearance_layout", "Comfortable") ?: "Comfortable",
            appearancePreferences.getString("appearance_font_size", "Medium") ?: "Medium",
            systemDark,
            appearancePreferences.getString("appearance_custom_accent", "#9333EA") ?: "#9333EA"
        )
        applyCurrency(appearancePreferences.getString("appearance_currency", "INR (₹)") ?: "INR (₹)")
    }
    var tab by remember { mutableStateOf("Home") }
    var selectedOverviewMonth by remember { mutableStateOf(YearMonth.now()) }
    var showAdd by remember { mutableStateOf(false) }
    var showAddAsIncome by remember { mutableStateOf(false) }
    var categoryRefreshToken by remember { mutableIntStateOf(0) }
    var settingsRevision by remember { mutableIntStateOf(0) }
    var transactionForActions by remember { mutableStateOf<Transaction?>(null) }
    var transactionToEdit by remember { mutableStateOf<Transaction?>(null) }
    var transactionTips by remember { mutableStateOf<Transaction?>(null) }
    var transactionNoteEditor by remember { mutableStateOf<Transaction?>(null) }
    var transactionTagEditor by remember { mutableStateOf<Transaction?>(null) }
    var loanForActions by remember { mutableStateOf<Loan?>(null) }
    var loanPendingDelete by remember { mutableStateOf<Loan?>(null) }
    var loanToEdit by remember { mutableStateOf<Loan?>(null) }
    var emiQuickAction by remember { mutableStateOf<EmiQuickAction?>(null) }
    var emiAmountEdit by remember { mutableStateOf<EmiQuickAction?>(null) }
    var emiAmountText by remember { mutableStateOf("") }
    var emiRescheduleDate by remember { mutableStateOf("") }
    var showEmiReschedule by remember { mutableStateOf<EmiQuickAction?>(null) }
    val context = LocalContext.current
    val hostActivity = context as? MainActivity
    val financeScope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        if (context.checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) {
            SmsHourlySyncWorker.schedule(context)
        }
        SalaryAutoWorker.schedule(context)
        SalaryAutoWorker.runNow(context)
        CreditCardReminderScheduler.schedule(context)
    }
    LaunchedEffect(Unit) {
        androidx.work.WorkManager.getInstance(context).cancelUniqueWork("moneylog_drive_backup_daily")
    }
    val drivePrefs = remember { context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE) }
    var driveStatus by remember { mutableStateOf(drivePrefs.getString("drive_backup_status", "No cloud backup connected yet.") ?: "No cloud backup connected yet.") }
    var oneDriveConnected by remember { mutableStateOf(OneDriveAuth.hasRefreshToken(context)) }
    var oneDriveDeviceCode by remember { mutableStateOf<OneDriveDeviceCode?>(null) }
    var oneDriveBackupItems by remember { mutableStateOf<List<OneDriveBackupItem>>(emptyList()) }
    var isLoadingOneDriveBackups by remember { mutableStateOf(false) }
    val driveFolderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
            drivePrefs.edit().putString("drive_backup_tree_uri", uri.toString()).apply()
            val scheduleMessage = scheduleAutomaticBackup(context, updateExisting = true)
            driveStatus = "Google Drive folder connected. $scheduleMessage"
            drivePrefs.edit().putString("drive_backup_status", driveStatus).apply()
        }.onFailure { error -> driveStatus = "Could not connect folder: " + (error.message ?: "permission error") }
    }
    val deviceFolderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
            drivePrefs.edit().putString("device_backup_tree_uri", uri.toString()).apply()
            val scheduleMessage = scheduleAutomaticBackup(context, updateExisting = true)
            driveStatus = "Device backup folder connected. $scheduleMessage"
            drivePrefs.edit().putString("drive_backup_status", driveStatus).apply()
        }.onFailure { error -> driveStatus = "Could not connect device folder: " + (error.message ?: "permission error") }
    }
    // Open the actual Google Drive app first so users can sign in there. When they
    // return to MoneyLog, continue with Android's folder picker to grant folder access.
    val driveAppLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        driveFolderPicker.launch(null)
    }
    fun openGoogleDriveForConnection() {
        val driveIntent = context.packageManager.getLaunchIntentForPackage("com.google.android.apps.docs")
        if (driveIntent != null) {
            driveStatus = "Google Drive opened. Sign in if prompted, then return here to choose a backup folder."
            driveAppLauncher.launch(driveIntent)
        } else {
            driveStatus = "Google Drive app is not installed. Choose a cloud folder using the available document picker."
            driveFolderPicker.launch(null)
        }
    }
    fun beginOneDriveConnection() {
        if (BuildConfig.MICROSOFT_CLIENT_ID.isBlank()) {
            driveStatus = "OneDrive sign-in is ready, but this build still needs the Microsoft application Client ID."
            return
        }
        financeScope.launch {
            try {
                val code = withContext(kotlinx.coroutines.Dispatchers.IO) {
                    OneDriveAuth.requestDeviceCode(BuildConfig.MICROSOFT_CLIENT_ID)
                }
                oneDriveDeviceCode = code
                driveStatus = "Enter the displayed code on Microsoft's sign-in page to connect OneDrive."
            } catch (error: Exception) {
                driveStatus = "Could not start OneDrive sign-in: " + (error.message ?: "unknown error")
            }
        }
    }
    LaunchedEffect(oneDriveDeviceCode) {
        val pending = oneDriveDeviceCode ?: return@LaunchedEffect
        var interval = pending.intervalSeconds.coerceAtLeast(5L)
        val expiresAt = System.currentTimeMillis() + pending.expiresInSeconds * 1000L
        while (System.currentTimeMillis() < expiresAt && oneDriveDeviceCode?.deviceCode == pending.deviceCode) {
            kotlinx.coroutines.delay(interval * 1000L)
            try {
                val token = withContext(kotlinx.coroutines.Dispatchers.IO) {
                    OneDriveAuth.pollForToken(BuildConfig.MICROSOFT_CLIENT_ID, pending.deviceCode)
                }
                if (token != null) {
                    withContext(kotlinx.coroutines.Dispatchers.IO) {
                        OneDriveAuth.saveRefreshToken(context, token.refreshToken)
                    }
                    oneDriveConnected = true
                    oneDriveDeviceCode = null
                    driveStatus = "OneDrive connected. Your backup folder will be created automatically."
                    drivePrefs.edit().putString("drive_backup_status", driveStatus).apply()
                    scheduleAutomaticBackup(context, updateExisting = true)
                    return@LaunchedEffect
                }
            } catch (error: Exception) {
                if (error.message == "slow_down") {
                    interval += 5L
                } else {
                    oneDriveDeviceCode = null
                    driveStatus = "OneDrive sign-in failed: " + (error.message ?: "unknown error")
                    return@LaunchedEffect
                }
            }
        }
        if (oneDriveDeviceCode?.deviceCode == pending.deviceCode) {
            oneDriveDeviceCode = null
            driveStatus = "The Microsoft sign-in code expired. Please connect OneDrive again."
        }
    }
    var transactions by remember {
        mutableStateOf(loadTransactions(context) ?: emptyList())
    }
    fun processSharedReceipt(candidate: Transaction) {
        val matches = ReceiptTransactionMatcher.findSmsMatch(candidate, transactions)
        when (matches.size) {
            1 -> {
                val index = matches.single()
                val updated = transactions.toMutableList()
                updated[index] = ReceiptTransactionMatcher.enrich(updated[index], candidate)
                transactions = updated
                saveTransactions(context, transactions)
                importedPreview = emptyList()
                importMessage = "Receipt details updated the existing SMS transaction. No duplicate was created."
                tab = "Transactions"
            }
            0 -> {
                if (transactions.any { it.notificationKey == candidate.notificationKey }) {
                    importedPreview = emptyList()
                    importMessage = "This receipt was already imported. No duplicate was created."
                } else {
                    transactions = listOf(candidate) + transactions
                    saveTransactions(context, transactions)
                    importedPreview = emptyList()
                    importMessage = "Receipt saved automatically. MoneyLog will keep this receipt as the transaction record."
                }
                tab = "Transactions"
            }
            else -> {
                importedPreview = listOf(candidate)
                importMessage = "More than one SMS transaction could match this receipt. Please check the match before updating anything."
                tab = "Import transactions"
            }
        }
    }
    DisposableEffect(context) {
        val smsImportReceiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                transactions = loadTransactions(context) ?: transactions
            }
        }
        ContextCompat.registerReceiver(
            context,
            smsImportReceiver,
            IntentFilter(SmsAutoImportReceiver.ACTION_IMPORTED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { runCatching { context.unregisterReceiver(smsImportReceiver) } }
    }
    var moneyNotes by remember { mutableStateOf(loadMoneyNotes(context)) }
    LaunchedEffect(moneyNotes) { saveMoneyNotes(context, moneyNotes) }
    var selectedLoan by remember { mutableStateOf<Loan?>(null) }
    var importMessage by remember { mutableStateOf("") }
    var recategorizeProposals by remember { mutableStateOf<List<RecategorizeProposal>?>(null) }
    var importedPreview by remember { mutableStateOf<List<Transaction>>(emptyList()) }
    val receiptImportScope = rememberCoroutineScope()
    LaunchedEffect(hostActivity?.pendingSharedPaymentText) {
        val sharedText = hostActivity?.consumePendingSharedPaymentText() ?: return@LaunchedEffect
        val candidate = UpiShareParser.parse(sharedText)
        if (candidate == null) {
            importedPreview = emptyList()
            importMessage = "MoneyLog received the shared payment, but could not find a valid amount. No transaction was saved."
        } else {
            processSharedReceipt(candidate)
        }
    }
    LaunchedEffect(hostActivity?.pendingSharedPaymentUri) {
        val sharedUri = hostActivity?.consumePendingSharedPaymentUri() ?: return@LaunchedEffect
        val extractedText = runCatching { UpiReceiptTextExtractor.extract(context, sharedUri) }
        val candidate = extractedText.getOrNull()?.let { UpiShareParser.parse(it) }
        if (candidate == null) {
            importedPreview = emptyList()
            importMessage = extractedText.exceptionOrNull()?.message
                ?: "MoneyLog could not find a payment amount in this receipt. No transaction was saved."
        } else {
            processSharedReceipt(candidate)
        }
    }
    val csvPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val csvText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Could not read the selected file.")
                val parsed = parseTransactionCsv(csvText)
                val existingKeys = transactions.map { transactionKey(it) }.toSet()
                val unique = parsed.distinctBy { transactionKey(it) }
                    .filterNot { transactionKey(it) in existingKeys }
                importedPreview = unique
                importMessage = "Found ${parsed.size} valid row(s). ${parsed.size - unique.size} duplicate row(s) will be skipped."
            }.onFailure {
                importedPreview = emptyList()
                importMessage = it.message ?: "Could not import this CSV file."
            }
        }
    }
    val receiptPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) receiptImportScope.launch {
            val extractedText = runCatching { UpiReceiptTextExtractor.extract(context, uri) }
            val candidate = extractedText.getOrNull()?.let { UpiShareParser.parse(it) }
            if (candidate == null) {
                importedPreview = emptyList()
                importMessage = extractedText.exceptionOrNull()?.message
                    ?: "No payment amount could be detected in this receipt. No transaction was saved."
            } else {
                processSharedReceipt(candidate)
            }
        }
    }
    fun scanBankSms() {
        runCatching { readRecentBankSms(context) }
            .onSuccess { parsed ->
                val existingKeys = transactions.map { transactionKey(it) }.toMutableSet()
                val deletedSmsKeys = context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
                    .getStringSet("sms_deleted_transaction_keys", emptySet()).orEmpty()
                val unique = parsed.distinctBy { transactionKey(it) }
                    .filterNot { it.notificationKey in deletedSmsKeys }
                    .filter { existingKeys.add(transactionKey(it)) }
                if (unique.isNotEmpty()) {
                    transactions = TransactionCategoryLearning.apply(context, unique) + transactions
                    saveTransactions(context, transactions)
                }
                importedPreview = emptyList()
                SmsHourlySyncWorker.schedule(context)
                importMessage = if (unique.isEmpty()) {
                    "SMS sync is enabled. No new eligible bank transactions were found."
                } else {
                    "Added " + unique.size + " bank transaction(s) directly to MoneyLog. Hourly SMS sync is enabled."
                }
            }.onFailure {
                importedPreview = emptyList()
                importMessage = it.message ?: "Could not read SMS messages."
            }
    }
    val smsPermissionsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants[Manifest.permission.READ_SMS] == true) scanBankSms()
        if (grants[Manifest.permission.RECEIVE_SMS] != true) {
            importMessage = "Incoming SMS permission was not granted. Existing inbox messages can still be scanned, but new SMS alerts will not be captured immediately."
        }
    }
    var loans by remember {
        mutableStateOf(loadLoans(context) ?: emptyList())
    }

    // Update the stack in the same event as navigation. LaunchedEffect-based
    // history can lag behind a fast Back press and send the user to Home.
    var tabHistory by remember { mutableStateOf(listOf("Home")) }
    fun navigateTo(destination: String) {
        if (tab != destination) {
            tabHistory = tabHistory + destination
            tab = destination
        }
    }
    fun replaceCurrentScreen(destination: String) {
        tabHistory = tabHistory.dropLast(1).ifEmpty { listOf("Home") } + destination
        tab = destination
    }
    fun navigateBack() {
        if (tab != "Home") {
            val leavingLoanDetails = tab == "Loan details"
            tabHistory = tabHistory.dropLast(1).ifEmpty { listOf("Home") }
            tab = tabHistory.last()
            if (leavingLoanDetails) selectedLoan = null
        }
    }
    BackHandler(
        enabled = tab != "Home" || showAdd || showAddAsIncome || transactionForActions != null ||
            transactionToEdit != null || transactionTips != null || transactionNoteEditor != null || transactionTagEditor != null ||
            loanForActions != null || loanToEdit != null || emiAmountEdit != null || showEmiReschedule != null || emiQuickAction != null
    ) {
        when {
            loanToEdit != null -> loanToEdit = null
            emiAmountEdit != null -> emiAmountEdit = null
            showEmiReschedule != null -> showEmiReschedule = null
            emiQuickAction != null -> emiQuickAction = null
            loanForActions != null -> loanForActions = null
            transactionNoteEditor != null -> transactionNoteEditor = null
            transactionTagEditor != null -> transactionTagEditor = null
            transactionToEdit != null -> transactionToEdit = null
            transactionTips != null -> transactionTips = null
            transactionForActions != null -> transactionForActions = null
            showAddAsIncome -> showAddAsIncome = false
            showAdd -> showAdd = false
            tab != "Home" -> navigateBack()
        }
    }

    LaunchedEffect(loans, settingsRevision) {
        val remindersEnabled = drivePrefs.getBoolean("settings_emi_reminders", true)
        loans.forEach { loan ->
            val reminderId = 3000 + (loan.lender.lowercase(Locale.ROOT).hashCode() and 0x3fff)
            if (!remindersEnabled) {
                EmiReminderReceiver.cancelReminder(context, reminderId)
                return@forEach
            }
            if (loan.due.equals("Set due date", ignoreCase = true) || loan.due.isBlank()) return@forEach
            val dueDay = Regex("^\\s*(\\d{1,2})").find(loan.due)?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 28) ?: return@forEach
            EmiReminderReceiver.scheduleMonthly(context, loan.lender, loan.emi, dueDay, reminderId)
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) runCatching {
            val csv = buildString {
                appendLine("Date,Description,Category,Type,Amount,Payment Method,Notes,Tag")
                transactions.forEach { t ->
                    appendLine(listOf(t.date, t.title, t.category, if (t.income) "Income" else "Expense", t.amount.toString(), t.paymentMethod, t.notes, t.tag)
                        .joinToString(",") { csvEscape(it) })
                }
            }
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(csv) }
                ?: error("Could not write the CSV file.")
            importMessage = "CSV export saved successfully."
        }.onFailure { importMessage = it.message ?: "CSV export failed." }
    }
    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            CreditCardBills.read(context)
            val root = JSONObject().put("format", "open-finance-backup").put("version", 1)
            val transactionArray = JSONArray()
            transactions.forEach { t -> transactionArray.put(JSONObject()
                .put("title", t.title).put("category", t.category).put("date", t.date)
                .put("amount", t.amount).put("income", t.income).put("source", t.source)
                .put("notificationKey", t.notificationKey).put("captureStatus", t.captureStatus)
                .put("paymentMethod", t.paymentMethod).put("notes", t.notes).put("tag", t.tag)
                .put("loanLender", t.loanLender).put("emiInstallmentDate", t.emiInstallmentDate).put("transactionKind", t.transactionKind)
                .put("loanPrincipalReduction", t.loanPrincipalReduction).put("loanInterestPortion", t.loanInterestPortion)
                .put("loanPaymentCounted", t.loanPaymentCounted).put("loanAllocationRecorded", t.loanAllocationRecorded)
                .put("loanReceiptPrincipalAdded", t.loanReceiptPrincipalAdded)
                .put("categoryOrigin", t.categoryOrigin).put("loanId", t.loanId)
                .put("payeeName", t.payeeName).put("payeeContact", t.payeeContact).put("payeeUpiId", t.payeeUpiId)) }
            val loanArray = JSONArray()
            loans.forEach { l -> loanArray.put(JSONObject().put("id", l.id).put("lender", l.lender).put("balance", l.balance)
                .put("emi", l.emi).put("due", l.due).put("annualRate", l.annualRate).put("originalPrincipal", l.originalPrincipal).put("paymentsMade", l.paymentsMade).put("totalPayments", l.totalPayments)
                .put("borrowerName", l.borrowerName).put("agreementNumber", l.agreementNumber).put("loanNumber", l.loanNumber).put("startDate", l.startDate)) }
            val prefs = context.getSharedPreferences("open_finance_data", android.content.Context.MODE_PRIVATE)
            val savedCategories = runCatching { JSONArray(prefs.getString("custom_categories", "[]") ?: "[]") }.getOrDefault(JSONArray())
            val savedTags = runCatching { JSONArray(prefs.getString("custom_tags", "[]") ?: "[]") }.getOrDefault(JSONArray())
            val bankSchedules = JSONObject()
            prefs.all.keys.filter { it.startsWith("bank_schedule_") }.forEach { key ->
                runCatching { bankSchedules.put(key, JSONArray(prefs.getString(key, "[]") ?: "[]")) }
            }
            val loanMetadata = JSONObject()
            prefs.all.keys.filter { it.startsWith("loan_document_metadata_") }.forEach { key ->
                loanMetadata.put(key, prefs.getString(key, "{}") ?: "{}")
            }
            val emiPreferences = JSONObject()
            prefs.all.keys.filter { key -> key.startsWith("emi_status_") || key.startsWith("emi_amount_") || key.startsWith("emi_rescheduled_") }.forEach { key ->
                when (val value = prefs.all[key]) {
                    is Number -> emiPreferences.put(key, value.toLong())
                    is String -> emiPreferences.put(key, value)
                }
            }
            root.put("transactions", transactionArray)
                .put("loans", loanArray)
                .put("moneyNotes", runCatching { JSONArray(prefs.getString("money_notes", "[]") ?: "[]") }.getOrDefault(JSONArray()))
                .put("bankSchedules", bankSchedules)
                .put("loanDocumentMetadata", loanMetadata)
                .put("emiPreferences", emiPreferences)
                .put("categories", savedCategories)
                .put("tags", savedTags)
                .put("creditCards", runCatching { JSONArray(prefs.getString("cc_cards_v2", "[]") ?: "[]") }.getOrDefault(JSONArray()))
                .put("creditCardBills", runCatching { JSONArray(prefs.getString("cc_bills_v2", "[]") ?: "[]") }.getOrDefault(JSONArray()))
                .put("creditCardPayments", runCatching { JSONArray(prefs.getString("cc_payments_v2", "[]") ?: "[]") }.getOrDefault(JSONArray()))
                .put("creditCardAmountUnit", "PAISE")
                .put("creditCardReminders", JSONObject()
                    .put("7Days", prefs.getBoolean("cc_reminder_7", true))
                    .put("3Days", prefs.getBoolean("cc_reminder_3", true))
                    .put("1Day", prefs.getBoolean("cc_reminder_1", true)))
                .put("appearanceTheme", prefs.getString("appearance_theme", "Light"))
                .put("appearanceCurrency", prefs.getString("appearance_currency", "INR (₹)"))
                .put("appearanceAccent", prefs.getString("appearance_accent", "Green"))
                .put("appearanceLayout", prefs.getString("appearance_layout", "Comfortable"))
                .put("appearanceFontSize", prefs.getString("appearance_font_size", "Medium"))
                .put("appearanceCustomAccent", prefs.getString("appearance_custom_accent", "#9333EA"))
                .put("settingsBudgetAlerts", prefs.getBoolean("settings_budget_alerts", true))
                .put("settingsEmiReminders", prefs.getBoolean("settings_emi_reminders", true))
                .put("settingsMonthlySummary", prefs.getBoolean("settings_monthly_summary", false))
                .put("userReportedCreditScore", prefs.getInt("user_reported_credit_score", 0))
                .put("monthlyCategoryBudgets", JSONObject(prefs.getString("monthly_category_budgets", "{}") ?: "{}"))
                .put("monthlyCategoryBudgetsByMonth", JSONObject(prefs.getString("monthly_category_budgets_by_month", "{}") ?: "{}"))
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(root.toString(2)) }
                ?: error("Could not write the backup file.")
        }.onFailure { importMessage = it.message ?: "Backup export failed." }
    }
    fun restoreBackupJson(raw: String): Boolean {
        val result = runCatching {
        val root = JSONObject(raw)
        require(root.optString("format") == "open-finance-backup") { "This file is not an Open Finance backup." }
        require(root.optInt("version", 0) in 1..2) { "This backup version is not supported." }
        require(root.has("transactions") && root.optJSONArray("transactions") != null) { "The backup is missing its transactions section." }
        val restoredTransactions = root.getJSONArray("transactions").let { a ->
            (0 until a.length()).map { i -> a.getJSONObject(i).let { j ->
                Transaction(j.getString("title"), j.optString("category", "Other"), j.optString("date", "Today"),
                    j.getLong("amount"), j.optBoolean("income"), j.optString("source"), j.optString("notificationKey"),
                    j.optString("captureStatus"), j.optString("paymentMethod", "Not set"), j.optString("notes"), j.optString("tag", ""), j.optString("loanLender", ""), j.optString("emiInstallmentDate", ""), j.optString("transactionKind", ""), j.optLong("loanPrincipalReduction", 0L),
                    j.optLong("loanInterestPortion", 0L), j.optBoolean("loanPaymentCounted", false),
                    j.optBoolean("loanAllocationRecorded", false), j.optLong("loanReceiptPrincipalAdded", 0L),
                    j.optString("categoryOrigin", CategoryOrigin.UNKNOWN), j.optString("loanId", ""),
                    j.optString("payeeName", ""), j.optString("payeeContact", ""), j.optString("payeeUpiId", ""))
            } }
        }
        val restoredLoans = root.optJSONArray("loans")?.let { a ->
            (0 until a.length()).map { i -> a.getJSONObject(i).let { j ->
                Loan(j.getString("lender"), j.getLong("balance"), j.getLong("emi"), j.optString("due", "Not set"), j.optDouble("annualRate", 0.0), j.optLong("originalPrincipal", j.getLong("balance")), j.optLong("paymentsMade", 0L), j.optLong("totalPayments", 0L), j.optString("borrowerName", ""), j.optString("agreementNumber", ""),
                    j.optString("loanNumber", ""), j.optString("startDate", j.optString("due", "")), j.optString("id", ""))
            } }
        } ?: emptyList()
        val prefs = context.getSharedPreferences("open_finance_data", android.content.Context.MODE_PRIVATE)
        val editor = prefs.edit()
        root.optJSONArray("moneyNotes")?.let { editor.putString("money_notes", it.toString()) }
        root.optJSONArray("categories")?.let { editor.putString("custom_categories", it.toString()) }
        root.optJSONArray("tags")?.let { editor.putString("custom_tags", it.toString()) }
        root.optJSONArray("creditCards")?.let { editor.putString("cc_cards_v2", it.toString()) }
        root.optJSONArray("creditCardBills")?.let { editor.putString("cc_bills_v2", it.toString()) }
        root.optJSONArray("creditCardPayments")?.let { editor.putString("cc_payments_v2", it.toString()) }
        if (root.has("creditCards") || root.has("creditCardBills") || root.has("creditCardPayments")) {
            editor.putBoolean("cc_amounts_are_paise", root.optString("creditCardAmountUnit", "RUPEES") == "PAISE")
        }
        root.optJSONObject("creditCardReminders")?.let { reminders ->
            if (reminders.has("7Days")) editor.putBoolean("cc_reminder_7", reminders.optBoolean("7Days", true))
            if (reminders.has("3Days")) editor.putBoolean("cc_reminder_3", reminders.optBoolean("3Days", true))
            if (reminders.has("1Day")) editor.putBoolean("cc_reminder_1", reminders.optBoolean("1Day", true))
        }
        if (root.has("appearanceTheme")) editor.putString("appearance_theme", root.optString("appearanceTheme", "Light"))
        if (root.has("appearanceCurrency")) editor.putString("appearance_currency", root.optString("appearanceCurrency", "INR (₹)"))
        if (root.has("appearanceAccent")) editor.putString("appearance_accent", root.optString("appearanceAccent", "Green"))
        if (root.has("appearanceLayout")) editor.putString("appearance_layout", root.optString("appearanceLayout", "Comfortable"))
        if (root.has("appearanceFontSize")) editor.putString("appearance_font_size", root.optString("appearanceFontSize", "Medium"))
        if (root.has("appearanceCustomAccent")) editor.putString("appearance_custom_accent", root.optString("appearanceCustomAccent", "#9333EA"))
        if (root.has("settingsBudgetAlerts")) editor.putBoolean("settings_budget_alerts", root.optBoolean("settingsBudgetAlerts", true))
        if (root.has("settingsEmiReminders")) editor.putBoolean("settings_emi_reminders", root.optBoolean("settingsEmiReminders", true))
        if (root.has("settingsMonthlySummary")) editor.putBoolean("settings_monthly_summary", root.optBoolean("settingsMonthlySummary", false))
        if (root.has("userReportedCreditScore")) {
            val restoredScore = root.optInt("userReportedCreditScore", 0)
            if (restoredScore in 300..900) editor.putInt("user_reported_credit_score", restoredScore)
            else editor.remove("user_reported_credit_score")
        }
        root.optJSONObject("monthlyCategoryBudgets")?.let { editor.putString("monthly_category_budgets", it.toString()) }
        root.optJSONObject("monthlyCategoryBudgetsByMonth")?.let { editor.putString("monthly_category_budgets_by_month", it.toString()) }
        root.optJSONObject("learnedTransactionCategories")?.let { editor.putString("learned_transaction_categories", it.toString()) }
        root.optJSONArray("smsOwnAccountKeys")?.let { values ->
            editor.putStringSet("sms_own_account_keys", (0 until values.length()).mapNotNull { values.optString(it).takeIf(String::isNotBlank) }.toSet())
        }
        root.optJSONArray("deletedSmsTransactionKeys")?.let { values ->
            editor.putStringSet("sms_deleted_transaction_keys", (0 until values.length()).mapNotNull { values.optString(it).takeIf(String::isNotBlank) }.toSet())
        }
        prefs.all.keys.filter { key -> key.startsWith("bank_schedule_") || key.startsWith("loan_document_metadata_") || key.startsWith("emi_status_") || key.startsWith("emi_amount_") || key.startsWith("emi_rescheduled_") }.forEach { editor.remove(it) }
        root.optJSONObject("bankSchedules")?.let { schedules ->
            val keys = schedules.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key.startsWith("bank_schedule_")) editor.putString(key, schedules.optJSONArray(key)?.toString() ?: "[]")
            }
        }
        root.optJSONObject("loanDocumentMetadata")?.let { metadata ->
            val keys = metadata.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key.startsWith("loan_document_metadata_")) editor.putString(key, metadata.optString(key, "{}"))
            }
        }
        root.optJSONObject("emiPreferences")?.let { saved ->
            val keys = saved.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = saved.opt(key)
                when {
                    key.startsWith("emi_amount_") && value is Number -> editor.putLong(key, value.toLong())
                    (key.startsWith("emi_status_") || key.startsWith("emi_rescheduled_")) && value is String -> editor.putString(key, value)
                }
            }
        }
        check(editor.commit()) { "Could not persist restored backup data." }
        // The restored SharedPreferences schedule is the compatibility source of truth.
        // Remove old Room rows so a pre-restore schedule cannot override restored loan data.
        financeScope.launch {
            withContext(kotlinx.coroutines.Dispatchers.IO) {
                val dao = LoanScheduleDatabase.get(context).loanScheduleDao()
                (loans.map { it.lender } + restoredLoans.map { it.lender }).distinctBy { it.lowercase(Locale.ROOT) }.forEach { lender ->
                    dao.deleteLoanSchedules(lender)
                    dao.deleteLoanDocuments(lender)
                }
            }
        }
        transactions = restoredTransactions
        loans = restoredLoans
        moneyNotes = loadMoneyNotes(context)
        categoryRefreshToken++
        applyAppearance(
            prefs.getString("appearance_theme", "Light") ?: "Light",
            prefs.getString("appearance_accent", "Green") ?: "Green",
            prefs.getString("appearance_layout", "Comfortable") ?: "Comfortable",
            prefs.getString("appearance_font_size", "Medium") ?: "Medium",
            systemDark,
            prefs.getString("appearance_custom_accent", "#9333EA") ?: "#9333EA"
        )
        saveTransactions(context, transactions)
        saveLoans(context, loans)
        importMessage = "Backup restored: ${transactions.size} transactions, ${loans.size} loans, ${moneyNotes.size} money notes, categories, tags and supported settings."

        }
        result.onFailure { importMessage = it.message ?: "Backup restore failed." }
        return result.isSuccess
    }
    val backupRestoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Could not read the selected backup.")
            restoreBackupJson(raw)
        }.onFailure { importMessage = it.message ?: "Backup restore failed." }
    }
    val income = transactions.filter { it.income }.sumOf { it.amount }
    val expenses = transactions.filterNot { it.income }.sumOf { it.amount }
    val selectedMonthTransactions = transactions.filter { transactionBelongsToMonth(it, selectedOverviewMonth) }
    val selectedMonthIncome = selectedMonthTransactions.filter { it.income }.sumOf { it.amount }
    val selectedMonthExpenses = selectedMonthTransactions.filterNot { it.income }.sumOf { it.amount }

    MaterialTheme(
        colorScheme = if (AppDarkTheme) darkColorScheme(
            primary = Green,
            onPrimary = Color.White,
            primaryContainer = Mint,
            onPrimaryContainer = Ink,
            secondary = SavingsBlue,
            onSecondary = Color.White,
            tertiary = Purple,
            onTertiary = Color.White,
            error = ExpenseRed,
            background = Page,
            surface = Color(0xFF1B211D),
            surfaceVariant = Color(0xFF29312C),
            onSurface = Ink,
            onSurfaceVariant = Muted,
            outline = Color(0xFF56635B)
        ) else lightColorScheme(
            primary = Green,
            onPrimary = Color.White,
            primaryContainer = Mint,
            onPrimaryContainer = Ink,
            secondary = SavingsBlue,
            onSecondary = Color.White,
            tertiary = Purple,
            onTertiary = Color.White,
            error = ExpenseRed,
            background = Page,
            surface = appGlassSurface(),
            surfaceVariant = if (AppBlueGlass) Color(0x99E7F5FF) else if (AppDarkTheme) Color(0xFF263249) else Color(0xFFF0F1F8),
            onSurface = Ink,
            onSurfaceVariant = Muted,
            outline = if (AppBlueGlass) GlassBorder else Color(0xFFDADCE8)
        ),
        shapes = Shapes(
            extraSmall = RoundedCornerShape(if (AppBlueGlass) 12.dp else 10.dp),
            small = if (AppBlueGlass) appGlassControlShape() else RoundedCornerShape(18.dp),
            medium = if (AppBlueGlass) appGlassCardShape() else RoundedCornerShape(22.dp),
            large = if (AppBlueGlass) appGlassCardShape() else RoundedCornerShape(28.dp)
        )
    ) {
        val baseDensity = androidx.compose.ui.platform.LocalDensity.current
        CompositionLocalProvider(
            androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
                density = baseDensity.density * if (AppCompactLayout) 0.94f else 1f,
                fontScale = baseDensity.fontScale * AppFontScale
            )
        ) {
        Scaffold(
            modifier = Modifier.fillMaxSize().background(appPageBrush()),
            containerColor = Color.Transparent,
            topBar = {},
            bottomBar = {
                Surface(
                    modifier = Modifier.fillMaxWidth().then(if (AppBlueGlass) Modifier.padding(horizontal = 12.dp, vertical = 8.dp) else Modifier),
                    shape = RoundedCornerShape(if (AppBlueGlass) 28.dp else 0.dp),
                    color = if (AppBlueGlass) Color(0xBFEAF7FF) else Color.White,
                    border = if (AppBlueGlass) androidx.compose.foundation.BorderStroke(1.dp, Color(0xD9FFFFFF)) else null,
                    shadowElevation = if (AppBlueGlass) 18.dp else 0.dp
                ) {
                    Row(Modifier.fillMaxWidth().height(76.dp).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        GlassBottomNavItem("Home", Icons.Default.Home, tab == "Home" || tab in listOf("Loans", "Money Notes", "Budgets", "Calendar", "Insights"), Modifier.weight(1f)) { navigateTo("Home") }
                        GlassBottomNavItem("Transactions", Icons.Default.ReceiptLong, tab == "Activity", Modifier.weight(1f)) { navigateTo("Activity") }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Box(
                                Modifier.size(54.dp).clip(CircleShape)
                                    .background(if (AppBlueGlass) Brush.linearGradient(listOf(Color(0xFF08B9E9), Color(0xFF2879F4), Color(0xFF9458F1))) else SolidColor(Green))
                                    .border(2.dp, Color.White.copy(alpha = .92f), CircleShape)
                                    .clickable { showAddAsIncome = false; showAdd = true },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Default.Add, "Add transaction", tint = Color.White, modifier = Modifier.size(28.dp)) }
                        }
                        GlassBottomNavItem("Reports", Icons.Default.BarChart, tab == "Reports", Modifier.weight(1f)) { navigateTo("Reports") }
                        GlassBottomNavItem("Settings", Icons.Default.Settings, tab == "Settings" || tab == "Appearance", Modifier.weight(1f)) { navigateTo("Settings") }
                    }
                }
            },
            floatingActionButton = {}
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).padding(top = 20.dp).offset { androidx.compose.ui.unit.IntOffset(0, -50) }) {
                when (tab) {
                    "Home" -> HomeScreen(selectedMonthIncome, selectedMonthExpenses, transactions, selectedMonthTransactions, selectedOverviewMonth, { selectedOverviewMonth = it }, { navigateTo("Activity") }, { isIncome -> showAddAsIncome = isIncome; showAdd = true }, { navigateTo(it) }, { transactionForActions = it })
                    "Activity" -> ActivityScreen(transactions, { transactionForActions = it })
                    "Reports" -> ReportsScreen(selectedMonthIncome, selectedMonthExpenses, selectedMonthTransactions, transactions, selectedOverviewMonth, { selectedOverviewMonth = it }, { navigateBack() }, { navigateTo(it) }, { transaction ->
                        navigateTo("Activity")
                        transactionForActions = transaction
                    })
                    "Loans" -> LoansScreen(loans, { navigateTo("Add loan") }, { loan -> selectedLoan = loan; navigateTo("Loan details") }, { loanForActions = it })
                    "Money Notes" -> MoneyNotesScreen(notes = moneyNotes, onNotesChanged = { moneyNotes = it }, onBack = { navigateBack() })
                    "Settings" -> SettingsScreen { navigateTo(it) }
                    "Calendar" -> CalendarScreen(loans, transactions)
                    "Insights" -> InsightsScreen(income, expenses, loans.sumOf { it.balance }, transactions)
                    "Credit Cards" -> CreditCardsHomeScreen(onBack = { navigateBack() })
                    "Budgets" -> BudgetsScreen(transactions)
                    "Credit health" -> CreditHealthScreen()
                    "Categories" -> CategoriesScreen(transactions = transactions, onCategoriesChanged = { categoryRefreshToken++ })
                    "Tag Management" -> TagManagementScreen(transactions = transactions, onBack = { tab = "Settings" })
                    "Backup & Export" -> BackupSecurityScreen(
                        onExportBackup = { backupExportLauncher.launch("open-finance-backup.json") },
                        onConnectDrive = { openGoogleDriveForConnection() },
                        onConnectOneDrive = { beginOneDriveConnection() },
                        onDisconnectOneDrive = {
                            OneDriveAuth.disconnect(context)
                            oneDriveConnected = false
                            driveStatus = "OneDrive disconnected."
                            drivePrefs.edit().putString("drive_backup_status", driveStatus).apply()
                            scheduleAutomaticBackup(context, updateExisting = true)
                        },
                        oneDriveConnected = oneDriveConnected,
                        oneDriveDeviceCode = oneDriveDeviceCode,
                        oneDriveBackupItems = oneDriveBackupItems,
                        isLoadingOneDriveBackups = isLoadingOneDriveBackups,
                        onLoadOneDriveBackups = {
                            financeScope.launch {
                                isLoadingOneDriveBackups = true
                                try {
                                    oneDriveBackupItems = withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        OneDriveGraph.listBackups(context)
                                    }
                                    if (oneDriveBackupItems.isEmpty()) driveStatus = "No OneDrive backups found yet."
                                } catch (error: Exception) {
                                    driveStatus = "Could not load OneDrive backups: " + (error.message ?: "unknown error")
                                } finally {
                                    isLoadingOneDriveBackups = false
                                }
                            }
                        },
                        onRestoreOneDriveBackup = { item ->
                            financeScope.launch {
                                driveStatus = "Downloading " + item.name + " from OneDrive..."
                                try {
                                    val raw = withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        OneDriveGraph.downloadBackup(context, item.id)
                                    }
                                    if (restoreBackupJson(raw)) {
                                        driveStatus = "OneDrive backup restored: " + item.name
                                        drivePrefs.edit().putString("drive_backup_status", driveStatus).apply()
                                    } else {
                                        driveStatus = "The OneDrive file was downloaded, but MoneyLog could not restore it. Check the restore message."
                                    }
                                } catch (error: Exception) {
                                    driveStatus = "OneDrive restore failed: " + (error.message ?: "unknown error")
                                }
                            }
                        },
                        onOpenOneDriveSignIn = {
                            oneDriveDeviceCode?.let { code ->
                                context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(code.verificationUri)))
                            }
                        },
                        onCancelOneDriveSignIn = { oneDriveDeviceCode = null },
                        onChooseDeviceFolder = { deviceFolderPicker.launch(null) },
                        onBackupNow = {
                            val destination = drivePrefs.getString("automatic_backup_destination", "device") ?: "device"
                            val folderKey = if (destination == "drive") "drive_backup_tree_uri" else "device_backup_tree_uri"
                            val connected = when (destination) {
                                "drive" -> !drivePrefs.getString(folderKey, null).isNullOrBlank()
                                "onedrive" -> oneDriveConnected && BuildConfig.MICROSOFT_CLIENT_ID.isNotBlank()
                                else -> !drivePrefs.getString(folderKey, null).isNullOrBlank()
                            }
                            if (!connected) {
                                driveStatus = when (destination) {
                                    "drive" -> "Connect a Google Drive folder first."
                                    "onedrive" -> "Connect OneDrive first."
                                    else -> "Choose a device backup folder first."
                                }
                            } else {
                                val workManager = androidx.work.WorkManager.getInstance(context)
                                val workerClass = if (destination == "onedrive") OneDriveBackupWorker::class.java else GoogleDriveBackupWorker::class.java
                                val request = androidx.work.OneTimeWorkRequest.Builder(workerClass).build()
                                workManager.enqueueUniqueWork(
                                    "moneylog_manual_backup",
                                    androidx.work.ExistingWorkPolicy.REPLACE,
                                    request
                                )
                                driveStatus = "Backup queued. Check status again shortly."
                                financeScope.launch {
                                    val workInfo = withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        workManager.getWorkInfoById(request.id).get()
                                    }
                                    driveStatus = drivePrefs.getString(
                                        "drive_backup_status",
                                        "Backup finished with status: " + (workInfo?.state?.name ?: "unknown")
                                    ) ?: "Backup finished with status: " + (workInfo?.state?.name ?: "unknown")
                                }
                            }
                        },
                        driveStatus = driveStatus,
                        onRestoreBackup = { backupRestoreLauncher.launch(arrayOf("application/json", "text/*")) },
                        onExportCsv = { csvExportLauncher.launch("open-finance-transactions.csv") },
                        message = importMessage
                    )
                    "Import transactions" -> ImportTransactionsScreen(
                        message = importMessage,
                        preview = importedPreview,
                        onChooseFile = { csvPicker.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel")) },
                        onChooseReceipt = { receiptPicker.launch(arrayOf("image/*", "application/pdf")) },
                        onReviewRecategorize = {
                            val proposals = SmsRecategorizer.propose(transactions, SmsTransactionImporter.ownAccountKeys(context))
                            if (proposals.isEmpty()) {
                                importMessage = "No SMS-imported transactions labelled Other could be matched to a better category."
                            } else {
                                recategorizeProposals = proposals
                            }
                        },
                        onScanSms = {
                            val hasRead = context.checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
                            val hasReceive = context.checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
                            if (hasRead) scanBankSms()
                            if (!hasRead || !hasReceive) {
                                smsPermissionsLauncher.launch(arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS))
                            }
                        },
                        onOpenAppSettings = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = android.net.Uri.parse("package:" + context.packageName)
                            }
                            context.startActivity(intent)
                        },
                        onImport = {
                            val count = importedPreview.size
                            val learnedPreview = TransactionCategoryLearning.apply(context, importedPreview)
                            transactions = (learnedPreview + transactions).distinctBy { transactionKey(it) }
                            saveTransactions(context, transactions)
                            importMessage = "Imported " + count + " transaction(s). Saved on this device."
                            importedPreview = emptyList()
                        }
                    )
                    "Salary" -> SalarySettingsScreen(
                        onSave = { enabled, amount ->
                            context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE).edit()
                                .putBoolean("salary_auto_enabled", enabled)
                                .putLong("salary_auto_amount", amount)
                                .apply()
                            SalaryAutoWorker.schedule(context)
                            SalaryAutoWorker.runNow(context)
                        }
                    )
                    "Appearance" -> AppearanceScreen()
                    "Privacy & Security" -> PrivacySecurityScreen { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) }
                    "Notifications" -> NotificationsSettingsScreen(
                        onOpenPaymentSettings = { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) },
                        onPreferenceChanged = { settingsRevision++ }
                    )
                    "About" -> AboutSettingsScreen()
                    "Loan details" -> selectedLoan?.let { selected -> val loan = loans.firstOrNull { it.lender.equals(selected.lender, true) } ?: selected; LoanDetailsScreen(loan) { date, amount, status -> emiQuickAction = EmiQuickAction(loan.lender, date, amount, status) } } ?: loans.firstOrNull()?.let { loan -> LoanDetailsScreen(loan) { date, amount, status -> emiQuickAction = EmiQuickAction(loan.lender, date, amount, status) } } ?: EmptyLoansScreen { navigateTo("Add loan") }
                    "Add loan" -> AddLoanScreen { lender, originalPrincipal, balance, paymentsMade, rate, emi, totalPayments, borrowerName, agreementNumber, ignoredLoanNumber, startDate ->
                        val newLoan = Loan(lender, balance, emi, startDate.ifBlank { "Set due date" }, rate, originalPrincipal, paymentsMade, totalPayments, borrowerName, agreementNumber, "", startDate)
                        loans = listOf(newLoan) + loans
                        saveLoans(context, loans)
                        replaceCurrentScreen("Loans")
                    }
                    else -> SettingsScreen { navigateTo(it) }
                }
            }
            transactionForActions?.let { transaction ->
                TransactionDetailsDialog(
                    transaction = transaction,
                    allTransactions = transactions,
                    onDismiss = { transactionForActions = null },
                    onEdit = {
                        when (transaction.transactionKind) {
                            "Loan repayment / EMI" -> {
                                android.widget.Toast.makeText(context, "Use EMI Quick Actions → Edit Amount so the loan balance stays synchronized.", android.widget.Toast.LENGTH_LONG).show()
                                transactionForActions = null
                            }
                            "Loan received" -> {
                                android.widget.Toast.makeText(context, "Loan receipt entries cannot be edited directly. Delete and re-record the receipt to keep the loan balance correct.", android.widget.Toast.LENGTH_LONG).show()
                                transactionForActions = null
                            }
                            else -> { transactionToEdit = transaction; transactionForActions = null }
                        }
                    },
                    onAddNote = { transactionNoteEditor = transaction; transactionForActions = null },
                    onAddTag = { transactionTagEditor = transaction; transactionForActions = null },
                    onDelete = {
                        var remainingTransactions = transactions.filterNot { it === transaction }
                        val prefs = context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
                        // Keep an SMS tombstone so the inbox receiver/hourly sync cannot
                        // recreate a transaction that the user explicitly deleted.
                        if (transaction.notificationKey.startsWith("sms-import:")) {
                            val deletedKeys = prefs.getStringSet("sms_deleted_transaction_keys", emptySet()).orEmpty().toMutableSet()
                            deletedKeys.add(transaction.notificationKey)
                            prefs.edit().putStringSet("sms_deleted_transaction_keys", deletedKeys).commit()
                        }
                        if (transaction.transactionKind == "Loan repayment / EMI") {
                            val loan = if (transaction.loanId.isNotBlank()) loans.firstOrNull { it.id == transaction.loanId } else loans.singleOrNull { it.lender.equals(transaction.loanLender, ignoreCase = true) }
                            if (loan != null) {
                                val monthlyRate = loan.annualRate.coerceAtLeast(0.0) / 1200.0
                                val estimatedLegacyReduction = if (monthlyRate <= 0.0) transaction.amount else
                                    kotlin.math.round((transaction.amount - monthlyRate * loan.balance) / (1.0 + monthlyRate)).toLong()
                                val storedOrEstimatedReduction = if (transaction.loanAllocationRecorded) transaction.loanPrincipalReduction else estimatedLegacyReduction
                                val principalReduction = storedOrEstimatedReduction.coerceAtLeast(0L)
                                    .coerceAtMost(loan.originalPrincipal.coerceAtLeast(loan.balance))
                                val sameInstallment = remainingTransactions.filter {
                                    it.transactionKind == "Loan repayment / EMI" &&
                                        (if (transaction.loanId.isNotBlank()) it.loanId == transaction.loanId else it.loanId.isBlank() && it.loanLender.equals(transaction.loanLender, ignoreCase = true)) &&
                                        it.emiInstallmentDate == transaction.emiInstallmentDate
                                }
                                val remainingAmount = sameInstallment.sumOf { it.amount }
                                val meta = runCatching { JSONObject(prefs.getString("loan_document_metadata_${transaction.loanLender}", "{}") ?: "{}") }.getOrDefault(JSONObject())
                                val isPaise = meta.optString("moneyUnit") == "PAISE"
                                val imported = runCatching {
                                    val rows = JSONArray(prefs.getString("bank_schedule_${transaction.loanLender}", "[]") ?: "[]")
                                    (0 until rows.length()).firstNotNullOfOrNull { i -> rows.getJSONObject(i).takeIf { it.optString("date") == transaction.emiInstallmentDate }?.optLong("amount") }
                                }.getOrNull()
                                val scheduledPaise = when {
                                    prefs.contains("emi_amount_paise_${transaction.loanLender}_${transaction.emiInstallmentDate}") -> prefs.getLong("emi_amount_paise_${transaction.loanLender}_${transaction.emiInstallmentDate}", 0L)
                                    prefs.contains("emi_amount_${transaction.loanLender}_${transaction.emiInstallmentDate}") -> LoanMoney.rupeesToPaise(prefs.getLong("emi_amount_${transaction.loanLender}_${transaction.emiInstallmentDate}", 0L))
                                    imported != null && isPaise -> imported
                                    imported != null -> LoanMoney.rupeesToPaise(imported)
                                    else -> LoanMoney.rupeesToPaise(loan.emi)
                                }
                                val installmentStillPaid = LoanMoney.rupeesToPaise(remainingAmount) >= scheduledPaise
                                val hadCountedPayment = transaction.loanPaymentCounted || sameInstallment.any { it.loanPaymentCounted }
                                val shouldKeepCountedPayment = installmentStillPaid && hadCountedPayment
                                loans = loans.map { existing ->
                                    if (existing.id == loan.id) existing.copy(
                                        balance = existing.balance + principalReduction,
                                        paymentsMade = if (hadCountedPayment && !shouldKeepCountedPayment) (existing.paymentsMade - 1L).coerceAtLeast(0L) else existing.paymentsMade
                                    ) else existing
                                }
                                if (!installmentStillPaid) {
                                    prefs.edit().remove("emi_status_${transaction.loanLender}_${transaction.emiInstallmentDate}").apply()
                                } else {
                                    prefs.edit().putString("emi_status_${transaction.loanLender}_${transaction.emiInstallmentDate}", "Paid").apply()
                                    if (transaction.loanPaymentCounted && sameInstallment.none { it.loanPaymentCounted } && sameInstallment.isNotEmpty()) {
                                        val replacement = sameInstallment.first()
                                        val replacementIndex = remainingTransactions.indexOfFirst { it === replacement }
                                        if (replacementIndex >= 0) remainingTransactions = remainingTransactions.toMutableList().also { list ->
                                            list[replacementIndex] = replacement.copy(loanPaymentCounted = true)
                                        }
                                    }
                                }
                                saveLoans(context, loans)
                            } else {
                                val remainingAmount = remainingTransactions.filter {
                                    it.transactionKind == "Loan repayment / EMI" &&
                                        (if (transaction.loanId.isNotBlank()) it.loanId == transaction.loanId else it.loanId.isBlank() && it.loanLender.equals(transaction.loanLender, ignoreCase = true)) &&
                                        it.emiInstallmentDate == transaction.emiInstallmentDate
                                }.sumOf { it.amount }
                                val meta = runCatching { JSONObject(prefs.getString("loan_document_metadata_${transaction.loanLender}", "{}") ?: "{}") }.getOrDefault(JSONObject())
                                val isPaise = meta.optString("moneyUnit") == "PAISE"
                                val imported = runCatching {
                                    val rows = JSONArray(prefs.getString("bank_schedule_${transaction.loanLender}", "[]") ?: "[]")
                                    (0 until rows.length()).firstNotNullOfOrNull { i -> rows.getJSONObject(i).takeIf { it.optString("date") == transaction.emiInstallmentDate }?.optLong("amount") }
                                }.getOrNull()
                                val scheduledPaise = when {
                                    prefs.contains("emi_amount_paise_${transaction.loanLender}_${transaction.emiInstallmentDate}") -> prefs.getLong("emi_amount_paise_${transaction.loanLender}_${transaction.emiInstallmentDate}", 0L)
                                    prefs.contains("emi_amount_${transaction.loanLender}_${transaction.emiInstallmentDate}") -> LoanMoney.rupeesToPaise(prefs.getLong("emi_amount_${transaction.loanLender}_${transaction.emiInstallmentDate}", 0L))
                                    imported != null && isPaise -> imported
                                    imported != null -> LoanMoney.rupeesToPaise(imported)
                                    else -> LoanMoney.rupeesToPaise(transaction.amount)
                                }
                                if (LoanMoney.rupeesToPaise(remainingAmount) >= scheduledPaise) prefs.edit().putString("emi_status_${transaction.loanLender}_${transaction.emiInstallmentDate}", "Paid").apply()
                                else prefs.edit().remove("emi_status_${transaction.loanLender}_${transaction.emiInstallmentDate}").apply()
                            }
                        } else if (transaction.transactionKind == "Loan received") {
                            val loan = if (transaction.loanId.isNotBlank()) loans.firstOrNull { it.id == transaction.loanId } else loans.singleOrNull { it.lender.equals(transaction.loanLender, ignoreCase = true) }
                            if (loan != null) {
                                val newBalance = (loan.balance - transaction.amount).coerceAtLeast(0L)
                                val newPrincipal = (loan.originalPrincipal - transaction.loanReceiptPrincipalAdded).coerceAtLeast(newBalance)
                                loans = loans.map { existing ->
                                    if (existing.id == loan.id) existing.copy(balance = newBalance, originalPrincipal = newPrincipal) else existing
                                }
                                saveLoans(context, loans)
                            }
                        }
                        transactions = remainingTransactions
                        saveTransactions(context, transactions)
                        transactionForActions = null
                    },
                    onDuplicate = {
                        val copy = transaction.copy(
                            title = if (transaction.title.endsWith(" (copy)")) transaction.title else "${transaction.title} (copy)",
                            loanLender = "",
                            emiInstallmentDate = "",
                            transactionKind = "",
                            loanPrincipalReduction = 0L,
                            loanInterestPortion = 0L,
                            loanPaymentCounted = false,
                            loanAllocationRecorded = false,
                            loanReceiptPrincipalAdded = 0L
                        )
                        transactions = listOf(copy) + transactions
                        saveTransactions(context, transactions)
                        transactionForActions = null
                    },
                    onTips = { transactionTips = transaction; transactionForActions = null }
                )
            }

            transactionNoteEditor?.let { transaction ->
                TransactionNoteDialog(
                    initialNote = transaction.notes,
                    onDismiss = { transactionNoteEditor = null },
                    onSave = { note ->
                        val index = transactions.indexOf(transaction)
                        if (index >= 0) {
                            val updatedRows = transactions.toMutableList().also { it[index] = transaction.copy(notes = note) }
                            transactions = updatedRows
                            saveTransactions(context, updatedRows)
                            transactionForActions = updatedRows[index]
                        }
                        transactionNoteEditor = null
                    }
                )
            }
            transactionTagEditor?.let { transaction ->
                TransactionTagDialog(
                    initialTags = transaction.tag,
                    onDismiss = { transactionTagEditor = null },
                    onSave = { tagValue ->
                        val index = transactions.indexOf(transaction)
                        if (index >= 0) {
                            val updatedRows = transactions.toMutableList().also { it[index] = transaction.copy(tag = tagValue) }
                            transactions = updatedRows
                            saveTransactions(context, updatedRows)
                            transactionForActions = updatedRows[index]
                        }
                        transactionTagEditor = null
                    }
                )
            }

            transactionTips?.let { transaction ->
                AlertDialog(
                    onDismissRequest = { transactionTips = null },
                    title = { Text("MoneyLog suggestion") },
                    text = { Text(if (transaction.income) "Suggestion: confirm this income against your bank statement and keep recurring income dates consistent. Categorize it as salary, freelance income or another suitable source." else "Suggestion: review whether this expense is essential or recurring, confirm the amount against your statement, and use a consistent category to improve your monthly reports.") },
                    confirmButton = { TextButton(onClick = { transactionTips = null }) { Text("Got it") } }
                )
            }
            transactionToEdit?.let { transaction ->
                EditTransactionDialog(transaction, onDismiss = { transactionToEdit = null }) { edited ->
                    val index = transactions.indexOf(transaction)
                    if (index >= 0) {
                        val editedRows = transactions.toMutableList().also { it[index] = edited }
                        transactions = if (!edited.income && edited.category != transaction.category) {
                            TransactionCategoryLearning.learn(context, edited.title, edited.category, editedRows)
                        } else editedRows
                        saveTransactions(context, transactions)
                    }
                    transactionToEdit = null
                }
            }
            recategorizeProposals?.let { proposals ->
                RecategorizePreviewDialog(
                    proposals = proposals,
                    onDismiss = { recategorizeProposals = null },
                    onApply = { approved ->
                        val updated = SmsRecategorizer.apply(transactions, approved)
                        transactions = updated
                        saveTransactions(context, updated)
                        importMessage = "Re-categorised " + approved.size + " transaction(s). Other fields were not changed."
                        recategorizeProposals = null
                    }
                )
            }
            emiQuickAction?.let { action ->
                val accent = loanAccent(action.lender)
                val tint = loanTint(action.lender)
                val dialogSurface = if (AppDarkTheme) Color(0xFF1C2430) else Color.White
                val dialogText = if (AppDarkTheme) Color(0xFFF1F5F9) else Color(0xFF172033)
                val dialogMuted = if (AppDarkTheme) Color(0xFFB8C2D1) else Color(0xFF718096)
                val statusPaid = action.status.equals("Paid", true)
                androidx.compose.ui.window.Dialog(
                    onDismissRequest = { emiQuickAction = null },
                    properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Box(Modifier.fillMaxSize().clickable { emiQuickAction = null }, contentAlignment = Alignment.BottomCenter) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp).clickable { },
                            color = dialogSurface,
                            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 22.dp, bottomEnd = 22.dp),
                            shadowElevation = 12.dp
                        ) {
                            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Box(Modifier.align(Alignment.CenterHorizontally).width(38.dp).height(4.dp).clip(RoundedCornerShape(50)).background(dialogMuted.copy(alpha = .45f)))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(Modifier.size(48.dp).clip(CircleShape).background(tint), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.AccountBalance, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("EMI quick actions", color = dialogText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                        Text(action.lender, color = dialogMuted, fontSize = 12.sp, maxLines = 1)
                                    }
                                    IconButton(onClick = { emiQuickAction = null }) { Icon(Icons.Default.Close, contentDescription = "Close", tint = dialogMuted) }
                                }
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tint).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("NEXT EMI", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Text(action.originalDate, color = dialogText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Box(Modifier.width(1.dp).height(38.dp).background(accent.copy(alpha = .22f)))
                                    Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("AMOUNT", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Text(LoanMoney.formatPaise(action.amount), color = dialogText, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(Modifier.clip(RoundedCornerShape(50)).background(if (statusPaid) Color(0xFFDCFCE7) else Color(0xFFFFF1D6)).padding(horizontal = 11.dp, vertical = 6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Icon(if (statusPaid) Icons.Default.CheckCircle else Icons.Default.Schedule, null, tint = if (statusPaid) Color(0xFF15803D) else Color(0xFFB45309), modifier = Modifier.size(14.dp))
                                            Text(action.status, color = if (statusPaid) Color(0xFF15803D) else Color(0xFFB45309), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text("Choose an action", color = dialogMuted, fontSize = 11.sp)
                                }
                                EmiQuickActionRow(Icons.Default.CheckCircle, "Mark as paid", "Record this installment and update the loan balance", Color(0xFF10B981), Color(0xFF10B981), AppDarkTheme, dialogText, dialogMuted) {
                                    val prefs = context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
                                    val loan = loans.singleOrNull { it.lender.equals(action.lender, ignoreCase = true) }
                                    val recorded = transactions.filter {
                                        it.transactionKind == "Loan repayment / EMI" &&
                                            it.loanLender.equals(action.lender, ignoreCase = true) &&
                                            it.emiInstallmentDate == action.originalDate
                                    }
                                    val recordedAmount = recorded.sumOf { it.amount }
                                    val recordedPaise = LoanMoney.rupeesToPaise(recordedAmount)
                                    val remainingPaise = (action.amount - recordedPaise).coerceAtLeast(0L)
                                    // The legacy transaction ledger stores whole rupees; the lender schedule remains exact in paise.
                                    val remainingAmount = if (remainingPaise == 0L) 0L else Math.addExact(remainingPaise, 99L) / 100L
                                    if (remainingAmount > 0L) {
                                        val recordedInterest = recorded.sumOf { it.loanInterestPortion }
                                        val recordedPrincipal = recorded.sumOf { it.loanPrincipalReduction }
                                        val monthlyInterest = loan?.let {
                                            kotlin.math.round((it.balance + recordedPrincipal).toDouble() * it.annualRate.coerceAtLeast(0.0) / 1200.0).toLong()
                                        } ?: 0L
                                        val interestPortion = (monthlyInterest - recordedInterest).coerceAtLeast(0L).coerceAtMost(remainingAmount)
                                        val principalReduction = (remainingAmount - interestPortion).coerceAtLeast(0L).coerceAtMost(loan?.balance ?: 0L)
                                        val firstUnpaidDate = runCatching {
                                            if (loan == null) null else {
                                                val raw = prefs.getString("bank_schedule_${loan.lender}", null)
                                                val dates = if (!raw.isNullOrBlank()) {
                                                    val rows = JSONArray(raw)
                                                    (0 until rows.length()).map { rows.getJSONObject(it).getString("date") }
                                                } else {
                                                    val first = parseScheduleDate(loan.due) ?: nextLoanDueDate(loan.due)
                                                    val count = if (loan.totalPayments > 0L) loan.totalPayments.coerceIn(1L, 600L).toInt() else 60
                                                    (0 until count).mapNotNull { i -> first?.plusMonths(i.toLong())?.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)) }
                                                }
                                                dates.firstOrNull { prefs.getString("emi_status_${loan.lender}_${it}", null) != "Paid" }
                                            }
                                        }.getOrNull()
                                        val sequentialPayment = loan != null && firstUnpaidDate == action.originalDate
                                        val payment = Transaction(
                                            title = "EMI payment - ${action.lender}",
                                            category = "Loan repayment",
                                            date = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)),
                                            amount = remainingAmount,
                                            income = false,
                                            paymentMethod = "Not set",
                                            loanLender = action.lender,
                                            emiInstallmentDate = action.originalDate,
                                            transactionKind = "Loan repayment / EMI",
                                            loanPrincipalReduction = principalReduction,
                                            loanInterestPortion = interestPortion,
                                            loanPaymentCounted = sequentialPayment,
                                            loanAllocationRecorded = loan != null,
                                            loanId = loan?.id.orEmpty()
                                        )
                                        transactions = listOf(payment) + transactions
                                        saveTransactions(context, transactions)
                                        if (loan != null) {
                                            loans = loans.map { existing ->
                                                if (existing.id == loan.id) existing.copy(
                                                    balance = (existing.balance - principalReduction).coerceAtLeast(0L),
                                                    paymentsMade = if (sequentialPayment) existing.paymentsMade + 1L else existing.paymentsMade
                                                ) else existing
                                            }
                                            saveLoans(context, loans)
                                        }
                                    }
                                    if (LoanMoney.rupeesToPaise(Math.addExact(recordedAmount, remainingAmount)) >= action.amount) {
                                        prefs.edit().putString("emi_status_${action.lender}_${action.originalDate}", "Paid").apply()
                                    }
                                    emiQuickAction = null
                                }
                                EmiQuickActionRow(Icons.Default.Edit, "Edit Amount", "Change only this installment", accent, accent, AppDarkTheme, dialogText, dialogMuted) {
                                    emiAmountText = LoanMoney.decimalString(action.amount)
                                    emiAmountEdit = action
                                    emiQuickAction = null
                                }
                                EmiQuickActionRow(Icons.Default.Schedule, "Reschedule", "Change EMI date", Color(0xFF3B82F6), Color(0xFF3B82F6), AppDarkTheme, dialogText, dialogMuted) {
                                    emiRescheduleDate = action.originalDate
                                    showEmiReschedule = action
                                    emiQuickAction = null
                                }
                                EmiQuickActionRow(Icons.Default.Cancel, "Cancel", "Close quick actions", Color(0xFFEF4444), Color(0xFFEF4444), AppDarkTheme, dialogText, dialogMuted) { emiQuickAction = null }
                                TextButton(onClick = { emiQuickAction = null }, modifier = Modifier.fillMaxWidth()) { Text("Close", color = accent, fontWeight = FontWeight.SemiBold) }
                            }
                        }
                    }
                }
            }
            showEmiReschedule?.let { action ->
                AlertDialog(
                    onDismissRequest = { showEmiReschedule = null },
                    title = { Text("Reschedule EMI") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Enter a new date, for example 04-Nov-2026.", color = Muted, fontSize = 12.sp)
                            LoanDateField("New due date", emiRescheduleDate) { emiRescheduleDate = it }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val parsed = parseScheduleDate(emiRescheduleDate)
                            if (parsed != null) {
                                context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE).edit()
                                    .putString("emi_rescheduled_${action.lender}_${action.originalDate}", parsed.format(java.time.format.DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH)))
                                    .putString("emi_status_${action.lender}_${action.originalDate}", if (parsed.isBefore(java.time.LocalDate.now())) "Overdue" else "Upcoming")
                                    .apply()
                                showEmiReschedule = null
                            }
                        }) { Text("Save date") }
                    },
                    dismissButton = { TextButton(onClick = { showEmiReschedule = null }) { Text("Cancel") } }
                )
            }
            emiAmountEdit?.let { action ->
                AlertDialog(
                    onDismissRequest = { emiAmountEdit = null },
                    title = { Text("Edit EMI amount") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Only ${action.originalDate} will change. Other installments remain unchanged.", color = Muted, fontSize = 12.sp)
                            OutlinedTextField(value = emiAmountText, onValueChange = { value -> emiAmountText = value.filter { it.isDigit() || it == '.' }.take(15) }, label = { Text("New amount (₹)") }, singleLine = true)
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val amount = LoanMoney.parsePaise(emiAmountText)
                            if (amount != null && amount > 0L) {
                                context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE).edit()
                                    .putLong("emi_amount_paise_${action.lender}_${action.originalDate}", amount).apply()
                                emiAmountEdit = null
                            }
                        }) { Text("Save amount") }
                    },
                    dismissButton = { TextButton(onClick = { emiAmountEdit = null }) { Text("Cancel") } }
                )
            }
            loanForActions?.let { loan ->
                ModalBottomSheet(
                    onDismissRequest = { loanForActions = null },
                    containerColor = if (AppBlueGlass) appGlassSurface() else Color(0xFFFCFDFF),
                    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
                    dragHandle = {
                        Box(Modifier.padding(top = 10.dp, bottom = 4.dp).width(48.dp).height(5.dp)
                            .clip(CircleShape).background(Color(0xFFDCE5F1)))
                    }
                ) {
                    Column(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(Modifier.padding(start = 2.dp, bottom = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(loan.lender, color = Color(0xFF172B4D), fontSize = 21.sp, fontWeight = FontWeight.Bold)
                            Text("Choose what you want to do with this loan.", color = Color(0xFF64748B), fontSize = 13.sp)
                        }
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                                .background(Color(0xFFEAF3FF)).clickable {
                                    loanToEdit = loan
                                    loanForActions = null
                                }.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(Modifier.size(58.dp).clip(RoundedCornerShape(17.dp)).background(Color(0xFF1685F8)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(27.dp))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Edit this loan", color = Color(0xFF1769D2), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text("Update loan details, amount, rate, tenure etc.", color = Color(0xFF536782), fontSize = 12.sp, lineHeight = 17.sp)
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFF1769D2))
                        }
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                                .background(Color(0xFFFFEEF1)).clickable {
                                    loanPendingDelete = loan
                                    loanForActions = null
                                }.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(Modifier.size(58.dp).clip(RoundedCornerShape(17.dp)).background(Color(0xFFE92950)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Delete this loan", color = Color(0xFFD92D50), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text("This will also delete all EMI tracking entries and linked transactions.", color = Color(0xFF536782), fontSize = 12.sp, lineHeight = 17.sp)
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFFD92D50))
                        }
                        OutlinedButton(
                            onClick = { loanForActions = null },
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF24344D)),
                            border = androidx.compose.foundation.BorderStroke(0.dp, Color.Transparent)
                        ) {
                            Text("Cancel", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            loanPendingDelete?.let { loan ->
                AlertDialog(
                    onDismissRequest = { loanPendingDelete = null },
                    containerColor = if (AppBlueGlass) appGlassSurface() else Color(0xFFFFFBFC),
                    shape = RoundedCornerShape(24.dp),
                    title = { Text("Delete ${loan.lender}?", color = Color(0xFF172B4D), fontWeight = FontWeight.Bold) },
                    text = { Text("This permanently removes this loan, its saved EMI schedule and status records, and transactions linked to this loan. This cannot be undone.", color = Color(0xFF536782), fontSize = 13.sp) },
                    confirmButton = {
                        TextButton(onClick = {
                            val lenderKey = loan.lender.trim()
                            val onlyLoanForLender = loans.count { it.lender.equals(lenderKey, ignoreCase = true) } == 1
                            if (onlyLoanForLender) EmiReminderReceiver.cancelMonthly(context, loan.lender)
                            loans = loans.filterNot { it.id == loan.id }
                            transactions = transactions.filterNot { transaction ->
                                transaction.loanId == loan.id || (onlyLoanForLender && transaction.loanId.isBlank() && transaction.loanLender.equals(lenderKey, ignoreCase = true))
                            }
                            saveLoans(context, loans)
                            saveTransactions(context, transactions)
                            val prefs = context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
                            val editor = prefs.edit()
                            prefs.all.keys.filter { key -> onlyLoanForLender && (
                                key == "bank_schedule_${lenderKey}" ||
                                    key == "loan_document_metadata_${lenderKey}" ||
                                    key.startsWith("emi_status_${lenderKey}_") ||
                                    key.startsWith("emi_amount_${lenderKey}_") ||
                                    key.startsWith("emi_amount_paise_${lenderKey}_") ||
                                    key.startsWith("emi_rescheduled_${lenderKey}_")
                            ) }.forEach(editor::remove)
                            editor.apply()
                            financeScope.launch {
                                withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    val dao = LoanScheduleDatabase.get(context).loanScheduleDao()
                                    dao.deleteLoanSchedules(loan.id)
                                    dao.deleteLoanDocuments(loan.id)
                                    if (onlyLoanForLender) {
                                        dao.deleteLoanSchedules(lenderKey)
                                        dao.deleteLoanDocuments(lenderKey)
                                    }
                                }
                            }
                            loanPendingDelete = null
                        }) { Text("Delete loan", color = ExpenseRed, fontWeight = FontWeight.Bold) }
                    },
                    dismissButton = { TextButton(onClick = { loanPendingDelete = null }) { Text("Keep loan") } }
                )
            }
            loanToEdit?.let { loan ->
                EditLoanDialog(loan, onDismiss = { loanToEdit = null }) { edited ->
                    if (!edited.lender.equals(loan.lender, ignoreCase = true)) EmiReminderReceiver.cancelMonthly(context, loan.lender)
                    loans = loans.toMutableList().also { list -> val index = list.indexOfFirst { it === loan }; if (index >= 0) list[index] = edited }
                    saveLoans(context, loans)
                    loanToEdit = null
                }
            }
            if (showAdd) {
                AddTransactionDialog(
                    onDismiss = { showAdd = false },
                    initialIncome = showAddAsIncome,
                    categoryRefreshToken = categoryRefreshToken,
                    loans = loans,
                    onAddLoan = { newLoan ->
                        loans = listOf(newLoan) + loans
                        saveLoans(context, loans)
                    },
                    onSave = { title, amount, kind, category, date, paymentMethod, notes, tag, loanLender, emiDate, loanId ->
                        val isLoanReceipt = kind == "Loan received"
                        val isLoanRepayment = kind == "Loan repayment / EMI"
                        val isIncome = kind == "Income" || isLoanReceipt
                        val loan = loans.firstOrNull { it.id == loanId } ?: if (loanId.isBlank()) loans.singleOrNull { it.lender.equals(loanLender, ignoreCase = true) } else null
                        var principalReductionForTransaction = 0L
                        var interestPortionForTransaction = 0L
                        var paymentCountedForTransaction = false
                        var loanReceiptPrincipalAddedForTransaction = 0L
                        if (isLoanRepayment && loan != null) {
                            val prefs = context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
                            val recorded = transactions.filter {
                                it.transactionKind == "Loan repayment / EMI" &&
                                    (it.loanId == loan.id || (it.loanId.isBlank() && it.loanLender.equals(loan.lender, ignoreCase = true))) &&
                                    it.emiInstallmentDate == emiDate
                            }
                            val recordedAmount = recorded.sumOf { it.amount }
                            val recordedInterest = recorded.sumOf { it.loanInterestPortion }
                            val recordedPrincipal = recorded.sumOf { it.loanPrincipalReduction }
                            val meta = runCatching { JSONObject(prefs.getString("loan_document_metadata_${loan.lender}", "{}") ?: "{}") }.getOrDefault(JSONObject())
                            val isPaise = meta.optString("moneyUnit") == "PAISE"
                            val importedAmount = runCatching {
                                val rows = JSONArray(prefs.getString("bank_schedule_${loan.lender}", "[]") ?: "[]")
                                (0 until rows.length()).firstNotNullOfOrNull { i -> rows.getJSONObject(i).takeIf { it.optString("date") == emiDate }?.optLong("amount") }
                            }.getOrNull()
                            val scheduledPaise = when {
                                prefs.contains("emi_amount_paise_${loan.lender}_${emiDate}") -> prefs.getLong("emi_amount_paise_${loan.lender}_${emiDate}", 0L)
                                prefs.contains("emi_amount_${loan.lender}_${emiDate}") -> LoanMoney.rupeesToPaise(prefs.getLong("emi_amount_${loan.lender}_${emiDate}", 0L))
                                importedAmount != null && isPaise -> importedAmount
                                importedAmount != null -> LoanMoney.rupeesToPaise(importedAmount)
                                else -> LoanMoney.rupeesToPaise(loan.emi)
                            }
                            val fullPayment = LoanMoney.rupeesToPaise(Math.addExact(recordedAmount, amount)) >= scheduledPaise
                            val firstUnpaidDate = runCatching {
                                val raw = prefs.getString("bank_schedule_${loan.lender}", null)
                                val installmentDates = if (!raw.isNullOrBlank()) {
                                    val rows = JSONArray(raw)
                                    (0 until rows.length()).map { rows.getJSONObject(it).getString("date") }
                                } else {
                                    val first = parseScheduleDate(loan.due) ?: nextLoanDueDate(loan.due)
                                    val count = if (loan.totalPayments > 0L) loan.totalPayments.coerceIn(1L, 600L).toInt() else 60
                                    (0 until count).mapNotNull { i -> first?.plusMonths(i.toLong())?.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)) }
                                }
                                installmentDates.firstOrNull { prefs.getString("emi_status_${loan.lender}_${it}", null) != "Paid" }
                            }.getOrNull()
                            paymentCountedForTransaction = fullPayment && firstUnpaidDate == emiDate
                            val monthlyInterest = kotlin.math.round((loan.balance + recordedPrincipal).toDouble() * loan.annualRate.coerceAtLeast(0.0) / 1200.0).toLong()
                            interestPortionForTransaction = (monthlyInterest - recordedInterest).coerceAtLeast(0L).coerceAtMost(amount)
                            principalReductionForTransaction = (amount - interestPortionForTransaction).coerceAtLeast(0L).coerceAtMost(loan.balance)
                            if (fullPayment) prefs.edit().putString("emi_status_${loan.lender}_${emiDate}", "Paid").apply()
                            loans = loans.map { existing ->
                                if (existing.id == loan.id) existing.copy(
                                    balance = (existing.balance - principalReductionForTransaction).coerceAtLeast(0L),
                                    paymentsMade = if (paymentCountedForTransaction) existing.paymentsMade + 1L else existing.paymentsMade
                                ) else existing
                            }
                            saveLoans(context, loans)
                        } else if (isLoanReceipt && loan != null) {
                            loans = loans.map { existing ->
                                if (existing.id == loan.id) {
                                    val updatedPrincipal = if (existing.balance == 0L) maxOf(existing.originalPrincipal, amount) else existing.originalPrincipal + amount
                                    loanReceiptPrincipalAddedForTransaction = (updatedPrincipal - existing.originalPrincipal).coerceAtLeast(0L)
                                    existing.copy(balance = existing.balance + amount, originalPrincipal = updatedPrincipal)
                                } else existing
                            }
                            saveLoans(context, loans)
                        }
                        val displayCategory = when (kind) { "Loan received" -> "Loan received"; "Loan repayment / EMI" -> "Loan repayment"; else -> category }
                        transactions = TransactionCategoryLearning.apply(context, listOf(
                            Transaction(
                                title, displayCategory, date, amount, isIncome,
                                paymentMethod = paymentMethod, notes = notes, tag = tag,
                                loanLender = loanLender, emiInstallmentDate = emiDate, transactionKind = kind,
                                loanPrincipalReduction = principalReductionForTransaction,
                                loanInterestPortion = interestPortionForTransaction,
                                loanPaymentCounted = paymentCountedForTransaction,
                                loanAllocationRecorded = isLoanRepayment && loan != null,
                                loanReceiptPrincipalAdded = loanReceiptPrincipalAddedForTransaction,
                                loanId = loan?.id.orEmpty()
                            )
                        )) + transactions
                        saveTransactions(context, transactions)
                        showAdd = false
                    }
                )
            }
        }
        if (AppLockRuntime.isLocked) AppLockOverlay(context)
        }
    }
}

@Composable
private fun HomeScreen(
    income: Long,
    expenses: Long,
    transactions: List<Transaction>,
    monthTransactions: List<Transaction>,
    selectedMonth: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    onAll: () -> Unit,
    onAdd: (Boolean) -> Unit,
    onOpen: (String) -> Unit,
    onTransactionLongPress: (Transaction) -> Unit
) {
    var showMonthPicker by remember { mutableStateOf(false) }
    val monthIncome = monthTransactions.filter { it.income }.sumOf { it.amount }
    val monthExpenses = monthTransactions.filterNot { it.income }.sumOf { it.amount }
    val trackedBalance = transactions.sumOf { if (it.income) it.amount else -it.amount }
    val sixMonthNetTrend = (5 downTo 0).map { offset ->
        val month = selectedMonth.minusMonths(offset.toLong())
        transactions.filter { transaction ->
            parseScheduleDate(transaction.date)?.let { YearMonth.from(it) == month } == true
        }.sumOf { if (it.income) it.amount else -it.amount }
    }
    val monthLabel = selectedMonth.format(java.time.format.DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH))
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(appPageBrush()),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(selectedMonth.format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)).uppercase(Locale.ENGLISH), color = Muted, fontSize = 10.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
                    Text("Hello 👋", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Track. Plan. Grow.", color = Muted, fontSize = 11.sp)
                }
                IconButton(onClick = { onOpen("Settings") }, modifier = Modifier.size(42.dp).clip(CircleShape).background(Color(0xBFFFFFFF))) {
                    Icon(Icons.Default.Person, "Profile and settings", tint = Green)
                }
                IconButton(onClick = { onOpen("Notifications") }, modifier = Modifier.size(42.dp).clip(CircleShape).background(Color(0xBFFFFFFF))) {
                    Icon(Icons.Default.Notifications, "Notifications", tint = Green)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Overview", Modifier.weight(1f), color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Surface(onClick = { showMonthPicker = true }, shape = RoundedCornerShape(13.dp), color = appGlassSurface(), border = if (AppBlueGlass) androidx.compose.foundation.BorderStroke(1.dp, appGlassBorder()) else null) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(monthLabel, color = Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Icon(Icons.Default.ExpandMore, null, tint = Green, modifier = Modifier.size(17.dp))
                    }
                }
                IconButton(onClick = { onMonthChange(selectedMonth.minusMonths(1)) }, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.ChevronLeft, "Previous month", tint = Green) }
                IconButton(onClick = { onMonthChange(selectedMonth.plusMonths(1)) }, modifier = Modifier.size(34.dp)) { Icon(Icons.Default.ChevronRight, "Next month", tint = Green) }
            }
        }
        item { MoneyLogCashFlowHero(trackedBalance, sixMonthNetTrend) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CashFlowStatCard("Income", monthIncome, IncomeGreen, Color(0xFFBDF4E4), Icons.Default.ArrowDownward, Modifier.weight(1f))
                CashFlowStatCard("Expenses", monthExpenses, ExpenseRed, Color(0xFFFFD8E5), Icons.Default.ShoppingCart, Modifier.weight(1f))
            }
        }
        item {
            val homeExpenseCategories = monthTransactions.filterNot { it.income }
                .groupBy { it.category }
                .map { entry -> entry.key to entry.value.sumOf { it.amount } }
                .sortedByDescending { it.second }
            val homeExpenseTotal = homeExpenseCategories.sumOf { it.second }
            Card(
                colors = CardDefaults.cardColors(containerColor = appGlassSurface()),
                shape = RoundedCornerShape(24.dp),
                border = if (AppBlueGlass) androidx.compose.foundation.BorderStroke(1.dp, appGlassBorder()) else null,
                elevation = CardDefaults.cardElevation(defaultElevation = if (AppBlueGlass) 0.dp else 2.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Expense Breakdown", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text("Your expense breakdown for $monthLabel", color = Muted, fontSize = 11.sp)
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
                            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                                if (homeExpenseTotal > 0L) {
                                    var startAngle = -90f
                                    homeExpenseCategories.forEach { entry ->
                                        val sweep = entry.second.toFloat() / homeExpenseTotal.toFloat() * 360f
                                        drawArc(categoryColor(entry.first), startAngle, (sweep - 1.5f).coerceAtLeast(0f), false, style = Stroke(width = size.minDimension * .19f, cap = StrokeCap.Round))
                                        startAngle += sweep
                                    }
                                } else {
                                    drawArc(Mint, -90f, 360f, false, style = Stroke(width = size.minDimension * .19f, cap = StrokeCap.Round))
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Total spent", color = Muted, fontSize = 10.sp)
                                Text(Money.format(homeExpenseTotal), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            if (homeExpenseCategories.isEmpty()) {
                                Text("Add expenses to see your category breakdown.", color = Muted, fontSize = 11.sp)
                            } else {
                                homeExpenseCategories.take(5).forEach { (name, amount) ->
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Box(Modifier.size(7.dp).clip(CircleShape).background(categoryColor(name)))
                                        Text(name, modifier = Modifier.weight(1f), color = Ink, fontSize = 9.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                                        Text(Money.format(amount), color = Ink, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                                        Text("${if (homeExpenseTotal > 0L) amount * 100 / homeExpenseTotal else 0}%", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { onOpen("Reports") }) { Text("View report", color = if (AppBlueGlass) Color(0xFF1269D8) else Green) }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Quick Actions", modifier = Modifier.weight(1f), color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("See all →", Modifier.clickable { onOpen("Settings") }, color = Green, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        QuickAction("Add Transaction", Icons.Default.AddCircle, Modifier.weight(1f)) { onAdd(false) }
                        QuickAction("Set Budget", Icons.Default.Savings, Modifier.weight(1f)) { onOpen("Budgets") }
                        QuickAction("Money Notes", Icons.Default.Notes, Modifier.weight(1f)) { onOpen("Money Notes") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        QuickAction("Reports", Icons.Default.BarChart, Modifier.weight(1f)) { onOpen("Reports") }
                        QuickAction("Loans", Icons.Default.AccountBalance, Modifier.weight(1f)) { onOpen("Loans") }
                        QuickAction("Credit Cards", Icons.Default.CreditCard, Modifier.weight(1f)) { onOpen("Credit Cards") }
                    }
                }
            }
        }
        item { SectionHeading("Recent Transactions", "View All", onAll) }
        if (monthTransactions.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(20.dp), border = if (AppBlueGlass) androidx.compose.foundation.BorderStroke(1.dp, appGlassBorder()) else null) {
                    Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Icon(Icons.Default.ReceiptLong, null, tint = Muted, modifier = Modifier.size(28.dp))
                        Text("No transactions for $monthLabel", color = Ink, fontWeight = FontWeight.SemiBold)
                        Text("Add an income or expense to see it here.", color = Muted, fontSize = 12.sp)
                        Button(onClick = { onAdd(false) }, colors = ButtonDefaults.buttonColors(containerColor = Green), shape = RoundedCornerShape(14.dp)) { Text("Add transaction") }
                    }
                }
            }
        } else {
            items(monthTransactions.take(6), key = { transaction -> transactionKey(transaction) + transaction.hashCode() }) { transaction ->
                TransactionRow(transaction, onLongPress = { onTransactionLongPress(transaction) })
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onOpen("Budgets") }) { Icon(Icons.Default.PieChart, null, modifier = Modifier.size(16.dp)); Text("Budgets") }
                TextButton(onClick = { onOpen("Loans") }) { Icon(Icons.Default.AccountBalance, null, modifier = Modifier.size(16.dp)); Text("Loans") }
            }
        }
    }
    if (showMonthPicker) {
        var monthGridYear by remember(showMonthPicker) { mutableIntStateOf(selectedMonth.year) }
        AlertDialog(
            onDismissRequest = { showMonthPicker = false },
            containerColor = if (AppBlueGlass) Color(0xEAF5FCFF) else MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Choose month", color = Ink, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Select a month to view", color = Muted, fontSize = 13.sp)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        IconButton(onClick = { monthGridYear-- }) { Icon(Icons.Default.ChevronLeft, "Previous year", tint = Green) }
                        Text(monthGridYear.toString(), color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { monthGridYear++ }) { Icon(Icons.Default.ChevronRight, "Next year", tint = Green) }
                    }
                    (0..3).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            (0..2).forEach { col ->
                                val month = java.time.Month.of(row * 3 + col + 1)
                                val target = YearMonth.of(monthGridYear, month)
                                val selected = target == selectedMonth
                                Surface(
                                    onClick = { onMonthChange(target); showMonthPicker = false },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) Color(0xFF167DE5) else Color.White.copy(alpha = if (AppBlueGlass) .62f else 1f),
                                    border = if (!selected && AppBlueGlass) androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = .9f)) else null
                                ) {
                                    Box(Modifier.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                                        Text(month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), color = if (selected) Color.White else Ink, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onMonthChange(YearMonth.now()); showMonthPicker = false }) { Text("This month", color = Green) }
                        TextButton(onClick = { showMonthPicker = false }) { Text("Cancel", color = Muted) }
                    }
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
private fun CashFlowStatCard(title: String, amount: Long, accent: Color, tint: Color, icon: ImageVector, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = appCardSurface(Color.White)),
        shape = RoundedCornerShape(19.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (AppBlueGlass) 5.dp else 1.dp),
        border = if (AppBlueGlass) androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = .82f)) else null
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(tint), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                Text(Money.format(amount), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                Text("This month", color = accent, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun MoneyLogCashFlowHero(trackedBalance: Long, trend: List<Long>) {
    val latestNet = trend.lastOrNull() ?: 0L
    val previousNet = trend.getOrNull(trend.lastIndex - 1) ?: latestNet
    val movement = latestNet - previousNet
    val movementLabel = when {
        trend.size < 2 -> "Your recorded money at a glance"
        movement > 0L -> "+${Money.format(movement)} vs previous month"
        movement < 0L -> "−${Money.format(kotlin.math.abs(movement))} vs previous month"
        else -> "No change vs previous month"
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF167DE5))
    ) {
        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF04C6EF), Color(0xFF167DE5), Color(0xFF7154EC)))).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("TOTAL BALANCE", color = Color.White.copy(alpha = .88f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text("Recorded transaction balance", color = Color.White.copy(alpha = .8f), fontSize = 11.sp)
                }
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .18f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.AccountBalanceWallet, null, tint = Color.White, modifier = Modifier.size(23.dp))
                }
            }
            Text((if (trackedBalance < 0L) "−" else "") + Money.format(kotlin.math.abs(trackedBalance)), color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(if (movement >= 0L) Icons.Default.TrendingUp else Icons.Default.TrendingDown, null, tint = if (movement >= 0L) Color(0xFFB9F5E3) else Color(0xFFFFD5E2), modifier = Modifier.size(14.dp))
                Text(movementLabel, color = Color.White.copy(alpha = .9f), fontSize = 10.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun BudgetFlowMiniChart(spent: Long, budget: Long, categories: List<Pair<String, Long>>) {
    val topCategories = categories.take(3)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("CATEGORY BREAKDOWN", modifier = Modifier.weight(1f), color = Purple, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
            Text(if (budget > 0L) "${(spent.toDouble() / budget * 100).toInt().coerceAtLeast(0)}% of budget" else "No limits set", color = Muted, fontSize = 10.sp)
        }
        if (topCategories.isEmpty()) {
            Text("Add expenses to see your category flow.", color = Muted, fontSize = 11.sp)
        } else {
            androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(92.dp)) {
                val centerY = size.height / 2f
                topCategories.forEachIndexed { index, entry ->
                    val targetY = size.height * (index + 1).toFloat() / (topCategories.size + 1)
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(size.width * .04f, centerY)
                        cubicTo(size.width * .36f, centerY, size.width * .44f, targetY, size.width * .93f, targetY)
                    }
                    val share = entry.second.toFloat() / spent.coerceAtLeast(1L).toFloat()
                    drawPath(path, categoryColor(entry.first).copy(alpha = .48f), style = Stroke(width = (7f + 18f * share).coerceIn(7f, 25f), cap = StrokeCap.Round))
                }
            }
            topCategories.forEach { (name, amount) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(categoryColor(name)))
                    Spacer(Modifier.width(8.dp))
                    Text(name, Modifier.weight(1f), color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    Text(if (budget > 0L) "${amount * 100 / budget.coerceAtLeast(1L)}% of budget" else "—", color = Muted, fontSize = 10.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(Money.format(amount), color = categoryColor(name), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MonthlyIncomeBreakdownCard(totalIncome: Long, categories: List<Pair<String, Long>>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = appGlassSurface()),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Income breakdown", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Where this month's income came from", color = Muted, fontSize = 10.sp)
                }
                Surface(color = IncomeTint, shape = RoundedCornerShape(50)) {
                    Text("INCOME", Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = IncomeGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        if (totalIncome > 0L && categories.isNotEmpty()) {
                            var angle = -90f
                            categories.forEach { (name, amount) ->
                                val sweep = amount.toFloat() / totalIncome.toFloat() * 360f
                                drawArc(categoryColor(name), angle, (sweep - 1.8f).coerceAtLeast(0f), false, style = Stroke(width = size.minDimension * .17f, cap = StrokeCap.Round))
                                angle += sweep
                            }
                        } else {
                            drawArc(Mint, -90f, 360f, false, style = Stroke(width = size.minDimension * .17f, cap = StrokeCap.Round))
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Earned", color = Muted, fontSize = 10.sp)
                        Text(Money.format(totalIncome), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                        Text("this month", color = Muted, fontSize = 9.sp)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    if (categories.isEmpty()) Text("Record income to see your sources here.", color = Muted, fontSize = 11.sp)
                    categories.take(5).forEach { (name, amount) ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(categoryColor(name)))
                            Spacer(Modifier.width(7.dp))
                            Column(Modifier.weight(1f)) {
                                Text(name, color = Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text(if (totalIncome > 0L) "${amount * 100 / totalIncome}% of income" else "0% of income", color = Muted, fontSize = 9.sp)
                            }
                            Text("+${Money.format(amount)}", color = Teal, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassBottomNavItem(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val selectedTint = if (AppBlueGlass) Color(0xFF1269D8) else Green
    val unselectedTint = if (AppBlueGlass) Color(0xFF55739C) else Muted
    Column(
        modifier.fillMaxHeight().clip(RoundedCornerShape(15.dp)).clickable(onClick = onClick).padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) selectedTint else unselectedTint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, color = if (selected) selectedTint else unselectedTint, fontSize = 9.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val tint = when (label) { "Add expense" -> ExpenseTint; "Add income" -> IncomeTint; else -> LavenderTint }
    val accent = when (label) { "Add expense" -> ExpenseRed; "Add income" -> IncomeGreen; else -> Purple }
    Card(
        modifier = modifier.height(108.dp).clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = appCardSurface(tint)),
        shape = RoundedCornerShape(17.dp),
        border = if (AppBlueGlass) androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = .72f)) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (AppBlueGlass) 5.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                label,
                color = Ink,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                minLines = 2,
                lineHeight = 14.sp
            )
        }
    }
}

@Composable
private fun SectionHeading(title: String, action: String, onClick: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), fontSize = 18.sp, color = Ink, fontWeight = FontWeight.Bold)
        Text(action, Modifier.clickable { onClick() }, color = Green, fontSize = 12.sp)
    }
}

@Composable
private fun TransactionRow(transaction: Transaction, onLongPress: () -> Unit = {}) {
    val context = LocalContext.current
    val categoryTintColor = categoryColor(transaction.category)
    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp)).combinedClickable(onClick = onLongPress, onLongClick = onLongPress).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(categoryTint(transaction.category)), contentAlignment = Alignment.Center) {
            FinanceIconDisplay(
                savedFinanceIconKey(context, "category", transaction.category),
                categoryTintColor,
                Modifier.size(23.dp)
            )
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(transaction.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1)
            Text("${transaction.category} · ${transaction.date}", color = Muted, fontSize = 11.sp, maxLines = 1)
        }
        Text((if (transaction.income) "+" else "−") + Money.format(transaction.amount), color = if (transaction.income) IncomeGreen else ExpenseRed, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
private fun ActivityScreen(transactions: List<Transaction>, onTransactionLongPress: (Transaction) -> Unit) {
    var filter by remember { mutableStateOf("All") }
    var query by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("All categories") }
    var categoryMenu by remember { mutableStateOf(false) }
    val availableCategories = listOf("All categories") + transactions.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    val visible = transactions
        .filter { filter == "All" || (filter == "Income" && it.income) || (filter == "Expense" && !it.income) }
        .filter { categoryFilter == "All categories" || it.category == categoryFilter }
        .filter { query.isBlank() || listOf(it.title, it.category, it.source, it.notes, it.date).any { field -> field.contains(query.trim(), ignoreCase = true) } }
    val grouped = visible.groupBy { it.date }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(appPageBrush()),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    "Transactions",
                    fontSize = 30.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp
                )
                Text(
                    "Every income and expense, all in one place",
                    color = Color.White.copy(alpha = 0.96f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search transactions") },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = Muted) },
                trailingIcon = { if (query.isNotBlank()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Clear search") } },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White,
                    unfocusedBorderColor = Color(0xFFE5E6F0)
                )
            )
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    OutlinedButton(
                        onClick = { categoryMenu = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Icon(Icons.Default.FilterList, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(categoryFilter, maxLines = 1, fontSize = 12.sp)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.ExpandMore, null, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                        availableCategories.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                leadingIcon = { if (categoryFilter == option) Icon(Icons.Default.Check, null, tint = Green) },
                                onClick = { categoryFilter = option; categoryMenu = false }
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("${visible.size} found", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().height(50.dp).background(LavenderTint, RoundedCornerShape(18.dp)).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("All", "Income", "Expense").forEach { choice ->
                    val selected = filter == choice
                    val tint = when (choice) { "Income" -> IncomeGreen; "Expense" -> ExpenseRed; else -> Green }
                    Row(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(14.dp))
                            .background(if (selected) Color.White else Color.Transparent)
                            .clickable { filter = choice },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (choice != "All") {
                            Icon(if (choice == "Income") Icons.Default.TrendingUp else Icons.Default.TrendingDown, null, tint = if (selected) tint else Muted, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(choice, color = if (selected) tint else Muted, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }
        if (visible.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.fillMaxWidth().padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.ReceiptLong, null, tint = Muted, modifier = Modifier.size(34.dp))
                        Text("No transactions found", color = Ink, fontWeight = FontWeight.SemiBold)
                        Text("Try another search or change your filters.", color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                        if (query.isNotBlank() || categoryFilter != "All categories" || filter != "All") {
                            TextButton(onClick = { query = ""; categoryFilter = "All categories"; filter = "All" }) { Text("Clear filters") }
                        }
                    }
                }
            }
        }
        grouped.forEach { (date, rows) ->
            item(key = "date-$date") {
                Row(Modifier.fillMaxWidth().padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(date, color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.width(8.dp))
                    HorizontalDivider(Modifier.weight(1f), color = Color(0xFFE7E8F1))
                }
            }
            items(rows, key = { transaction -> transactionKey(transaction) + transaction.hashCode() }) { transaction ->
                TransactionRow(transaction, onLongPress = { onTransactionLongPress(transaction) })
            }
        }
        if (visible.isNotEmpty()) {
            item { Text("Tip: tap or long-press a transaction for available actions.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(vertical = 4.dp)) }
        }
    }
}

@Composable
private fun ReportsScreen(
    income: Long,
    expenses: Long,
    transactions: List<Transaction>,
    allTransactions: List<Transaction>,
    selectedMonth: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    onTransactionClick: (Transaction) -> Unit
) {
    var reportView by remember { mutableStateOf("Total") }
    var searchQuery by remember { mutableStateOf("") }
    var showNotifications by remember { mutableStateOf(false) }
    var showAllCategories by remember { mutableStateOf(false) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var showMoreReports by remember { mutableStateOf(false) }
    var showReportCalendarPicker by remember { mutableStateOf(false) }
    var selectedReportDate by remember { mutableStateOf(selectedMonth.atDay(1).toString()) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var categoryDetailTab by remember { mutableIntStateOf(0) }
    val categories = transactions.filterNot { it.income }.groupBy { it.category }
        .map { it.key to it.value.sumOf { transaction -> transaction.amount } }.sortedByDescending { it.second }
    val totalSpend = categories.sumOf { it.second }
    val tagTotals = transactions.flatMap { transaction ->
        Regex("#([\\p{L}\\p{N}_-]+)").findAll(transaction.notes).map { it.groupValues[1] to transaction.amount }.toList()
    }.groupBy { it.first }.mapValues { entry -> entry.value.sumOf { it.second } }.toList().sortedByDescending { it.second }
    val views = listOf("Total", "Trends", "By category")
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(appPageBrush()),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Ink, modifier = Modifier.size(24.dp).clip(CircleShape).clickable(onClick = onBack).padding(2.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Monthly Report", fontSize = 23.sp, color = Ink, fontWeight = FontWeight.Bold)
                    Box {
                        Row(
                            Modifier.clip(RoundedCornerShape(10.dp)).clickable { showMonthMenu = true }.padding(horizontal = 2.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(selectedMonth.format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy")), color = Muted, fontSize = 14.sp)
                            Icon(Icons.Default.ExpandMore, contentDescription = "Select month", tint = Color(0xFF49688F), modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(
                            expanded = showMonthMenu,
                            onDismissRequest = { showMonthMenu = false },
                            modifier = Modifier.heightIn(max = 360.dp).background(MaterialTheme.colorScheme.surface)
                        ) {
                            (0..23).map { selectedMonth.plusMonths(12L - it) }.sortedDescending().forEach { month ->
                                DropdownMenuItem(
                                    text = { Text(month.format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy")), color = if (month == selectedMonth) Green else Ink, fontWeight = if (month == selectedMonth) FontWeight.Bold else FontWeight.Normal) },
                                    onClick = { onMonthChange(month); showMonthMenu = false },
                                    leadingIcon = if (month == selectedMonth) ({ Icon(Icons.Default.Check, null, tint = Green) }) else null
                                )
                            }
                        }
                    }
                }
                IconButton(onClick = { showAllCategories = true }) {
                    Icon(Icons.Default.Search, contentDescription = "Show all categories", tint = Ink)
                }
                Box {
                    IconButton(onClick = { showNotifications = true }) {
                        Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = Ink)
                    }
                    Box(Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 7.dp).size(7.dp).background(Color(0xFFEF4444), CircleShape))
                }
                Box {
                    IconButton(onClick = { showMoreReports = true }) {
                        Icon(Icons.Default.MoreHoriz, contentDescription = "More report views", tint = Ink)
                    }
                    DropdownMenu(expanded = showMoreReports, onDismissRequest = { showMoreReports = false }) {
                        DropdownMenuItem(
                            text = { Text("Calendar") },
                            leadingIcon = { Icon(Icons.Default.CalendarToday, null) },
                            onClick = { reportView = "Calendar"; showMoreReports = false; showReportCalendarPicker = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Categories") },
                            leadingIcon = { Icon(Icons.Default.Category, null) },
                            onClick = { reportView = "By category"; showMoreReports = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Tags") },
                            leadingIcon = { Icon(Icons.Default.LocalOffer, null) },
                            onClick = { reportView = "By tag"; showMoreReports = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Money Notes") },
                            leadingIcon = { Icon(Icons.Default.Notes, null) },
                            onClick = { showMoreReports = false; onOpen("Money Notes") }
                        )
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(24.dp)).padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                views.forEach { view ->
                    val label = when (view) { "Total" -> "Overview"; "By category" -> "Insights"; else -> view }
                    val tabIcon = when (view) {
                        "Calendar" -> Icons.Default.CalendarToday
                        "By category" -> Icons.Default.Insights
                        "By tag" -> Icons.Default.LocalOffer
                        "Trends" -> Icons.Default.TrendingUp
                        else -> Icons.Default.Functions
                    }
                    Row(
                        Modifier.weight(1f).clip(RoundedCornerShape(22.dp))
                            .background(if (reportView == view) Purple else Color.Transparent)
                            .clickable { reportView = view }
                            .padding(vertical = 14.dp, horizontal = 3.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(tabIcon, contentDescription = null, modifier = Modifier.size(17.dp), tint = if (reportView == view) Color.White else Color(0xFF49688F))
                        Spacer(Modifier.width(4.dp))
                        Text(label, fontSize = 11.sp, maxLines = 1, color = if (reportView == view) Color.White else Ink, fontWeight = if (reportView == view) FontWeight.SemiBold else FontWeight.Medium)
                    }
                }
            }
        }
        if (reportView == "Overview" || reportView == "Total") {
            item { ReportsTrendCard(allTransactions, selectedMonth) }
            item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Income", Money.format(income), Modifier.weight(1f).heightIn(min = 82.dp), IncomeTint, IncomeGreen)
                MetricCard("Expenses", Money.format(expenses), Modifier.weight(1f).heightIn(min = 82.dp), ExpenseTint, ExpenseRed)
            } }
            item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Net savings", Money.format(income - expenses), Modifier.weight(1f).heightIn(min = 82.dp), LavenderTint, Purple)
                MetricCard("Transactions", transactions.size.toString(), Modifier.weight(1f).heightIn(min = 82.dp), SkyTint, Blue)
            } }
        }
        if (reportView == "Overview" || reportView == "Total") {
            item { Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = appGlassSurface()),
                shape = RoundedCornerShape(20.dp),
                border = if (AppBlueGlass) androidx.compose.foundation.BorderStroke(1.dp, appGlassBorder()) else null,
                elevation = CardDefaults.cardElevation(defaultElevation = if (AppBlueGlass) 0.dp else 1.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Top spending category", color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    if (categories.isEmpty()) Text("No expenses recorded this month.", color = Muted)
                    else {
                        val top = categories.first()
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { selectedCategory = top.first }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(42.dp).background(categoryTint(top.first), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.TrendingUp, null, tint = categoryColor(top.first))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(top.first, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, softWrap = false)
                                Text(if (totalSpend > 0L) "${top.second * 100 / totalSpend}% of expenses" else "0%", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                            Text(Money.format(top.second), color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }
            } }
        }
        if (reportView == "Trends") {
            item { ReportsTrendCard(allTransactions, selectedMonth, showMonthLabels = true) }
            item { InfoCard("Monthly cash flow", "Compare recorded income and expenses across recent months. Change the month above to move the reporting window.", Icons.Default.Insights) }
        }
        if (reportView == "Calendar") {
            val selectedDate = runCatching { java.time.LocalDate.parse(selectedReportDate) }.getOrDefault(selectedMonth.atDay(1))
            val selectedDateTransactions = allTransactions.filter { transactionDateOrNull(it) == selectedDate }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(22.dp), border = if (AppBlueGlass) androidx.compose.foundation.BorderStroke(1.dp, appGlassBorder()) else null, elevation = CardDefaults.cardElevation(defaultElevation = if (AppBlueGlass) 0.dp else 2.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Transactions by date", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(appCardSurface(SkyTint)).clickable { showReportCalendarPicker = true }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarMonth, null, tint = Green)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Selected date", color = Muted, fontSize = 11.sp)
                                Text(selectedDate.format(java.time.format.DateTimeFormatter.ofPattern("EEE, d MMMM yyyy")), color = Ink, fontWeight = FontWeight.SemiBold)
                            }
                            Icon(Icons.Default.ExpandMore, "Choose date", tint = Green)
                        }
                        val dayIncome = selectedDateTransactions.filter { it.income }.sumOf { it.amount }
                        val dayExpenses = selectedDateTransactions.filterNot { it.income }.sumOf { it.amount }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricCard("Income", Money.format(dayIncome), Modifier.weight(1f), IncomeTint, IncomeGreen)
                            MetricCard("Expenses", Money.format(dayExpenses), Modifier.weight(1f), ExpenseTint, ExpenseRed)
                        }
                        Text("${selectedDateTransactions.size} transaction(s)", color = Ink, fontWeight = FontWeight.Bold)
                        if (selectedDateTransactions.isEmpty()) {
                            Text("No transactions recorded for this date. Choose another date from the calendar.", color = Muted, fontSize = 12.sp)
                        } else {
                            selectedDateTransactions.forEach { transaction ->
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(appCardSurface(Color.White.copy(alpha = .72f))).clickable { onTransactionClick(transaction) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(Modifier.size(38.dp).clip(CircleShape).background((if (transaction.income) IncomeGreen else ExpenseRed).copy(alpha = .12f)), contentAlignment = Alignment.Center) {
                                        Icon(if (transaction.income) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward, null, tint = if (transaction.income) IncomeGreen else ExpenseRed)
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(transaction.title, color = Ink, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                        Text(transaction.category + " · " + if (transaction.income) "Income" else "Expense", color = Muted, fontSize = 11.sp)
                                    }
                                    Text((if (transaction.income) "+" else "−") + Money.format(transaction.amount), color = if (transaction.income) IncomeGreen else ExpenseRed, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            if (showReportCalendarPicker) {
                GlassCalendarDialog(initialDate = selectedReportDate, accent = Green, transactionDates = allTransactions.mapNotNull { transactionDateOrNull(it)?.toString() }.toSet(), selectImmediatelyOnTap = true, onDismiss = { showReportCalendarPicker = false }, onSelect = { selectedReportDate = it; showReportCalendarPicker = false })
            }
        }
        if (reportView == "By category") {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReportMetricCard("Income", Money.format(income), Icons.Default.AccountBalanceWallet, Modifier.weight(1f), Color(0xFFE3F9ED), Color(0xFF00A86B))
                    ReportMetricCard("Expense", Money.format(expenses), Icons.Default.CreditCard, Modifier.weight(1f), Color(0xFFFFEBEB), Color(0xFFFD3C65))
                    ReportMetricCard("Savings", Money.format(income - expenses), Icons.Default.Savings, Modifier.weight(1f), Color(0xFFE6F0FF), Color(0xFF0066FF))
                }
            }
            item { Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Spending by category", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.weight(0.86f), contentAlignment = Alignment.Center) {
                            androidx.compose.foundation.Canvas(Modifier.size(126.dp)) {
                                if (totalSpend > 0L) {
                                    var startAngle = -90f
                                    categories.forEach { entry ->
                                        val sweep = entry.second.toFloat() / totalSpend * 360f
                                        drawArc(categoryColor(entry.first), startAngle, sweep, false, style = Stroke(width = size.minDimension * .22f))
                                        startAngle += sweep
                                    }
                                } else drawArc(Mint, 0f, 360f, false, style = Stroke(width = size.minDimension * .22f))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Total Expense", color = Color(0xFF8094B0), fontSize = 11.sp)
                                Text(Money.format(totalSpend), color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            }
                        }
                        Column(Modifier.weight(1.14f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (categories.isEmpty()) Text("No category totals yet.", color = Muted, fontSize = 12.sp)
                            categories.take(7).forEach { (category, amount) ->
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { selectedCategory = category }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Box(Modifier.size(8.dp).background(categoryColor(category), CircleShape))
                                    Text(category, modifier = Modifier.weight(1f), color = Color(0xFF173D70), fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                                    Text(if (totalSpend > 0L) "${amount * 100 / totalSpend}%" else "0%", color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            } }
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    placeholder = { Text("Search categories...", fontSize = 13.sp, color = Color(0xFF8094B0)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF8094B0)) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Color(0xFFF4F8FD),
                        focusedContainerColor = Color.White,
                        unfocusedBorderColor = Color(0xFFDCE9F8),
                        focusedBorderColor = Color(0xFF6258F5)
                    )
                )
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Top Spending Categories", modifier = Modifier.weight(1f), color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    TextButton(onClick = { showAllCategories = !showAllCategories }) {
                        Text(if (showAllCategories) "Show less  →" else "See all  →", color = Color(0xFF6258F5), fontSize = 12.sp)
                    }
                }
            }
            item { Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    val filteredCategories = categories.filter { it.first.contains(searchQuery, ignoreCase = true) }
                    val visibleCategories = if (showAllCategories) filteredCategories else filteredCategories.take(5)
                    if (visibleCategories.isEmpty()) {
                        Text(if (searchQuery.isBlank()) "No expenses recorded this month yet." else "No matching categories.", color = Muted, fontSize = 12.sp)
                    }
                    visibleCategories.forEachIndexed { index, (category, amount) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { selectedCategory = category }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(Modifier.size(30.dp).background(Color(0xFFEAF2FC), CircleShape), contentAlignment = Alignment.Center) {
                                Text("${index + 1}", color = Color(0xFF173D70), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            }
                            Box(Modifier.size(44.dp).background(categoryColor(category), CircleShape), contentAlignment = Alignment.Center) {
                                Icon(
                                    when {
                                        category.contains("food", true) || category.contains("grocer", true) -> Icons.Default.Restaurant
                                        category.contains("transport", true) || category.contains("travel", true) -> Icons.Default.DirectionsCar
                                        category.contains("bill", true) || category.contains("utilit", true) || category.contains("home", true) -> Icons.Default.Home
                                        category.contains("shop", true) -> Icons.Default.ShoppingBag
                                        category.contains("entertain", true) -> Icons.Default.ConfirmationNumber
                                        category.contains("health", true) || category.contains("fitness", true) -> Icons.Default.Favorite
                                        else -> Icons.Default.MoreHoriz
                                    },
                                    contentDescription = category, tint = Color.White
                                )
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(category, color = Color(0xFF0E1C36), fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                                Text(if (totalSpend > 0L) "${amount * 100 / totalSpend}% of expenses" else "0% of expenses", color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                            }
                            Text(Money.format(amount), color = Color(0xFF0E1C36), fontWeight = FontWeight.SemiBold, fontSize = 11.sp, maxLines = 1, softWrap = false)
                            Text(if (totalSpend > 0L) "${amount * 100 / totalSpend}%" else "0%", color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                            Icon(Icons.Default.ChevronRight, contentDescription = "Open category", tint = Muted, modifier = Modifier.size(16.dp))
                        }
                        if (index < visibleCategories.lastIndex) HorizontalDivider(color = Page)
                    }
                }
            } }
        }
        if (reportView == "By tag") {
            item { Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Totals by tag", color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    if (tagTotals.isEmpty()) Text("No tags yet. Add hashtags to transaction notes, for example #home, #travel or #work.", color = Muted, fontSize = 12.sp)
                    tagTotals.forEach { (tag, amount) ->
                        Row(Modifier.fillMaxWidth().background(categoryTint(tag), RoundedCornerShape(12.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Label, null, tint = categoryColor(tag))
                            Spacer(Modifier.width(8.dp))
                            Text("#$tag", Modifier.weight(1f), color = Ink)
                            Text(Money.format(amount), color = Ink, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } }
        }
        if (reportView == "Total") {
            item { Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = appGlassSurface()),
                shape = RoundedCornerShape(20.dp),
                border = if (AppBlueGlass) androidx.compose.foundation.BorderStroke(1.dp, appGlassBorder()) else null,
                elevation = CardDefaults.cardElevation(defaultElevation = if (AppBlueGlass) 0.dp else 1.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Monthly totals", color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    listOf(Triple("Total income", income, IncomeGreen), Triple("Total expenses", expenses, ExpenseRed), Triple("Net savings", income - expenses, Purple)).forEach { row ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 54.dp).background(categoryTint(row.first), RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(row.first, Modifier.weight(1f), color = Ink, fontSize = 14.sp)
                            Text(Money.format(row.second), color = row.third, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }
            } }
        }
    }
    selectedCategory?.let { category ->
        val categoryTransactions = transactions.filter { !it.income && it.category == category }
        val categoryTotal = categoryTransactions.sumOf { it.amount }
        val categoryShare = if (totalSpend > 0L) categoryTotal * 100 / totalSpend else 0L
        val averageSpend = if (categoryTransactions.isNotEmpty()) categoryTotal / categoryTransactions.size else 0L
        val topPlaces = categoryTransactions.groupBy { it.title.ifBlank { "Other" } }
            .map { it.key to it.value.sumOf { transaction -> transaction.amount } }
            .sortedByDescending { it.second }.take(4)
        AlertDialog(
            onDismissRequest = { selectedCategory = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(44.dp).background(categoryColor(category), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                            Icon(
                                if (category.contains("food", true) || category.contains("dining", true) || category.contains("grocer", true)) Icons.Default.Restaurant
                                else if (category.contains("transport", true) || category.contains("travel", true)) Icons.Default.DirectionsCar
                                else Icons.Default.Category,
                                contentDescription = null, tint = Color.White
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(category, color = Ink, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                            Text("${Money.format(categoryTotal)}", color = Ink, fontWeight = FontWeight.Bold, fontSize = 23.sp)
                            Text("${categoryShare}% of total expenses", color = Muted, fontSize = 12.sp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = appCardSurface(Color(0xFFF1F6FC))), shape = RoundedCornerShape(12.dp)) {
                            Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                Text("Transactions", color = Muted, fontSize = 11.sp)
                                Text("${categoryTransactions.size}", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            }
                        }
                        Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = appCardSurface(Color(0xFFF1F6FC))), shape = RoundedCornerShape(12.dp)) {
                            Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                Text("Avg. per transaction", color = Muted, fontSize = 11.sp)
                                Text(Money.format(averageSpend), color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            }
                        }
                    }
                }
            },
            text = {
                Column(Modifier.heightIn(max = 420.dp)) {
                    TabRow(
                        selectedTabIndex = categoryDetailTab,
                        containerColor = Color(0xFFEAF2F8),
                        contentColor = Color(0xFF087F68),
                        indicator = {}
                    ) {
                        Tab(selected = categoryDetailTab == 0, onClick = { categoryDetailTab = 0 }, text = { Text("Transactions", fontSize = 12.sp) })
                        Tab(selected = categoryDetailTab == 1, onClick = { categoryDetailTab = 1 }, text = { Text("Insights", fontSize = 12.sp) })
                    }
                    Spacer(Modifier.height(10.dp))
                    if (categoryDetailTab == 0) {
                        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (categoryTransactions.isEmpty()) {
                                Text("No transactions in this category for the selected month.", color = Muted, fontSize = 12.sp)
                            } else {
                                categoryTransactions.take(8).forEach { transaction ->
                                    TransactionRow(transaction, onLongPress = { onTransactionClick(transaction); selectedCategory = null; categoryDetailTab = 0 })
                                }
                                if (categoryTransactions.size > 8) {
                                    Text("Showing 8 of ${categoryTransactions.size} transactions", color = Muted, fontSize = 11.sp)
                                }
                            }
                        }
                    } else {
                        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(Color(0xFFE9F8F3))), shape = RoundedCornerShape(14.dp)) {
                                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.Lightbulb, contentDescription = null, tint = Color(0xFF07866D))
                                        Text("Spending insights", color = Ink, fontWeight = FontWeight.Bold)
                                    }
                                    Text("You spent ${categoryShare}% of your recorded expenses in $category.", color = Ink, fontSize = 12.sp)
                                    Text("${categoryTransactions.size} transactions · average ${Money.format(averageSpend)} each", color = Muted, fontSize = 12.sp)
                                }
                            }
                            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(14.dp)) {
                                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Top spending places", color = Ink, fontWeight = FontWeight.Bold)
                                    if (topPlaces.isEmpty()) {
                                        Text("Add transactions to see your top spending places.", color = Muted, fontSize = 12.sp)
                                    } else {
                                        topPlaces.forEach { place ->
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(place.first, Modifier.weight(1f), color = Ink, fontSize = 12.sp, maxLines = 1)
                                                    Text(Money.format(place.second), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                                }
                                                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFFEAF0F6))) {
                                                    Box(Modifier.fillMaxWidth(if (categoryTotal > 0L) place.second.toFloat() / categoryTotal else 0f).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(categoryColor(category)))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(Color(0xFFF0EEFF))), shape = RoundedCornerShape(14.dp)) {
                                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFF6558D3))
                                        Text("Suggestions", color = Ink, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        if (categoryTransactions.size >= 8) "Review your most frequent purchases and set a monthly limit for $category."
                                        else "Keep recording purchases in $category to build a more useful spending pattern.",
                                        color = Ink, fontSize = 12.sp
                                    )
                                    Text(
                                        if (averageSpend > 0L) "Your average transaction is ${Money.format(averageSpend)}. Compare similar purchases and look for lower-cost alternatives."
                                        else "Once transactions are recorded, MoneyLog can suggest practical ways to save.",
                                        color = Ink, fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedCategory = null; categoryDetailTab = 0 }) { Text("Done") } }
        )
    }
    if (showNotifications) {
        val notificationAccent = Color(0xFF5948F5)
        AlertDialog(
            onDismissRequest = { showNotifications = false },
            shape = RoundedCornerShape(30.dp),
            containerColor = if (AppBlueGlass) appGlassSurface() else Color(0xFFFCFBFF),
            title = {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(100.dp).clip(CircleShape).background(Color(0xFFECEAFF)), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(76.dp).clip(CircleShape).background(Color(0xFFDCD8FF)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Notifications, contentDescription = null, tint = notificationAccent, modifier = Modifier.size(42.dp))
                        }
                    }
                    Text("Notifications", color = Color(0xFF151B3D), fontWeight = FontWeight.Bold, fontSize = 24.sp)
                }
            },
            text = {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Text("You're all caught up. New reminders and alerts will appear here when available.", color = Color(0xFF66718F), fontSize = 14.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
                    Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(Color(0xFFEFF0FF))), shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Box(Modifier.size(46.dp).clip(CircleShape).background(notificationAccent), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                            Text("All clear!", color = Color(0xFF20264A), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("No new notifications at the moment.", color = Color(0xFF66718F), fontSize = 12.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showNotifications = false }, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = notificationAccent, contentColor = Color.White)) {
                    Text("OK", fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun ReportMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color,
    accent: Color
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = appCardSurface(tint)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                }
                Text(title, color = accent, fontSize = 11.sp, maxLines = 1, softWrap = false)
            }
            Text(
                value,
                modifier = Modifier.fillMaxWidth(),
                color = accent,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier, tint: Color = Color.White, valueColor: Color = Green) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = appCardSurface(tint)), shape = RoundedCornerShape(17.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = Muted)
            Text(value, color = valueColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}

@Composable
private fun ReportsTrendCard(allTransactions: List<Transaction>, selectedMonth: YearMonth, showMonthLabels: Boolean = false) {
    val chartContext = LocalContext.current
    val chartPreferences = remember { chartContext.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE) }
    var chartStyle by remember { mutableStateOf("Area") }
    val months = (5 downTo 0).map { selectedMonth.minusMonths(it.toLong()) }
    val monthlyIncome = months.map { month ->
        allTransactions.filter { transaction -> parseScheduleDate(transaction.date)?.let { YearMonth.from(it) == month } == true && transaction.income }.sumOf { it.amount }
    }
    val monthlyExpenses = months.map { month ->
        allTransactions.filter { transaction -> parseScheduleDate(transaction.date)?.let { YearMonth.from(it) == month } == true && !transaction.income }.sumOf { it.amount }
    }
    var selectedIndex by remember(months) { mutableIntStateOf(months.lastIndex) }
    val selectedTrendMonth = months[selectedIndex]
    val selectedIncome = monthlyIncome[selectedIndex]
    val selectedExpenses = monthlyExpenses[selectedIndex]
    val maxValue = (monthlyIncome + monthlyExpenses).maxOrNull()?.coerceAtLeast(1L) ?: 1L
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = appGlassSurface()),
        shape = RoundedCornerShape(22.dp),
        border = if (AppBlueGlass) androidx.compose.foundation.BorderStroke(1.dp, appGlassBorder()) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (AppBlueGlass) 5.dp else 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Monthly Overview", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("Income and expenses · last 6 months", color = Muted, fontSize = 10.sp)
                }
                Surface(color = Color(0xFFE7F7F1), shape = RoundedCornerShape(50)) {
                    Text("LIVE DATA", Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = IncomeGreen, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                }
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = appCardSurface(SkyTint)),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, appGlassBorder().copy(alpha = .55f))
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(selectedTrendMonth.format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)), color = Ink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF08A985)))
                            Text("Income", color = Muted, fontSize = 11.sp)
                        }
                        Text(Money.format(selectedIncome), color = IncomeGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF2878F0)))
                            Text("Expenses", color = Muted, fontSize = 11.sp)
                        }
                        Text(Money.format(selectedExpenses), color = ExpenseRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Text("Net cash flow · " + Money.format(selectedIncome - selectedExpenses), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                }
            }
            if (chartStyle == "Area") {
                androidx.compose.foundation.Canvas(
                    Modifier.fillMaxWidth().height(190.dp).pointerInput(months) {
                        detectTapGestures { tap ->
                            val left = 8f
                            val right = size.width - 8f
                            val fraction = ((tap.x - left) / (right - left)).coerceIn(0f, 1f)
                            selectedIndex = (fraction * (months.size - 1) + 0.5f).toInt().coerceIn(months.indices)
                        }
                    }
                ) {
                    val left = 8f
                    val right = size.width - 8f
                    val top = 22.dp.toPx()
                    val bottom = size.height - 14.dp.toPx()
                    val chartHeight = bottom - top
                    repeat(4) { row ->
                        val y = top + chartHeight * row / 3f
                        drawLine(
                            color = (if (AppDarkTheme) Color.White else Color(0xFF7893B8)).copy(alpha = if (AppDarkTheme) .13f else .20f),
                            start = androidx.compose.ui.geometry.Offset(left, y),
                            end = androidx.compose.ui.geometry.Offset(right, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                    val step = (right - left) / (months.size - 1).coerceAtLeast(1)
                    val pointsIncome = monthlyIncome.mapIndexed { index, value ->
                        androidx.compose.ui.geometry.Offset(left + step * index, bottom - (value.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f) * chartHeight)
                    }
                    val pointsExpenses = monthlyExpenses.mapIndexed { index, value ->
                        androidx.compose.ui.geometry.Offset(left + step * index, bottom - (value.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f) * chartHeight)
                    }
                    fun smoothLine(points: List<androidx.compose.ui.geometry.Offset>): androidx.compose.ui.graphics.Path {
                        val path = androidx.compose.ui.graphics.Path()
                        if (points.isEmpty()) return path
                        path.moveTo(points.first().x, points.first().y)
                        for (index in 0 until points.lastIndex) {
                            val first = points[index]
                            val second = points[index + 1]
                            val middleX = (first.x + second.x) / 2f
                            path.cubicTo(middleX, first.y, middleX, second.y, second.x, second.y)
                        }
                        return path
                    }
                    fun areaPath(points: List<androidx.compose.ui.geometry.Offset>): androidx.compose.ui.graphics.Path {
                        val path = smoothLine(points)
                        if (points.isNotEmpty()) {
                            path.lineTo(points.last().x, bottom)
                            path.lineTo(points.first().x, bottom)
                            path.close()
                        }
                        return path
                    }
                    drawPath(
                        path = areaPath(pointsIncome),
                        brush = Brush.verticalGradient(listOf(Color(0xFF22C9B0).copy(alpha = if (AppDarkTheme) .36f else .30f), Color(0xFF22C9B0).copy(alpha = .015f)), top, bottom)
                    )
                    drawPath(
                        path = areaPath(pointsExpenses),
                        brush = Brush.verticalGradient(listOf(Color(0xFF278BFA).copy(alpha = if (AppDarkTheme) .34f else .28f), Color(0xFF9A55F5).copy(alpha = .025f)), top, bottom)
                    )
                    drawPath(path = smoothLine(pointsIncome), color = Color(0xFF17BFA6), style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(path = smoothLine(pointsExpenses), brush = Brush.horizontalGradient(listOf(Color(0xFF25B8F4), Color(0xFF2867EA), Color(0xFF9B55E8))), style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round))
                    val selectedX = pointsIncome[selectedIndex].x
                    drawLine(
                        color = Color(0xFF8B5CF6).copy(alpha = .85f),
                        start = androidx.compose.ui.geometry.Offset(selectedX, top),
                        end = androidx.compose.ui.geometry.Offset(selectedX, bottom),
                        strokeWidth = 1.4.dp.toPx(),
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
                    )
                    drawCircle(Color(0xFF17BFA6), radius = 4.dp.toPx(), center = pointsIncome[selectedIndex])
                    drawCircle(Color(0xFF2867EA), radius = 4.dp.toPx(), center = pointsExpenses[selectedIndex])
                    drawCircle(Color(0xFF8B5CF6), radius = 3.dp.toPx(), center = androidx.compose.ui.geometry.Offset(selectedX, top))
                }
            } else {
            androidx.compose.foundation.Canvas(
                Modifier.fillMaxWidth().height(190.dp).pointerInput(months) {
                    detectTapGestures { tap ->
                        val left = 8f
                        val right = size.width - 8f
                        val fraction = ((tap.x - left) / (right - left)).coerceIn(0f, .999999f)
                        selectedIndex = (fraction * months.size).toInt().coerceIn(months.indices)
                    }
                }
            ) {
                val left = 8f
                val right = size.width - 8f
                val top = 26.dp.toPx()
                val bottom = size.height - 18.dp.toPx()
                val chartHeight = bottom - top
                repeat(4) { row ->
                    val y = top + chartHeight * row / 3f
                    drawLine(Color(0xFF9AB8D6).copy(alpha = .28f), androidx.compose.ui.geometry.Offset(left, y), androidx.compose.ui.geometry.Offset(right, y), strokeWidth = 1.dp.toPx())
                }
                val groupWidth = (right - left) / months.size
                val selectedX = left + groupWidth * (selectedIndex + .5f)
                drawLine(
                    Green.copy(alpha = .8f),
                    androidx.compose.ui.geometry.Offset(selectedX, top - 5.dp.toPx()),
                    androidx.compose.ui.geometry.Offset(selectedX, bottom),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
                )
                val barWidth = groupWidth * 0.27f
                val barGap = groupWidth * 0.07f
                val labelPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    color = Ink.toArgb()
                    textAlign = AndroidPaint.Align.CENTER
                    textSize = 8.sp.toPx()
                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                }
                val labelColors = listOf(Color(0xFF078F73), Color(0xFF175ED8))
                months.indices.forEach { index ->
                    val centerX = left + groupWidth * (index + 0.5f)
                    val values = listOf(monthlyIncome[index], monthlyExpenses[index])
                    val colors = listOf(Color(0xFF08A985), Color(0xFF2878F0))
                    values.forEachIndexed { seriesIndex, value ->
                        val height = (value.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f) * chartHeight
                        val x = centerX + if (seriesIndex == 0) -(barWidth + barGap / 2f) else barGap / 2f
                        val barTop = bottom - height
                        if (value > 0L && height > 0f) {
                            drawRoundRect(
                                color = colors[seriesIndex],
                                topLeft = androidx.compose.ui.geometry.Offset(x, barTop),
                                size = androidx.compose.ui.geometry.Size(barWidth, height),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                        labelPaint.color = labelColors[seriesIndex].toArgb()
                        val labelOffset = if (seriesIndex == 0) 4.dp.toPx() else 14.dp.toPx()
                        val labelY = if (value == 0L) bottom - labelOffset else (barTop - labelOffset).coerceAtLeast(10.dp.toPx())
                        drawContext.canvas.nativeCanvas.drawText(Money.format(value), x + barWidth / 2f, labelY, labelPaint)
                    }
                }
                drawCircle(Green, radius = 4.dp.toPx(), center = androidx.compose.ui.geometry.Offset(selectedX, top - 5.dp.toPx()))
            }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                months.forEachIndexed { index, month ->
                    Text(
                        month.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(if (index == selectedIndex) Mint else Color.Transparent)
                            .clickable { selectedIndex = index }.padding(horizontal = 5.dp, vertical = 3.dp),
                        color = if (index == selectedIndex) Green else Muted,
                        fontSize = 9.sp,
                        fontWeight = if (index == selectedIndex) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
            Text("Tap anywhere on the chart to view that month's exact amounts.", color = Muted, fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF089B85)))
                    Text("Income", color = Muted, fontSize = 10.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF247FEB)))
                    Text("Expenses", color = Muted, fontSize = 10.sp)
                }
            }
            val delta = (monthlyIncome.lastOrNull() ?: 0L) - (monthlyExpenses.lastOrNull() ?: 0L)
            Text("Current month net cash flow: ${Money.format(delta)}", color = if (delta >= 0) IncomeGreen else ExpenseRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
private fun LoansScreen(loans: List<Loan>, onAddLoan: () -> Unit, onDetails: (Loan) -> Unit, onLoanLongPress: (Loan) -> Unit) {
    val context = LocalContext.current
    val canvas = Color(0xFFF4F7FC)
    val navy = Color(0xFF0E1C36)
    val slate = Color(0xFF7A869A)
    val forest = Color(0xFF006644)
    val green = Color(0xFF00A86B)
    val greenTint = Color(0xFFE3F9ED)
    val orange = Color(0xFFFF7A00)
    val orangeTint = Color(0xFFFFF3E5)
    val accents = listOf(Color(0xFFEF4444), Color(0xFFFF7A00), Color(0xFF6366F1), Color(0xFF00A86B), Color(0xFFB84DDB), Color(0xFF0891B2))
    val tints = listOf(Color(0xFFFFE8EA), Color(0xFFFFF0DF), Color(0xFFEEEEFF), Color(0xFFE3F9ED), Color(0xFFF9E8FF), Color(0xFFE2F7FA))
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(if (AppBlueGlass) appPageBrush() else SolidColor(canvas)),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Loan Tracker", fontSize = 26.sp, color = navy, fontWeight = FontWeight.Bold)
                    Text("Your loans, clearly under control", color = slate, fontSize = 12.sp)
                }
                Button(
                    onClick = onAddLoan,
                    colors = ButtonDefaults.buttonColors(containerColor = forest, contentColor = Color.White),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Add Loan", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("TOTAL OUTSTANDING", color = slate, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
                        Text(Money.format(loans.sumOf { it.balance }), color = navy, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        Text("${loans.size} loans tracked", color = slate, fontSize = 11.sp)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("MONTHLY COMMITMENT", color = slate, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(Money.format(loans.sumOf { it.emi }), color = forest, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (loans.isEmpty()) item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Box(Modifier.size(58.dp).clip(CircleShape).background(greenTint), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.AccountBalance, null, tint = forest, modifier = Modifier.size(28.dp))
                    }
                    Text("No loans added yet", color = navy, fontWeight = FontWeight.Bold)
                    Text("Add your first loan to track its EMI, repayment progress and outstanding balance.", color = slate, fontSize = 12.sp, textAlign = TextAlign.Center)
                    Button(onClick = onAddLoan, colors = ButtonDefaults.buttonColors(containerColor = forest)) { Text("Add Loan") }
                }
            }
        }
        if (loans.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Your loans", fontSize = 18.sp, color = navy, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("${loans.size} total", fontSize = 11.sp, color = slate)
                }
            }
        }
        items(loans) { loan ->
            val index = loans.indexOf(loan)
            val accent = loanAccent(loan.lender)
            val tint = loanTint(loan.lender)
            val progress = if (loan.originalPrincipal > 0L) ((loan.originalPrincipal - loan.balance).toFloat() / loan.originalPrincipal.toFloat()).coerceIn(0f, 1f) else 0f
            val dueDate = nextLoanScheduledDueDate(context, loan, today = java.time.LocalDate.now())
            val today = java.time.LocalDate.now()
            val isOverdue = dueDate != null && dueDate.isBefore(today)
            val isUpcoming = dueDate != null && !dueDate.isBefore(today) &&
                java.time.temporal.ChronoUnit.DAYS.between(today, dueDate) <= 7
            Card(
                modifier = Modifier.fillMaxWidth().combinedClickable(
                    onClick = { onDetails(loan) },
                    onLongClick = { onLoanLongPress(loan) }
                ),
                colors = CardDefaults.cardColors(containerColor = appGlassSurface()),
                shape = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).clip(CircleShape).background(tint), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.AccountBalance, null, tint = accent, modifier = Modifier.size(23.dp))
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(loan.lender, color = navy, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                            Text("${Money.format(loan.originalPrincipal)}  •  ${if (loan.annualRate > 0.0) "${loan.annualRate}%" else "Rate not set"}", color = slate, fontSize = 11.sp, maxLines = 1)
                        }
                        IconButton(onClick = { onLoanLongPress(loan) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Loan actions", tint = slate)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(Money.format(loan.emi), color = navy, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text("/month", color = slate, fontSize = 11.sp)
                        }
                        val statusColor = when { isOverdue -> Color(0xFFDC2626); isUpcoming -> orange; else -> green }
                        val statusTint = when { isOverdue -> Color(0xFFFEE2E2); isUpcoming -> orangeTint; else -> greenTint }
                        val statusLabel = when { isOverdue -> "Overdue"; isUpcoming -> "Upcoming"; else -> "On Track" }
                        Box(Modifier.clip(RoundedCornerShape(50)).background(statusTint).padding(horizontal = 10.dp, vertical = 7.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(when { isOverdue -> Icons.Default.Warning; isUpcoming -> Icons.Default.Schedule; else -> Icons.Default.CheckCircle }, null, tint = statusColor, modifier = Modifier.size(14.dp))
                                Text(statusLabel, color = statusColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                        color = Color(0xFF00C853),
                        trackColor = Color(0xFFE2E8F0)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${(progress * 100).toInt()}% paid", color = forest, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        Text("${Money.format(loan.balance)} left", color = navy, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    HorizontalDivider(color = Color(0xFFE9EEF5))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CalendarMonth, null, tint = accent, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Next due · ${dueDate?.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)) ?: "No unpaid EMI"}", color = slate, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        Text("View details", color = forest, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.Default.ChevronRight, null, tint = forest, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
        if (loans.isNotEmpty()) item {
            Text("Tap a card to view details. Use the three-dot menu or long-press for loan actions. Progress is estimated from saved balances.", color = slate, fontSize = 10.sp, modifier = Modifier.padding(vertical = 2.dp))
        }
    }
}

@Composable
private fun CoachScreen(income: Long, expenses: Long, emi: Long) {
    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("AI finance coach", fontSize = 27.sp, color = Ink, fontWeight = FontWeight.Bold)
            Text("Guidance based on the numbers you track", color = Muted)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(LavenderTint)), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFF5A62B5))
                    Text("Your money snapshot", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text("Income: ${Money.format(income)}\nExpenses: ${Money.format(expenses)}\nMonthly EMIs: ${Money.format(emi)}", color = Ink)
                    Text(
                        if (income > 0) "Tracked expenses are ${expenses * 100 / income}% of income. Review recurring costs and keep an emergency buffer before making extra loan payments."
                        else "Record your income and expenses for more useful guidance.",
                        color = Muted
                    )
                }
            }
        }
        item {
            OutlinedTextField(question, { question = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Ask about saving, budget or loans") }, minLines = 2)
        }
        item {
            Button(onClick = {
                val remaining = income - expenses - emi
                val topic = question.trim().lowercase()
                answer = when {
                    income <= 0L -> "Start by recording your monthly take-home income, essential expenses and loan EMIs. Once those are tracked, this coach can calculate a more useful monthly estimate."
                    topic.contains("loan") || topic.contains("emi") || topic.contains("interest") || topic.contains("debt") ->
                        "Your tracked monthly EMI total is ${Money.format(emi)} and your estimated amount after expenses and EMIs is ${Money.format(remaining)}. Compare each loan's APR, remaining tenure and foreclosure charges. Keep required payments current and direct extra repayment only after checking fees and maintaining an emergency buffer."
                    topic.contains("save") || topic.contains("saving") || topic.contains("budget") ->
                        "Your tracked income is ${Money.format(income)}, expenses are ${Money.format(expenses)}, and EMIs are ${Money.format(emi)}. Estimated monthly remainder: ${Money.format(remaining)}. Set a realistic savings target from this remainder, reserve essential bills first, and review the largest spending categories weekly."
                    topic.contains("expense") || topic.contains("spend") || topic.contains("category") || topic.contains("cut") ->
                        "Your tracked expenses total ${Money.format(expenses)} and EMIs total ${Money.format(emi)} against income of ${Money.format(income)}. Estimated remainder: ${Money.format(remaining)}. Review category totals for flexible spending first; avoid cutting essential healthcare, housing or minimum debt payments."
                    else ->
                        "Your tracked income is ${Money.format(income)}, expenses are ${Money.format(expenses)}, and EMIs are ${Money.format(emi)}. Estimated monthly remainder: ${Money.format(remaining)}. Record transactions consistently, review your monthly report, and keep an emergency buffer before making extra loan payments."
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Get guidance") }
        }
        if (answer.isNotBlank()) item {
            Text(answer, Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp)).padding(16.dp), color = Ink)
        }
        item {
            InfoCard(
                "Offline guidance",
                "Guidance is calculated on this device from the transactions and loans you enter. MoneyLog does not send your financial data to a live AI service or fetch live lender offers.",
                Icons.Default.Lightbulb
            )
        }
        item { Text("Guidance is informational, not regulated financial advice.", color = Muted, fontSize = 11.sp) }
    }
}

@Composable
private fun CalendarScreen(loans: List<Loan>, transactions: List<Transaction>) {
    val today = java.time.LocalDate.now()
    var visibleMonth by remember { mutableStateOf(java.time.YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf(today) }
    val firstDayOffset = visibleMonth.atDay(1).dayOfWeek.value % 7
    val totalCells = ((firstDayOffset + visibleMonth.lengthOfMonth() + 6) / 7) * 7
    val cells = (0 until totalCells).map { index ->
        val day = index - firstDayOffset + 1
        if (day in 1..visibleMonth.lengthOfMonth()) day else null
    }
    val monthTransactions = transactions.filter { transactionBelongsToMonth(it, visibleMonth) }
    val selectedTransactions = monthTransactions.filter { transactionDateOrNull(it) == selectedDate }
    val selectedIncome = selectedTransactions.filter { it.income }.sumOf { it.amount }
    val selectedExpenses = selectedTransactions.filterNot { it.income }.sumOf { it.amount }
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Financial calendar", fontSize = 27.sp, color = Ink, fontWeight = FontWeight.Bold)
            Text("Tap a date to review transactions and EMI reminders", color = Muted)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {                        IconButton(onClick = {
                            val nextMonth = visibleMonth.minusMonths(1)
                            visibleMonth = nextMonth
                            selectedDate = nextMonth.atDay(1)
                        }) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month", tint = Green)
                        }
                        Text(visibleMonth.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault()) + " " + visibleMonth.year,
                            Modifier.weight(1f), textAlign = TextAlign.Center, color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        IconButton(onClick = {
                            val nextMonth = visibleMonth.plusMonths(1)
                            visibleMonth = nextMonth
                            selectedDate = nextMonth.atDay(1)
                        }) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Next month", tint = Green)
                        }
                    }
                    Row(Modifier.fillMaxWidth()) {
                        listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { name ->
                            Box(Modifier.weight(1f).height(30.dp), contentAlignment = Alignment.Center) {
                                Text(name, color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    cells.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth()) {
                            week.forEach { day ->
                                if (day == null) {
                                    Box(Modifier.weight(1f).height(48.dp))
                                } else {
                                    val date = visibleMonth.atDay(day)
                                    val dayTransactions = monthTransactions.filter { transactionDateOrNull(it) == date }
                                    val isSelected = selectedDate == date
                                    Column(
                                        Modifier.weight(1f).height(48.dp).padding(2.dp)
                                            .background(if (isSelected) Green else if (date == today) Mint else Page, RoundedCornerShape(9.dp))
                                            .clickable { selectedDate = date }
                                            .padding(vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(day.toString(), color = if (isSelected) Color.White else Ink,
                                            fontSize = 13.sp, fontWeight = if (isSelected || date == today) FontWeight.Bold else FontWeight.Normal)
                                        if (dayTransactions.isNotEmpty()) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                if (dayTransactions.any { it.income }) Box(Modifier.size(4.dp).background(if (isSelected) Color.White else IncomeGreen, CircleShape))
                                                if (dayTransactions.any { !it.income }) Box(Modifier.size(4.dp).background(if (isSelected) Color.White else ExpenseRed, CircleShape))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(7.dp).background(IncomeGreen, CircleShape)); Text("Income", color = Muted, fontSize = 11.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(7.dp).background(ExpenseRed, CircleShape)); Text("Expense", color = Muted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(selectedDate.format(java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)), color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricCard("Income", Money.format(selectedIncome), Modifier.weight(1f))
                        MetricCard("Expenses", Money.format(selectedExpenses), Modifier.weight(1f))
                    }
                    Text("Net for day: " + Money.format(selectedIncome - selectedExpenses), color = if (selectedIncome >= selectedExpenses) Green else ExpenseRed, fontWeight = FontWeight.Bold)
                    if (selectedTransactions.isEmpty()) Text("No dated transactions for this day.", color = Muted, fontSize = 12.sp)
                    else selectedTransactions.forEach { TransactionRow(it) }
                }
            }
        }
        item { SectionHeading("Upcoming EMI reminders", "Loans") }
        if (loans.isEmpty()) {
            item { Text("No loans added yet. Add a loan to see EMI reminders here.", color = Muted) }
        } else {
            items(loans) { loan ->
                Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(loan.lender, color = Ink, fontWeight = FontWeight.Bold)
                        Text("Due ${loan.due}", color = Muted, fontSize = 12.sp)
                    }
                    Text(Money.format(loan.emi), color = Ink, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun BudgetsScreen(transactions: List<Transaction>) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("open_finance_data", android.content.Context.MODE_PRIVATE) }
    val legacyBudgets = remember {
        runCatching {
            val json = JSONObject(preferences.getString("monthly_category_budgets", "{}") ?: "{}")
            buildMap { val keys = json.keys(); while (keys.hasNext()) { val key = keys.next(); put(key, json.optLong(key, 0L)) } }
        }.getOrDefault(emptyMap())
    }
    fun readMonthBudgets(): Map<String, Map<String, Long>> = runCatching {
        val root = JSONObject(preferences.getString("monthly_category_budgets_by_month", "{}") ?: "{}")
        buildMap {
            val months = root.keys()
            while (months.hasNext()) {
                val monthKey = months.next()
                val categoryJson = root.optJSONObject(monthKey) ?: continue
                val values = buildMap {
                    val keys = categoryJson.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        put(key, categoryJson.optLong(key, 0L))
                    }
                }
                put(monthKey, values)
            }
        }
    }.getOrDefault(emptyMap())
    var monthBudgets by remember {
        mutableStateOf(readMonthBudgets().let { saved ->
            if (YearMonth.now().toString() in saved) saved
            else saved + (YearMonth.now().toString() to (saved[YearMonth.now().toString()] ?: legacyBudgets))
        })
    }
    var visibleMonth by remember { mutableStateOf(YearMonth.now()) }
    var category by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    fun persistAll(values: Map<String, Map<String, Long>>) {
        val root = JSONObject()
        values.forEach { (monthKey, categories) ->
            val categoryJson = JSONObject()
            categories.forEach { (name, limit) -> categoryJson.put(name, limit) }
            root.put(monthKey, categoryJson)
        }
        preferences.edit()
            .putString("monthly_category_budgets_by_month", root.toString())
            .apply()
    }
    fun switchMonth(target: YearMonth) {
        val current = monthBudgets[visibleMonth.toString()] ?: legacyBudgets
        val alreadyConfigured = target.toString() in monthBudgets
        val copied = monthBudgets[target.toString()] ?: current.toMap()
        monthBudgets = monthBudgets + (target.toString() to copied)
        persistAll(monthBudgets)
        visibleMonth = target
        message = if (alreadyConfigured) "" else "Copied category limits from the previous month."
    }

    val budgets = monthBudgets[visibleMonth.toString()] ?: legacyBudgets
    val expenses = transactions.filterNot { it.income }
        .filter { transactionBelongsToMonth(it, visibleMonth) }
        .groupBy { it.category }
        .mapValues { entry -> entry.value.sumOf { it.amount } }
    val totalBudget = budgets.values.sum()
    val totalSpent = expenses.values.sum()
    val remainingBudget = (totalBudget - totalSpent).coerceAtLeast(0L)
    val salaryForMonth = transactions.filter { transaction ->
        if (!transaction.income) return@filter false
        val isSalary = transaction.category.equals("Salary", ignoreCase = true) ||
            transaction.title.contains("salary", ignoreCase = true) ||
            transaction.source.contains("automatic salary", ignoreCase = true)
        if (!isSalary) return@filter false
        val creditDate = transactionDateOrNull(transaction) ?: return@filter false
        val creditMonth = YearMonth.from(creditDate)
        creditMonth == visibleMonth.minusMonths(1) &&
            !creditDate.isBefore(SalaryAutoWorker.paydayFor(creditMonth))
    }.sumOf { it.amount }
    val unallocatedSalary = salaryForMonth - totalBudget
    val categoryColors = expenses.toList().sortedByDescending { it.second }

    // Persist the migrated legacy limits for the current month without changing their values.
    LaunchedEffect(Unit) { persistAll(monthBudgets) }

    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Monthly budgets", fontSize = 27.sp, color = Ink, fontWeight = FontWeight.Bold)
            Text("Transactions stay in their actual month. Month-end salary funds the following month's budget.", color = Muted)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { switchMonth(visibleMonth.minusMonths(1)) }) { Icon(Icons.Default.ChevronLeft, "Previous month") }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(visibleMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault()) + " " + visibleMonth.year, color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(if (visibleMonth == YearMonth.now()) "Current month" else "Budget month", color = Muted, fontSize = 11.sp)
                    }
                    IconButton(onClick = { switchMonth(visibleMonth.plusMonths(1)) }) { Icon(Icons.Default.ChevronRight, "Next month") }
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = appGlassSurface()),
                shape = RoundedCornerShape(22.dp),
                border = if (AppBlueGlass) androidx.compose.foundation.BorderStroke(1.dp, appGlassBorder()) else null,
                elevation = CardDefaults.cardElevation(defaultElevation = if (AppBlueGlass) 5.dp else 1.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("BUDGET FOR ${visibleMonth.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(Locale.getDefault())} ${visibleMonth.year}", color = Green, fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Remaining category budget", color = Muted, fontSize = 11.sp)
                            Text(Money.format(remainingBudget), color = Ink, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Surface(color = Color(0xFFE7F7F1), shape = RoundedCornerShape(50)) {
                            Text(if (totalBudget > 0L) "${(totalSpent.toDouble() / totalBudget * 100).toInt()}% USED" else "NO LIMITS", Modifier.padding(horizontal = 9.dp, vertical = 6.dp), color = IncomeGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    LinearProgressIndicator(
                        progress = { if (totalBudget > 0L) (totalSpent.toFloat() / totalBudget).coerceIn(0f, 1f) else 0f },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = if (totalBudget > 0L && totalSpent > totalBudget) ExpenseRed else Green,
                        trackColor = Mint
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column { Text("Category limits", color = Muted, fontSize = 10.sp); Text(Money.format(totalBudget), color = Ink, fontWeight = FontWeight.SemiBold) }
                        Column(horizontalAlignment = Alignment.End) { Text("Spent this month", color = Muted, fontSize = 10.sp); Text(Money.format(totalSpent), color = Ink, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("SALARY ALLOCATED TO THIS MONTH", color = Green, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
                    Text(Money.format(salaryForMonth), color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (salaryForMonth > 0L) "Detected from salary credits in ${visibleMonth.minusMonths(1).month.getDisplayName(TextStyle.SHORT, Locale.getDefault())}. The transaction remains dated in its actual credit month."
                        else "No month-end salary credit found in the previous month. Salary will appear here when a matching salary transaction is recorded.",
                        color = Muted, fontSize = 11.sp
                    )
                    Divider(color = appGlassBorder())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text("Available after category allocations", color = Muted, fontSize = 11.sp); Text(Money.format(unallocatedSalary), color = if (unallocatedSalary < 0L) ExpenseRed else IncomeGreen, fontWeight = FontWeight.Bold) }
                        Column(horizontalAlignment = Alignment.End) { Text("Budget remaining", color = Muted, fontSize = 11.sp); Text(Money.format(remainingBudget), color = Ink, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("EDIT CATEGORY LIMITS", color = Green, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("Monthly limit (₹)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(onClick = {
                        val name = category.trim()
                        val limit = amount.toLongOrNull()
                        if (name.isBlank() || limit == null || limit <= 0L) message = "Enter a category and a positive monthly limit."
                        else {
                            val updated = budgets + (name to limit)
                            monthBudgets = monthBudgets + (visibleMonth.toString() to updated)
                            persistAll(monthBudgets)
                            message = "Budget saved for $name in ${visibleMonth.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())}."
                            category = ""; amount = ""
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Save budget") }
                    if (message.isNotBlank()) Text(message, color = Green, fontSize = 12.sp)
                }
            }
        }
        if (budgets.isEmpty()) item { InfoCard("No budgets yet", "Add a category and monthly spending limit above. When you move to another month, MoneyLog copies these limits without changing them.", Icons.Default.Savings) }
        items(budgets.keys.sorted(), key = { it }) { name ->
            val limit = budgets[name] ?: 0L
            val spent = expenses[name] ?: 0L
            val categoryRemaining = (limit - spent).coerceAtLeast(0L)
            val ratio = if (limit > 0L) spent.toFloat() / limit else 0f
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(15.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(name, Modifier.weight(1f), color = Ink, fontWeight = FontWeight.Bold)
                        Text(Money.format(categoryRemaining) + " left", color = if (ratio >= 1f) ExpenseRed else Green, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Text("Spent ${Money.format(spent)} of ${Money.format(limit)}", color = Muted, fontSize = 12.sp)
                    LinearProgressIndicator(progress = { ratio.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = if (ratio >= 1f) ExpenseRed else Green, trackColor = Mint)
                    if (ratio >= 1f) Text("Budget exceeded by ${Money.format(spent - limit)}", color = ExpenseRed, fontSize = 12.sp)
                    TextButton(onClick = {
                        monthBudgets = monthBudgets + (visibleMonth.toString() to (budgets - name))
                        persistAll(monthBudgets)
                    }) { Text("Remove budget", color = ExpenseRed) }
                }
            }
        }
        item {
            Text("Transactions are always counted by their actual transaction date. A salary received at month-end is only allocated to the next month's budget; it is not moved in transaction history.", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun InsightsScreen(income: Long, expenses: Long, debt: Long, transactions: List<Transaction>) {
    val categoryTotals = transactions.filterNot { it.income }.filter { transactionBelongsToMonth(it, YearMonth.now()) }
        .groupBy { it.category }.mapValues { entry -> entry.value.sumOf { it.amount } }
        .toList().sortedByDescending { it.second }.take(5)
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { Text("Financial insights", fontSize = 27.sp, color = Ink, fontWeight = FontWeight.Bold) }
        item { MetricCard("Net tracked cash flow", Money.format(income - expenses), Modifier.fillMaxWidth()) }
        item { MetricCard("Tracked loan balance", Money.format(debt), Modifier.fillMaxWidth()) }
        item {
            InfoCard(
                "Spending check",
                if (income > 0) "You have tracked ${expenses * 100 / income}% of income as expenses. Check that cash, card and recurring payments are recorded."
                else "Add income and expenses to calculate a spending ratio.",
                Icons.Default.PieChart
            )
        }
        item { InfoCard("Debt overview", "Track each balance, APR, fee, minimum payment and due date. Compare total costs before refinancing.", Icons.Default.AccountBalance) }
        item {
            Text("Top spending categories this month", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            if (categoryTotals.isEmpty()) Text("Add dated expenses to see category insights.", color = Muted)
            categoryTotals.forEach { (category, amount) ->
                Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(category, Modifier.weight(1f), color = Ink)
                        Text(Money.format(amount), color = Ink, fontWeight = FontWeight.SemiBold)
                    }
                    LinearProgressIndicator(progress = { (amount.toFloat() / categoryTotals.maxOf { it.second }.coerceAtLeast(1L)).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = Green, trackColor = Mint)
                }
            }
        }
        item { InfoCard("Emergency buffer", "Build savings gradually for essential expenses, at a pace that fits your income and obligations.", Icons.Default.Savings) }
    }
}

@Composable
private fun InfoCard(title: String, body: String, icon: ImageVector) {
    Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(17.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(icon, null, tint = Green)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, color = Ink, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Text(body, color = Muted, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun InfoScreen(title: String, body: String, icon: ImageVector) {
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text(title, fontSize = 27.sp, color = Ink, fontWeight = FontWeight.Bold)
            InfoCard(title, body, icon)
        }
    }
}

private val DEFAULT_MONEY_CATEGORIES = DefaultFinanceCategories.MONEY
private val DEFAULT_MONEY_TAGS = listOf(
    "Credit Card", "Cash", "Apple Pay", "Amazon", "Google Play",
    "Debit Card", "PayPal", "Google Pay", "Online Shopping"
)

@Composable
private fun CategoriesScreen(transactions: List<Transaction> = emptyList(), onCategoriesChanged: () -> Unit = {}) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("open_finance_data", android.content.Context.MODE_PRIVATE) }
    val store = remember(preferences) { FinanceManagementStore(preferences, DEFAULT_MONEY_CATEGORIES, DEFAULT_MONEY_TAGS) }
    val initialCategories = remember(store) { store.loadCategories() }
    var categories by remember { mutableStateOf(initialCategories) }
    var message by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    val visibleCategories = categories.filter { it.contains(searchQuery.trim(), ignoreCase = true) }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    var selectedIconKey by remember { mutableStateOf("other") }
    var selectedColorIndex by remember { mutableIntStateOf(0) }
    val selectedColor = FINANCE_ITEM_COLORS[selectedColorIndex.coerceIn(0, FINANCE_ITEM_COLORS.lastIndex)]
    var showIconPicker by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<String?>(null) }
    var menuCategory by remember { mutableStateOf<String?>(null) }
    fun persistCategories(values: List<String>) {
        store.saveCategories(values)
        onCategoriesChanged()
    }
    Column(Modifier.fillMaxSize().background(appPageBrush())) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            item {
                Text("Category Management", fontSize = 25.sp, color = Ink, fontWeight = FontWeight.Bold)
                Text("Organize your income and expenses with clear categories.", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(5.dp))
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = appCardSurface(Color(0xFFECEAFF)))) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFDCD7FF)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Category, null, tint = Color(0xFF5948F5), modifier = Modifier.size(22.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${categories.size} categories", color = Color(0xFF252C50), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Use the menu to edit, customize or remove a category.", color = Color(0xFF66718F), fontSize = 11.sp)
                        }
                    }
                }
            }
            item { OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Search categories...") }, leadingIcon = { Icon(Icons.Default.Search, null, tint = Color(0xFF5948F5)) }, shape = RoundedCornerShape(16.dp), colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = MaterialTheme.colorScheme.surface, focusedContainerColor = MaterialTheme.colorScheme.surface)) }
            if (message.isNotBlank()) item { Text(message, color = Green, fontSize = 12.sp) }
            items(visibleCategories, key = { it }) { category ->
                val tint = savedFinanceColor(context, "category", category)
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = appGlassSurface()), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                    Row(Modifier.fillMaxWidth().padding(start = 13.dp, top = 10.dp, bottom = 10.dp, end = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = .13f)), contentAlignment = Alignment.Center) {
                            FinanceIconDisplay(savedFinanceIconKey(context, "category", category), tint, Modifier.size(22.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(category, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("${transactions.count { it.category.equals(category, ignoreCase = true) }} transactions", color = Muted, fontSize = 10.sp)
                        }
                        Box {
                            IconButton(onClick = { menuCategory = category }) { Icon(Icons.Default.MoreVert, "Category options", tint = Color(0xFF687A9A)) }
                            DropdownMenu(expanded = menuCategory == category, onDismissRequest = { menuCategory = null }) {
                                DropdownMenuItem(text = { Text("Edit") }, onClick = {
                                    draft = category; editing = category
                                    selectedIconKey = savedFinanceIconKey(context, "category", category)
                                    selectedColorIndex = preferences.getInt("category_color_index_${category.lowercase(Locale.ROOT)}", 0).coerceIn(0, FINANCE_ITEM_COLORS.lastIndex)
                                    menuCategory = null; showAdd = true
                                })
                                DropdownMenuItem(text = { Text("Delete", color = ExpenseRed) }, onClick = { menuCategory = null; pendingDelete = category })
                            }
                        }
                    }
                }
            }
            item { Text("Your categories are saved on this device and appear in Add Transaction.", color = Muted, fontSize = 11.sp) }
        }
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { draft = ""; editing = null; selectedIconKey = "other"; selectedColorIndex = 0; showAdd = true }, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(15.dp)) {
                    Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Add Category")
                }
                Button(onClick = { persistCategories(categories); message = "Categories saved successfully." }, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(15.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5948F5))) {
                    Text("Confirm", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    if (showAdd) AlertDialog(
        onDismissRequest = { showAdd = false }, shape = RoundedCornerShape(28.dp), containerColor = if (AppBlueGlass) appGlassSurface() else Color(0xFFFCFBFF),
        title = { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(if (editing == null) "Add Category" else "Edit Category", color = Color(0xFF151B3D), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Give this category a name and a recognizable icon.", color = Color(0xFF66718F), fontSize = 12.sp)
        } },
        text = { Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
            OutlinedTextField(draft, { draft = it; selectedIconKey = financeIconKeyForName(it) }, label = { Text("Category name") },
                leadingIcon = { Icon(Icons.Default.Category, null, tint = Color(0xFF5948F5)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFF1EFFF)).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFE1DCFF)), contentAlignment = Alignment.Center) {
                    FinanceIconDisplay(selectedIconKey, selectedColor, Modifier.size(23.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Suggested icon", color = Color(0xFF252C50), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Text("Updates as you type. You can change it.", color = Color(0xFF66718F), fontSize = 10.sp)
                }
                TextButton(onClick = { showIconPicker = true }) { Text("Change", color = Color(0xFF5948F5)) }
            }
            Text("Choose color", color = Color(0xFF252C50), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                FINANCE_ITEM_COLORS.forEachIndexed { index, color ->
                    Box(Modifier.size(27.dp).clip(CircleShape).background(color)
                        .border(if (selectedColorIndex == index) 3.dp else 1.dp, if (selectedColorIndex == index) Color(0xFF252C50) else color.copy(alpha = .35f), CircleShape)
                        .clickable { selectedColorIndex = index })
                }
            }
        } },
        confirmButton = { Button(onClick = {
            val name = draft.trim()
            if (name.isNotBlank()) {
                val duplicate = categories.any { it.equals(name, ignoreCase = true) && !it.equals(editing, ignoreCase = true) }
                if (duplicate) message = "That category already exists."
                else {
                    val saved = if (editing == null) store.addCategory(name) else store.renameCategory(editing!!, name)
                    if (saved) {
                        categories = store.loadCategories()
                        store.saveCategoryAppearance(name, selectedIconKey, selectedColorIndex)
                        persistCategories(categories); message = ""; showAdd = false
                    } else message = "That category already exists."
                }
            } else message = "Enter a category name."
        }, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5948F5))) { Text("Save Category") } },
        dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel", color = Color(0xFF66718F)) } }
    )
    if (showIconPicker) FinanceIconPicker(selectedIconKey, { selectedIconKey = it; showIconPicker = false }, { showIconPicker = false })
    pendingDelete?.let { category -> AlertDialog(
        onDismissRequest = { pendingDelete = null }, title = { Text("Delete category?") },
        text = { Text("Remove \"$category\" from this category list? Existing transactions keep their original labels.") },
        confirmButton = { TextButton(onClick = { store.deleteCategory(category); categories = store.loadCategories(); onCategoriesChanged(); pendingDelete = null }) { Text("Delete", color = ExpenseRed) } },
        dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
    ) }
}


@Composable
private fun TagManagementScreen(transactions: List<Transaction> = emptyList(), onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("open_finance_data", android.content.Context.MODE_PRIVATE) }
    val store = remember(preferences) { FinanceManagementStore(preferences, DEFAULT_MONEY_CATEGORIES, DEFAULT_MONEY_TAGS) }
    val initialTags = remember(store) { store.loadTags() }
    var tags by remember { mutableStateOf(initialTags) }
    var searchQuery by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    var selectedIconKey by remember { mutableStateOf("other") }
    var selectedColorIndex by remember { mutableIntStateOf(6) }
    var showIconPicker by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<String?>(null) }
    var menuTag by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("") }
    val visibleTags = tags.filter { it.contains(searchQuery.trim(), ignoreCase = true) }
    fun persistTags(values: List<String>) {
        store.saveTags(values)
    }
    Column(Modifier.fillMaxSize().background(appPageBrush()).padding(horizontal = 10.dp, vertical = 8.dp)
        .clip(RoundedCornerShape(24.dp)).background(Color(0xFFFCFBFF))
        .border(1.dp, Color(0xFFDCE8F7), RoundedCornerShape(24.dp))) {
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = Color(0xFF174A83), modifier = Modifier.size(25.dp)) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Tag Management", color = Color(0xFF17264D), fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("Select and manage your transaction tags", color = Color(0xFF71809A), fontSize = 11.sp)
            }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            item {
                OutlinedTextField(
                    value = searchQuery, onValueChange = { searchQuery = it }, modifier = Modifier.fillMaxWidth(),
                    singleLine = true, placeholder = { Text("Search tags...", color = Color(0xFF7C89A5)) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = Color(0xFF2878E8)) },
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color(0xFFF0F4FB), focusedContainerColor = Color(0xFFF0F4FB), unfocusedBorderColor = Color.Transparent, focusedBorderColor = Color(0xFF8BB9F1))
                )
            }
            if (message.isNotBlank()) item { Text(message, color = Green, fontSize = 12.sp) }
            items(visibleTags, key = { it }) { tag ->
                val tint = savedFinanceColor(context, "tag", tag)
                val usage = transactions.count { tx -> tx.tag.split(Regex("[,;]")).any { it.trim().equals(tag, true) } }
                Column(Modifier.fillMaxWidth().background(Color.Transparent)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(Color(0xFFF2F6FD)).border(1.dp, Color(0xFFE3ECF8), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                            FinanceIconDisplay(savedFinanceIconKey(context, "tag", tag), tint, Modifier.size(21.dp))
                        }
                        Text(tag, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("$usage", color = Color(0xFF5C6B8B), fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.width(30.dp), textAlign = TextAlign.Center)
                        Box {
                            IconButton(onClick = { menuTag = tag }) { Icon(Icons.Default.MoreVert, "Tag options", tint = Color(0xFF687A9A)) }
                            DropdownMenu(expanded = menuTag == tag, onDismissRequest = { menuTag = null }) {
                                DropdownMenuItem(text = { Text("Edit") }, onClick = {
                                    draft = tag; editing = tag
                                    selectedIconKey = savedFinanceIconKey(context, "tag", tag)
                                    selectedColorIndex = preferences.getInt("tag_color_index_${tag.lowercase(Locale.ROOT)}", 6).coerceIn(0, FINANCE_ITEM_COLORS.lastIndex)
                                    menuTag = null; showAdd = true
                                })
                                DropdownMenuItem(text = { Text("Delete", color = ExpenseRed) }, onClick = { menuTag = null; pendingDelete = tag })
                            }
                        }
                    }
                    Divider(color = Color(0xFFE8EDF5), thickness = 1.dp)
                }
            }
        }
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { draft = ""; editing = null; selectedIconKey = "other"; selectedColorIndex = 6; showAdd = true }, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(15.dp)) {
                    Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Add Tag")
                }
                Button(onClick = { persistTags(tags); message = "Tags confirmed and saved." }, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(15.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2878E8))) {
                    Text("Confirm", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    if (showAdd) AlertDialog(
        onDismissRequest = { showAdd = false }, shape = RoundedCornerShape(26.dp), containerColor = if (AppBlueGlass) appGlassSurface() else Color(0xFFFCFBFF),
        title = { Text(if (editing == null) "Add Tag" else "Edit Tag", color = Ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = draft, onValueChange = { draft = it.removePrefix("#"); selectedIconKey = financeIconKeyForName(it) },
                    label = { Text("Tag name") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Tag, null, tint = Color(0xFF2878E8)) }, shape = RoundedCornerShape(14.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Color(0xFFF0F5FF)).padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                    FinanceIconDisplay(selectedIconKey, FINANCE_ITEM_COLORS[selectedColorIndex.coerceIn(0, FINANCE_ITEM_COLORS.lastIndex)], Modifier.size(25.dp))
                    Spacer(Modifier.width(10.dp)); Text("Suggested icon · change anytime", Modifier.weight(1f), color = Muted, fontSize = 11.sp)
                    TextButton(onClick = { showIconPicker = true }) { Text("Change") }
                }
                Text("Choose color", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    FINANCE_ITEM_COLORS.forEachIndexed { index, color ->
                        Box(Modifier.size(25.dp).clip(CircleShape).background(color).border(if (selectedColorIndex == index) 3.dp else 1.dp, if (selectedColorIndex == index) Ink else color.copy(alpha = .35f), CircleShape).clickable { selectedColorIndex = index })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val name = draft.trim().removePrefix("#").trim()
                if (name.isBlank()) message = "Enter a tag name."
                else if (tags.any { it.equals(name, true) && !it.equals(editing, true) }) message = "That tag already exists."
                else {
                    val saved = if (editing == null) store.addTag(name) else store.renameTag(editing!!, name)
                    if (saved) {
                        tags = store.loadTags()
                        store.saveTagAppearance(name, selectedIconKey, selectedColorIndex)
                        persistTags(tags); message = ""; showAdd = false
                    } else message = "That tag already exists."
                }
            }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2878E8)), shape = RoundedCornerShape(13.dp)) { Text("Save Tag") }
        },
        dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
    )
    if (showIconPicker) FinanceIconPicker(selectedIconKey, { selectedIconKey = it; showIconPicker = false }, { showIconPicker = false })
    pendingDelete?.let { tag ->
        AlertDialog(onDismissRequest = { pendingDelete = null }, title = { Text("Delete tag?") },
            text = { Text("Remove \"$tag\" from the tag list? Existing transactions keep their saved tag.") },
            confirmButton = { TextButton(onClick = { store.deleteTag(tag); tags = store.loadTags(); pendingDelete = null }) { Text("Delete", color = ExpenseRed) } },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } })
    }
}


@Composable
private fun SettingsScreen(onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("open_finance_data", android.content.Context.MODE_PRIVATE) }
    val mainItems = listOf(
        Triple("Appearance", "Theme, colors and layout", Icons.Default.Palette),
        Triple("Budgets", "Set monthly spending limits", Icons.Default.TrackChanges),
        Triple("Salary", "Set monthly salary and payday automation", Icons.Default.Payments),
        Triple("Backup & Export", "Save, restore and export records", Icons.Default.Security),
        Triple("Privacy & Security", "Data protection and permissions", Icons.Default.Shield),
        Triple("Notifications", "Manage app alerts and reminder preferences", Icons.Default.Notifications),
        Triple("Categories", "Manage transaction categories", Icons.Default.Category),
        Triple("Tag Management", "Manage transaction tags", Icons.Default.LocalOffer),
        Triple("About", "App version and information", Icons.Default.Info)
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(appPageBrush()),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = appCardSurface(Color(0xFF075E4D)))
            ) {
                Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(54.dp).clip(CircleShape).background(Color(0xFF0BAA83)), contentAlignment = Alignment.Center) {
                        Text("M", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(13.dp))
                    Column {
                        Text("MoneyLog", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("Finance Tracker", color = Color.White.copy(alpha = .78f), fontSize = 13.sp)
                        Spacer(Modifier.height(5.dp))
                        Text("Simple · Secure · Private", color = Color(0xFFB8F3DE), fontSize = 11.sp)
                    }
                }
            }
        }
        item {
            Text("Settings", fontSize = 27.sp, color = Ink, fontWeight = FontWeight.Bold)
            Text("Make MoneyLog work for you", color = Muted, fontSize = 13.sp)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
                    mainItems.forEachIndexed { index, item ->
                        val tint = when (item.first) {
                            "Appearance" -> Purple
                            "Categories" -> Blue
                            "Tag Management" -> IncomeGreen
                            "Budgets" -> Orange
                            "Backup & Export" -> Blue
                            "Privacy & Security" -> Purple
                            "Notifications" -> ExpenseRed
                            else -> Muted
                        }
                        val soft = when (item.first) {
                            "Appearance" -> LavenderTint
                            "Categories" -> SkyTint
                            "Tag Management" -> IncomeTint
                            "Budgets" -> PeachTint
                            "Backup & Export" -> SkyTint
                            "Privacy & Security" -> LavenderTint
                            "Notifications" -> ExpenseTint
                            else -> Page
                        }
                        Row(
                            Modifier.fillMaxWidth().clickable { onOpen(item.first) }.padding(vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(soft), contentAlignment = Alignment.Center) {
                                Icon(item.third, null, tint = tint, modifier = Modifier.size(21.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(item.first, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(item.second, color = Muted, fontSize = 11.sp)
                            }
                            Icon(Icons.Default.ChevronRight, null, tint = Muted, modifier = Modifier.size(20.dp))
                        }
                        if (index != mainItems.lastIndex) HorizontalDivider(color = Color(0xFFEDEFF4))
                    }
                }
            }
        }
        item {
            Text("More tools", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
                    listOf(
                        Triple("Import transactions", "Import a bank statement CSV", Icons.Default.FileUpload),
                        Triple("CIBIL & credit health", "View your reported score and guidance", Icons.Default.Speed),
                        Triple("Loan details & EMI schedule", "Review tracked loans and installments", Icons.Default.AccountBalance),
                        Triple("Add loan", "Track a new loan or EMI", Icons.Default.Add)
                    ).forEachIndexed { index, item ->
                        Row(Modifier.fillMaxWidth().clickable {
                            onOpen(when (item.first) {
                                "CIBIL & credit health" -> "Credit health"
                                "Loan details & EMI schedule" -> "Loan details"
                                else -> item.first
                            })
                        }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(item.third, null, tint = Green, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(item.first, color = Ink, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                Text(item.second, color = Muted, fontSize = 11.sp)
                            }
                            Icon(Icons.Default.ChevronRight, null, tint = Muted)
                        }
                        if (index < 4) HorizontalDivider(color = Color(0xFFEDEFF4))
                    }
                }
            }
        }
        item {
            Text("Your financial records stay on this device unless you choose to export or share a file.", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
            Text("MoneyLog · Finance Tracker", color = Green, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }

    }
}

@Composable
private fun AppLockOverlay(context: Context) {
    LaunchedEffect(Unit) { (context as? MainActivity)?.authenticateDevice() }
    val dark = AppDarkTheme
    androidx.compose.ui.window.Dialog(onDismissRequest = {}, properties = androidx.compose.ui.window.DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = if (dark) Color(0xFF101827) else Color(0xFFF7F6FF)) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Box(Modifier.size(76.dp).clip(RoundedCornerShape(25.dp)).background(Color(0xFF5948F5)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
                }
                Spacer(Modifier.height(22.dp))
                Text("MoneyLog is locked", color = if (dark) Color.White else Color(0xFF171A35), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(7.dp))
                Text("Unlock with your fingerprint, face or your phone's PIN, pattern or password.", color = if (dark) Color(0xFFB7C0D2) else Color(0xFF68708A), fontSize = 13.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                Button(onClick = { (context as? MainActivity)?.authenticateDevice() }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5948F5))) {
                    Icon(Icons.Default.LockOpen, null); Spacer(Modifier.width(8.dp)); Text("Unlock MoneyLog", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PrivacySecurityScreen(onOpenPaymentSettings: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE) }
    var showClearDataConfirm by remember { mutableStateOf(false) }
    var clearDataMessage by remember { mutableStateOf("") }
    var lockEnabled by remember { mutableStateOf(AppLockRuntime.isConfigured(context)) }
    var lockMessage by remember { mutableStateOf("") }
    LazyColumn(modifier = Modifier.fillMaxSize().background(appPageBrush()), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { Text("Privacy & Security", fontSize = 26.sp, color = Ink, fontWeight = FontWeight.Bold); Text("Understand how your data is handled", color = Muted, fontSize = 13.sp) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(19.dp)) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(CircleShape).background(IncomeTint), contentAlignment = Alignment.Center) { Icon(Icons.Default.Lock, null, tint = IncomeGreen) }
                        Spacer(Modifier.width(11.dp))
                        Column { Text("Local data storage", color = Ink, fontWeight = FontWeight.Bold); Text("Transactions and loans stay on this device", color = Muted, fontSize = 11.sp) }
                    }
                    HorizontalDivider(color = Color(0xFFEDEFF4))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(CircleShape).background(SkyTint), contentAlignment = Alignment.Center) { Icon(Icons.Default.NotificationsActive, null, tint = Blue) }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) { Text("Notification access", color = Ink, fontWeight = FontWeight.SemiBold); Text("Manage whether MoneyLog may show notifications in Android settings", color = Muted, fontSize = 11.sp) }
                        Icon(Icons.Default.ChevronRight, null, tint = Muted)
                    }
                    OutlinedButton(onClick = onOpenPaymentSettings, modifier = Modifier.fillMaxWidth()) { Text("Open Android notification settings") }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(19.dp)) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(CircleShape).background(LavenderTint), contentAlignment = Alignment.Center) { Icon(Icons.Default.Fingerprint, null, tint = Purple) }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("App lock", color = Ink, fontWeight = FontWeight.Bold)
                            Text(if (lockEnabled) "Device authentication is enabled" else "Protect MoneyLog when you leave the app", color = Muted, fontSize = 11.sp)
                        }
                        Switch(
                            checked = lockEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
                                    if (keyguard.isDeviceSecure) {
                                        prefs.edit().putBoolean("app_lock_enabled", true).remove("app_lock_pin_hash").remove("app_lock_pin_salt").apply()
                                        lockEnabled = true
                                        lockMessage = "App lock enabled. Device authentication will be required when you return to MoneyLog."
                                    } else {
                                        lockMessage = "Set a screen lock on your phone first, then enable App Lock."
                                        context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                                    }
                                } else {
                                    prefs.edit().putBoolean("app_lock_enabled", false).remove("app_lock_pin_hash").remove("app_lock_pin_salt").apply()
                                    lockEnabled = false
                                    AppLockRuntime.isLocked = false
                                    lockMessage = "App lock disabled."
                                }
                            }
                        )
                    }
                    Text(
                        "Uses your phone's fingerprint or face authentication, with your device PIN, pattern or password as fallback. MoneyLog locks when it goes to the background.",
                        color = Muted,
                        fontSize = 11.sp
                    )
                    if (lockMessage.isNotBlank()) Text(lockMessage, color = Muted, fontSize = 11.sp)
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = appGlassSurface()),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, ExpenseRed.copy(alpha = .35f))
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.DeleteForever, null, tint = ExpenseRed, modifier = Modifier.size(24.dp))
                        Text("Clear app data", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Text(
                        "Permanently removes locally saved transactions, loans, budgets, notes, tags, categories, and app preferences. Export a backup first. This cannot be undone.",
                        color = Muted,
                        fontSize = 12.sp
                    )
                    Button(
                        onClick = { showClearDataConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                        shape = RoundedCornerShape(13.dp)
                    ) {
                        Icon(Icons.Default.DeleteForever, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Clear all app data")
                    }
                    if (clearDataMessage.isNotBlank()) Text(clearDataMessage, color = Muted, fontSize = 12.sp)
                }
            }
        }
        item { InfoCard("Backups contain sensitive information", "Automatic backups are JSON files and are not encrypted by the current backup worker. Local exports stay on your device until you share them; Google Drive backups are written to the folder you connect. Keep that folder private.", Icons.Default.PrivacyTip) }
        item { InfoCard("Clear app data", "Clearing Android app storage or uninstalling may remove locally saved records. Export a backup first if you need to keep them.", Icons.Default.DeleteOutline) }
    }
    if (showClearDataConfirm) {
        AlertDialog(
            onDismissRequest = { showClearDataConfirm = false },
            title = { Text("Delete all MoneyLog data?", color = Ink, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This permanently deletes all locally saved transactions, loans, budgets, money notes, tags, categories, app lock settings, and preferences on this device. Export a backup first if you may need these records. This action cannot be undone.",
                    color = Muted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val cleared = prefs.edit().clear().commit()
                    showClearDataConfirm = false
                    if (cleared) {
                        AppLockRuntime.isLocked = false
                        clearDataMessage = "Local app data cleared."
                        (context as? android.app.Activity)?.recreate()
                    } else {
                        clearDataMessage = "Could not clear app data. Please try again."
                    }
                }) { Text("Delete all data", color = ExpenseRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataConfirm = false }) { Text("Cancel", color = Ink) }
            },
            containerColor = appGlassSurface(),
            shape = RoundedCornerShape(24.dp)
        )
    }

}


@Composable
private fun NotificationsSettingsScreen(onOpenPaymentSettings: () -> Unit, onPreferenceChanged: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("open_finance_data", android.content.Context.MODE_PRIVATE) }
        var emiReminder by remember { mutableStateOf(preferences.getBoolean("settings_emi_reminders", true)) }
    var budgetAlerts by remember { mutableStateOf(preferences.getBoolean("settings_budget_alerts", true)) }
    var monthlySummary by remember { mutableStateOf(preferences.getBoolean("settings_monthly_summary", false)) }
    fun persist(key: String, value: Boolean) { preferences.edit().putBoolean(key, value).apply() }
    LazyColumn(modifier = Modifier.fillMaxSize().background(appPageBrush()), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { Text("Notifications", fontSize = 26.sp, color = Ink, fontWeight = FontWeight.Bold); Text("Choose which MoneyLog alerts you want", color = Muted, fontSize = 13.sp) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(19.dp)) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Transaction capture", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("MoneyLog does not read payment alerts or connect to banks. Use Android settings to control whether this app may show notifications.", color = Muted, fontSize = 12.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NotificationsActive, null, tint = Green)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) { Text("Android app notifications", color = Ink, fontWeight = FontWeight.Medium); Text("Manage this permission in Android settings", color = Muted, fontSize = 11.sp) }
                        TextButton(onClick = onOpenPaymentSettings) { Text("Open Android settings") }
                    }
                    Button(onClick = onOpenPaymentSettings, modifier = Modifier.fillMaxWidth()) { Text("Open Android notification settings") }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(19.dp)) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Reminders & summaries", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    SettingToggleRow("EMI reminders", "Enable or disable scheduled EMI reminders", emiReminder) { emiReminder = it; persist("settings_emi_reminders", it); onPreferenceChanged() }
                    HorizontalDivider(color = Color(0xFFEDEFF4))
                    SettingToggleRow("Budget alerts", "Preference saved on this device", budgetAlerts) { budgetAlerts = it; persist("settings_budget_alerts", it) }
                    HorizontalDivider(color = Color(0xFFEDEFF4))
                    SettingToggleRow("Monthly summary", "Preference saved on this device", monthlySummary) { monthlySummary = it; persist("settings_monthly_summary", it) }
                }
            }
        }
        item { Text("Reminder toggles save your preferences. Scheduled push notifications for these three options are not yet wired up in this build.", color = Muted, fontSize = 11.sp) }
    }
}

@Composable
private fun SettingToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Ink, fontWeight = FontWeight.Medium, fontSize = 13.sp)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun AboutSettingsScreen() {
    LazyColumn(modifier = Modifier.fillMaxSize().background(appPageBrush()), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Box(Modifier.size(72.dp).clip(CircleShape).background(Green), contentAlignment = Alignment.Center) { Text("M", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Bold) }
                    Text("MoneyLog", color = Ink, fontWeight = FontWeight.Bold, fontSize = 23.sp)
                    Text("Finance Tracker", color = Muted)
                    Text("Your money, clearly.", color = Green, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item { Text("About MoneyLog", fontSize = 25.sp, color = Ink, fontWeight = FontWeight.Bold) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Row { Text("App", Modifier.weight(1f), color = Muted); Text("MoneyLog: Finance Tracker", color = Ink, fontWeight = FontWeight.Medium) }
                    HorizontalDivider(color = Color(0xFFEDEFF4))
                    Row { Text("Version", Modifier.weight(1f), color = Muted); Text("1.0.0", color = Ink, fontWeight = FontWeight.Medium) }
                    HorizontalDivider(color = Color(0xFFEDEFF4))
                    Row { Text("Data storage", Modifier.weight(1f), color = Muted); Text("On device", color = Ink, fontWeight = FontWeight.Medium) }
                }
            }
        }
        item { InfoCard("Built for everyday money tracking", "Record income and expenses, manage categories and tags, track loans and EMIs, review budgets, and export your records when needed.", Icons.Default.Favorite) }
        item { InfoCard("Please verify your records", "MoneyLog is a personal tracking tool. Imported transactions and estimated loan schedules should be checked against your bank or lender statements.", Icons.Default.Info) }
    }
}

@Composable
private fun CreditHealthScreen() {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("open_finance_data", android.content.Context.MODE_PRIVATE) }
    var scoreText by remember { mutableStateOf(preferences.getInt("user_reported_credit_score", 0).takeIf { it in 300..900 }?.toString() ?: "") }
    var scoreDraft by remember { mutableStateOf(scoreText) }
    var showScoreEditor by remember { mutableStateOf(false) }
    var scoreMessage by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf("Credit score") }
    val enteredScore = scoreText.toIntOrNull()?.takeIf { it in 300..900 }
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("CIBIL & Credit Health", fontSize = 26.sp, color = Ink, fontWeight = FontWeight.Bold) }
        item {
            InfoCard(
                "Offline credit health",
                "MoneyLog does not connect to CIBIL or any credit bureau. You can manually enter the score shown on your own report; it remains user-reported and is not verified by this app.",
                Icons.Default.VerifiedUser
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("Credit score", "Recommendations").forEach { option ->
                    FilterChip(selected = selected == option, onClick = { selected = option }, label = { Text(option) }, leadingIcon = { Icon(if (option == "Credit score") Icons.Default.VerifiedUser else Icons.Default.Lightbulb, null) })
                }
            }
        }
        if (selected == "Credit score") {
            item {
                Column(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(22.dp)).padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Your reported credit score", color = Muted, fontSize = 13.sp)
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(154.dp)) {
                        CircularProgressIndicator(
                            progress = { (enteredScore ?: 0).toFloat() / 900f },
                            modifier = Modifier.fillMaxSize(),
                            color = Green,
                            trackColor = Mint,
                            strokeWidth = 11.dp
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(enteredScore?.toString() ?: "—", fontSize = 38.sp, fontWeight = FontWeight.Bold, color = Ink)
                            Text("of 900", color = Muted, fontSize = 12.sp)
                        }
                    }
                    Text(if (enteredScore == null) "No score entered" else when {
                        enteredScore >= 750 -> "Strong reported score"
                        enteredScore >= 700 -> "Good reported score"
                        enteredScore >= 650 -> "Fair reported score"
                        else -> "Needs attention"
                    }, color = Green, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Button(onClick = { scoreDraft = scoreText; showScoreEditor = true }, modifier = Modifier.fillMaxWidth()) { Text(if (enteredScore == null) "Enter score from your report" else "Update reported score") }
                    Text("User-reported only. This score is entered from your own credit report and saved on this device; it is not fetched from or verified by TransUnion CIBIL.", color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                    if (scoreMessage.isNotBlank()) Text(scoreMessage, color = Green, fontSize = 12.sp)
                }
            }
            item { InfoCard("What affects your score?", "Repayment history, credit utilisation, length of credit history, credit mix and recent enquiries can influence a credit score. This app cannot assess your actual bureau factors without a verified report.", Icons.Default.Insights) }
            item { InfoCard("Check your credit report safely", "Use the official TransUnion CIBIL website to view your report. MoneyLog does not request your bureau password or OTP and does not import or verify a live report.", Icons.Default.OpenInNew) }
        } else {
            item { InfoCard("Protect your payment history", "Pay every EMI by its due date and keep enough balance before the auto-debit date. Set reminders a few days early.", Icons.Default.EventAvailable) }
            item { InfoCard("Manage credit utilisation", "Try to keep revolving credit-card utilisation low, ideally below 30%, and pay the full statement balance when possible.", Icons.Default.PieChart) }
            item { InfoCard("Avoid unnecessary applications", "Multiple loan or card applications in a short period can create hard enquiries. Compare total cost and fees before applying.", Icons.Default.Rule) }
            item { InfoCard("Review your report", "Check the official report for accounts you do not recognize, incorrect late payments, and outdated balances. Raise a dispute with the bureau/lender if needed.", Icons.Default.FactCheck) }
        }
    }
    if (showScoreEditor) {
        AlertDialog(
            onDismissRequest = { showScoreEditor = false },
            title = { Text("Enter reported credit score") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter the score shown on your latest credit report (300–900).", color = Muted, fontSize = 13.sp)
                    OutlinedTextField(
                        value = scoreDraft,
                        onValueChange = { value -> scoreDraft = value.filter { it.isDigit() }.take(3) },
                        label = { Text("Credit score") },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = scoreDraft.toIntOrNull()
                    if (parsed != null && parsed in 300..900) {
                        preferences.edit().putInt("user_reported_credit_score", parsed).apply()
                        scoreText = parsed.toString()
                        scoreMessage = "Score saved on this device."
                        showScoreEditor = false
                    } else {
                        scoreMessage = "Enter a whole-number score from 300 to 900."
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showScoreEditor = false }) { Text("Cancel") } }
        )
    }
}
@Composable
private fun BackupSecurityScreen(
    onExportBackup: () -> Unit,
    onConnectDrive: () -> Unit,
    onConnectOneDrive: () -> Unit,
    onDisconnectOneDrive: () -> Unit,
    oneDriveConnected: Boolean,
    oneDriveDeviceCode: OneDriveDeviceCode?,
    oneDriveBackupItems: List<OneDriveBackupItem>,
    isLoadingOneDriveBackups: Boolean,
    onLoadOneDriveBackups: () -> Unit,
    onRestoreOneDriveBackup: (OneDriveBackupItem) -> Unit,
    onOpenOneDriveSignIn: () -> Unit,
    onCancelOneDriveSignIn: () -> Unit,
    onChooseDeviceFolder: () -> Unit,
    onBackupNow: () -> Unit,
    driveStatus: String,
    onRestoreBackup: () -> Unit,
    onExportCsv: () -> Unit,
    message: String
) {
    val backupContext = LocalContext.current
    val backupPreferences = remember { backupContext.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE) }
    var automaticBackup by remember { mutableStateOf(backupPreferences.getBoolean("automatic_backup_enabled", false)) }
    var backupFrequency by remember { mutableStateOf(backupPreferences.getString("automatic_backup_frequency", "daily") ?: "daily") }
    var backupDestination by remember { mutableStateOf(backupPreferences.getString("automatic_backup_destination", "device") ?: "device") }
    var backupScheduleMessage by remember { mutableStateOf("") }
    var backupDisplayStatus by remember { mutableStateOf(driveStatus) }
    var showOneDriveRestoreDialog by remember { mutableStateOf(false) }
    LaunchedEffect(driveStatus) { backupDisplayStatus = driveStatus }
    LaunchedEffect(Unit) {
        backupDisplayStatus = backupPreferences.getString("drive_backup_status", driveStatus) ?: driveStatus
        if (automaticBackup) backupScheduleMessage = scheduleAutomaticBackup(backupContext)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(appPageBrush()),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Backup & Export", fontSize = 26.sp, color = Ink, fontWeight = FontWeight.Bold)
            Text("Keep a safe copy of your financial records", color = Muted, fontSize = 13.sp)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Autorenew, null, tint = IncomeGreen, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Automatic Backup", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Configure a recurring backup schedule", color = Muted, fontSize = 12.sp)
                        }
                        Switch(checked = automaticBackup, onCheckedChange = {
                            automaticBackup = it
                            backupPreferences.edit().putBoolean("automatic_backup_enabled", it).apply()
                            backupScheduleMessage = scheduleAutomaticBackup(backupContext, updateExisting = true)
                        })
                    }
                    Text("Frequency", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf("daily" to "Daily", "weekly" to "Weekly", "monthly" to "Monthly").forEach { (value, label) ->
                            val selected = backupFrequency == value
                            Surface(onClick = { backupFrequency = value; backupPreferences.edit().putString("automatic_backup_frequency", value).apply(); backupScheduleMessage = scheduleAutomaticBackup(backupContext, updateExisting = true) },
                                color = if (selected) Green else Page, shape = RoundedCornerShape(12.dp),
                                border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, Muted.copy(alpha = .25f))) {
                                Text(label, modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                    color = if (selected) Color.White else Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Text("Destination", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("device" to "Device", "drive" to "Google Drive", "onedrive" to "OneDrive").forEach { (value, label) ->
                            val selected = backupDestination == value
                            Surface(
                                modifier = Modifier.weight(1f),
                                onClick = { backupDestination = value; backupPreferences.edit().putString("automatic_backup_destination", value).apply(); backupScheduleMessage = scheduleAutomaticBackup(backupContext, updateExisting = true) },
                                color = if (selected) Green else Page, shape = RoundedCornerShape(12.dp),
                                border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, Muted.copy(alpha = .25f))) {
                                Text(label, modifier = Modifier.padding(horizontal = 5.dp, vertical = 10.dp),
                                    color = if (selected) Color.White else Ink, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                            }
                        }
                    }
                    val destinationLabel = when (backupDestination) { "drive" -> "Google Drive"; "onedrive" -> "OneDrive"; else -> "Local device" }
                    Text(if (!automaticBackup) "Automatic backup is off." else "Enabled: ${backupFrequency} · $destinationLabel",
                        color = Muted, fontSize = 11.sp)
                    Text(backupScheduleMessage.ifBlank { if (automaticBackup) "Automatic backup schedule is active." else "Enable automatic backup to create recurring backups." }, color = Muted, fontSize = 11.sp)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudSync, null, tint = IncomeGreen, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(when (backupDestination) { "drive" -> "Google Drive automatic backup"; "onedrive" -> "OneDrive automatic backup"; else -> "Device automatic backup" }, color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(backupDisplayStatus, color = Muted, fontSize = 12.sp)
                        }
                    }
                    Text(when (backupDestination) {
                        "drive" -> "Google Drive backups use the folder you select. MoneyLog keeps the latest 30 backup files."
                        "onedrive" -> "OneDrive backups are saved in a private MoneyLog Backups folder. MoneyLog keeps the latest 30 backup files."
                        else -> "Choose a folder on this device. MoneyLog creates dated JSON backups there and keeps the latest 30 files."
                    }, color = Muted, fontSize = 12.sp)
                    when (backupDestination) {
                        "device" -> OutlinedButton(onClick = onChooseDeviceFolder, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.FolderOpen, null); Spacer(Modifier.width(8.dp)); Text("Choose device backup folder") }
                        "drive" -> OutlinedButton(onClick = onConnectDrive, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.FolderOpen, null); Spacer(Modifier.width(8.dp)); Text("Connect Google Drive folder") }
                        else -> {
                            if (oneDriveConnected) {
                                OutlinedButton(onClick = onDisconnectOneDrive, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.CloudDone, null); Spacer(Modifier.width(8.dp)); Text("Disconnect OneDrive") }
                                OutlinedButton(onClick = { showOneDriveRestoreDialog = true; onLoadOneDriveBackups() }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Restore, null); Spacer(Modifier.width(8.dp)); Text("Restore from OneDrive") }
                            } else {
                                OutlinedButton(onClick = onConnectOneDrive, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Cloud, null); Spacer(Modifier.width(8.dp)); Text("Connect OneDrive") }
                            }
                            if (BuildConfig.MICROSOFT_CLIENT_ID.isBlank()) {
                                Text("OneDrive sign-in requires the Microsoft application Client ID to be added to the build configuration.", color = Muted, fontSize = 11.sp)
                            }
                        }
                    }
                    Button(onClick = onBackupNow, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Green)) { Icon(Icons.Default.CloudUpload, null); Spacer(Modifier.width(8.dp)); Text("Back up now") }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).clip(CircleShape).background(IncomeTint), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.CloudUpload, null, tint = IncomeGreen, modifier = Modifier.size(23.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Back up your data", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Export transactions, loans and settings to a file.", color = Muted, fontSize = 12.sp)
                        }
                    }
                    Button(onClick = onExportBackup, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(15.dp), colors = ButtonDefaults.buttonColors(containerColor = Green)) {
                        Icon(Icons.Default.FileDownload, null); Spacer(Modifier.width(8.dp)); Text("Create backup (JSON)")
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).clip(CircleShape).background(LavenderTint), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Restore, null, tint = Purple, modifier = Modifier.size(23.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Restore data", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Load a previous MoneyLog JSON backup.", color = Muted, fontSize = 12.sp)
                        }
                    }
                    OutlinedButton(onClick = onRestoreBackup, modifier = Modifier.fillMaxWidth().height(46.dp), shape = RoundedCornerShape(15.dp)) {
                        Icon(Icons.Default.Restore, null); Spacer(Modifier.width(8.dp)); Text("Restore from file")
                    }
                }
            }
        }
        item {
            Text("Export data", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
                    Row(Modifier.fillMaxWidth().clickable(onClick = onExportCsv).padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(SkyTint), contentAlignment = Alignment.Center) { Icon(Icons.Default.Description, null, tint = Blue) }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) { Text("Export as CSV", color = Ink, fontWeight = FontWeight.SemiBold); Text("Transactions for spreadsheets", color = Muted, fontSize = 11.sp) }
                        Icon(Icons.Default.FileDownload, null, tint = Green)
                    }
                    HorizontalDivider(color = Color(0xFFEDEFF4))
                    Row(Modifier.fillMaxWidth().clickable(onClick = onExportBackup).padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(IncomeTint), contentAlignment = Alignment.Center) { Icon(Icons.Default.DataObject, null, tint = IncomeGreen) }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) { Text("Export as JSON", color = Ink, fontWeight = FontWeight.SemiBold); Text("Full backup · recommended", color = Muted, fontSize = 11.sp) }
                        Icon(Icons.Default.FileDownload, null, tint = Green)
                    }
                }
            }
        }
        if (message.isNotBlank()) item { InfoCard("Latest operation", message, Icons.Default.CheckCircle) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(Color(0xFFE7F5F3))), shape = RoundedCornerShape(16.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Lock, null, tint = Teal)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Your data stays on your device", color = Teal, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Cloud backups are uploaded only after you connect the selected account. Backup files contain sensitive financial information and are not encrypted by MoneyLog; keep your cloud account protected.", color = Ink, fontSize = 12.sp)
                    }
                }
            }
        }
    }
    if (showOneDriveRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showOneDriveRestoreDialog = false },
            title = { Text("Restore from OneDrive") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isLoadingOneDriveBackups) {
                        CircularProgressIndicator()
                        Text("Loading your OneDrive backups...")
                    } else if (oneDriveBackupItems.isEmpty()) {
                        Text("No MoneyLog backups were found in your OneDrive backup folder.")
                    } else {
                        oneDriveBackupItems.forEach { item ->
                            TextButton(
                                onClick = {
                                    showOneDriveRestoreDialog = false
                                    onRestoreOneDriveBackup(item)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(item.name, color = Ink, fontWeight = FontWeight.SemiBold)
                                    Text(item.modified, color = Muted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { onLoadOneDriveBackups() }) { Text("Refresh") } },
            dismissButton = { TextButton(onClick = { showOneDriveRestoreDialog = false }) { Text("Close") } }
        )
    }
    if (oneDriveDeviceCode != null) {
        AlertDialog(
            onDismissRequest = onCancelOneDriveSignIn,
            title = { Text("Connect OneDrive") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Open Microsoft's sign-in page and enter this one-time code:")
                    Text(oneDriveDeviceCode.userCode, color = Green, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(oneDriveDeviceCode.message, color = Muted, fontSize = 12.sp)
                }
            },
            confirmButton = { TextButton(onClick = onOpenOneDriveSignIn) { Text("Open Microsoft sign-in") } },
            dismissButton = { TextButton(onClick = onCancelOneDriveSignIn) { Text("Cancel") } }
        )
    }
}
@Composable
private fun AppearanceScreen() {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("open_finance_data", android.content.Context.MODE_PRIVATE) }
    var theme by remember { mutableStateOf(preferences.getString("appearance_theme", "Light") ?: "Light") }
    var currency by remember { mutableStateOf(preferences.getString("appearance_currency", "INR (₹)") ?: "INR (₹)") }
    var accent by remember { mutableStateOf(preferences.getString("appearance_accent", "Blue") ?: "Blue") }
    var layout by remember { mutableStateOf(preferences.getString("appearance_layout", "Comfortable") ?: "Comfortable") }
    var monthlyChartStyle by remember { mutableStateOf("Area") }
    var fontSize by remember { mutableStateOf(preferences.getString("appearance_font_size", "Medium") ?: "Medium") }
    var customAccentHex by remember { mutableStateOf(preferences.getString("appearance_custom_accent", "#9333EA") ?: "#9333EA") }
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    LaunchedEffect(theme, accent, layout, fontSize, systemDark, customAccentHex) {
        applyAppearance(theme, accent, layout, fontSize, systemDark, customAccentHex)
    }
    LaunchedEffect(currency) { applyCurrency(currency) }
    val accents = listOf("Green" to Color(0xFF07966F), "Blue" to Color(0xFF1D4ED8), "Purple" to Color(0xFF9333EA), "Orange" to Color(0xFFF59E0B), "Pink" to Color(0xFFF472B6), "Cyan" to Color(0xFF06B6D4))
    val selectedAccent = if (theme == "Custom Colors") parseThemeAccentHex(customAccentHex) else accents.firstOrNull { it.first == accent }?.second ?: Green
    fun save(key: String, value: String) { preferences.edit().putString(key, value).apply() }
    val cardShape = RoundedCornerShape(24.dp)
    val softSurface = appGlassSurface()
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(appPageBrush()),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Themes", fontSize = 27.sp, color = Ink, fontWeight = FontWeight.Bold)
                Text("Shape the look and feel of your MoneyLog experience", color = Muted, fontSize = 13.sp)
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(softSurface)), shape = cardShape, elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Live preview", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Changes apply instantly", color = Muted, fontSize = 11.sp)
                        }
                        Surface(color = selectedAccent.copy(alpha = .12f), shape = RoundedCornerShape(50)) {
                            Text("ACTIVE", Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = selectedAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(appPageBrush()).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(43.dp).clip(RoundedCornerShape(15.dp)).background(selectedAccent), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.AccountBalanceWallet, null, tint = Color.White, modifier = Modifier.size(23.dp))
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Total balance", color = Muted, fontSize = 10.sp)
                            Text("₹ 84,250", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text("Your money at a glance", color = Muted, fontSize = 10.sp)
                        }
                        Box(Modifier.clip(RoundedCornerShape(12.dp)).background(selectedAccent.copy(alpha = .12f)).padding(horizontal = 10.dp, vertical = 7.dp)) {
                            Text("+8.4%", color = selectedAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        listOf("Income" to "₹42,000", "Expense" to "₹18,500").forEachIndexed { index, pair ->
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(15.dp)).background(appPageBrush()).padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(pair.first, color = Muted, fontSize = 10.sp)
                                Text(pair.second, color = if (index == 0) Color(0xFF0E9F85) else ExpenseRed, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(softSurface)), shape = cardShape) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Choose your theme", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Your choice updates the app immediately", color = Muted, fontSize = 11.sp)
                    listOf("Blue Glass", "Purple Glass", "Blue Cyan Glass", "Blue Cyan Purple Glass", "Light Glass", "Ocean", "Classic", "Dark Mode", "Custom Colors").forEach { value ->
                        val selected = when (value) {
                            "Blue Glass", "Purple Glass", "Blue Cyan Glass", "Blue Cyan Purple Glass", "Light Glass", "Ocean", "Emerald Glass", "Rose Glass", "Amber Glass", "Midnight Glass" -> theme == value
                            "Classic" -> theme == "Light" || theme == "System"
                            "Dark Mode" -> theme == "Dark"
                            else -> theme == "Custom Colors"
                        }
                        Row(Modifier.fillMaxWidth().clip(when (value) {
                            "Purple Glass" -> RoundedCornerShape(25.dp)
                            "Emerald Glass" -> RoundedCornerShape(14.dp)
                            "Rose Glass" -> RoundedCornerShape(30.dp)
                            "Amber Glass" -> RoundedCornerShape(18.dp)
                            "Midnight Glass" -> RoundedCornerShape(10.dp)
                            else -> RoundedCornerShape(22.dp)
                        }).background(if (selected) selectedAccent.copy(alpha = .13f) else appCardSurface(Page))
                            .then(if (selected) Modifier.border(1.5.dp, selectedAccent, when (value) {
                                "Purple Glass" -> RoundedCornerShape(25.dp)
                                "Emerald Glass" -> RoundedCornerShape(14.dp)
                                "Rose Glass" -> RoundedCornerShape(30.dp)
                                "Amber Glass" -> RoundedCornerShape(18.dp)
                                "Midnight Glass" -> RoundedCornerShape(10.dp)
                                else -> RoundedCornerShape(22.dp)
                            }) else Modifier)
                            .clickable {
                                theme = when (value) {
                                    "Blue Glass", "Purple Glass", "Blue Cyan Glass", "Blue Cyan Purple Glass", "Light Glass", "Ocean", "Emerald Glass", "Rose Glass", "Amber Glass", "Midnight Glass" -> value
                                    "Classic" -> "Light"
                                    "Dark Mode" -> "Dark"
                                    else -> "Custom Colors"
                                }
                                if (value in setOf("Blue Glass", "Purple Glass", "Blue Cyan Glass", "Blue Cyan Purple Glass", "Light Glass", "Ocean", "Emerald Glass", "Rose Glass", "Amber Glass", "Midnight Glass")) {
                                    accent = when (value) {
                                        "Purple Glass" -> "Purple"
                                        "Blue Cyan Glass" -> "Blue"
                                        "Blue Cyan Purple Glass" -> "Blue"
                                        "Light Glass" -> "Blue"
                                        "Ocean" -> "Cyan"
                                        "Emerald Glass" -> "Green"
                                        "Rose Glass" -> "Pink"
                                        "Amber Glass" -> "Orange"
                                        "Midnight Glass" -> "Purple"
                                        else -> "Cyan"
                                    }
                                    save("appearance_accent", accent)
                                }
                                save("appearance_theme", theme)
                            }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(38.dp).clip(when (value) { "Purple Glass" -> RoundedCornerShape(18.dp); "Emerald Glass" -> RoundedCornerShape(8.dp); "Rose Glass" -> RoundedCornerShape(20.dp); "Amber Glass" -> RoundedCornerShape(11.dp); "Midnight Glass" -> RoundedCornerShape(7.dp); else -> RoundedCornerShape(14.dp) }).background(when(value) {
                                "Blue Glass" -> Brush.linearGradient(listOf(Color(0xFF168BFF), Color(0xFF8B5CF6), Color(0xFFEC4899)))
                                "Blue Cyan Glass" -> Brush.linearGradient(listOf(Color(0xFF0284C7), Color(0xFF06B6D4)))
                                "Blue Cyan Purple Glass" -> Brush.linearGradient(listOf(Color(0xFF06D9F2), Color(0xFF267BFF), Color(0xFFB13CFF)))
                                "Blue Cyan Purple Glass" -> Brush.linearGradient(listOf(Color(0xFF06D9F2), Color(0xFF267BFF), Color(0xFFB13CFF)))
                                "Purple Glass" -> Brush.linearGradient(listOf(Color(0xFFE2D4FF), Color(0xFF7547D8)))
                                "Emerald Glass" -> Brush.linearGradient(listOf(Color(0xFFB6F5D8), Color(0xFF078A78)))
                                "Rose Glass" -> Brush.linearGradient(listOf(Color(0xFFFFC5DF), Color(0xFFD94691)))
                                "Amber Glass" -> Brush.linearGradient(listOf(Color(0xFFFFD79A), Color(0xFFD97732)))
                                "Midnight Glass" -> Brush.linearGradient(listOf(Color(0xFF5364B8), Color(0xFFB5A8FF)))
                                "Dark Mode" -> SolidColor(Color(0xFF0B1530))
                                "Custom Colors" -> SolidColor(selectedAccent)
                                else -> SolidColor(Color(0xFFE5E7EB))
                            }), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Palette, null, tint = if (value == "Classic") Color(0xFF64748B) else Color.White)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(value, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(when(value) {
                                    "Blue Glass" -> "Blue-to-pink gradient · luminous glass · rounded cards"
                                    "Blue Cyan Glass" -> "Fresh blue and cyan · clean glass · crisp cards"
                                    "Blue Cyan Purple Glass" -> "Deep navy glass · cyan-to-purple gradients · luminous accents"
                                    "Purple Glass" -> "Soft floating cards · extra-rounded corners · violet glow"
                                    "Emerald Glass" -> "Crisp compact cards · teal accents · subtle elevation"
                                    "Rose Glass" -> "Soft pill controls · blush panels · vivid rose gradients"
                                    "Amber Glass" -> "Warm layered surfaces · medium corners · golden highlights"
                                    "Midnight Glass" -> "Sharper edges · cool frosted panels · indigo depth"
                                    "Classic" -> "Clean and simple"
                                    "Dark Mode" -> "Dark surfaces and accents"
                                    else -> "Choose a color below"
                                }, color = Muted, fontSize = 10.sp)
                            }
                            if (selected) Icon(Icons.Default.CheckCircle, null, tint = selectedAccent)
                        }
                    if (theme == "Custom Colors") {
                        Text("Custom accent colour", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        OutlinedTextField(
                            value = customAccentHex,
                            onValueChange = { raw ->
                                val candidate = raw.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(7)
                                customAccentHex = candidate
                                if (candidate.matches(Regex("^#[0-9A-F]{6}$"))) {
                                    save("appearance_custom_accent", candidate)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Hex colour") },
                            placeholder = { Text("#9333EA") },
                            supportingText = { Text("Enter # followed by six hexadecimal digits") },
                            singleLine = true,
                            isError = !customAccentHex.matches(Regex("^#[0-9A-Fa-f]{6}$"))
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            listOf("#9333EA", "#06B6D4", "#1D4ED8", "#F472B6", "#16A34A", "#F59E0B").forEach { hex ->
                                Box(
                                    Modifier.size(34.dp)
                                        .clip(CircleShape)
                                        .background(parseThemeAccentHex(hex))
                                        .then(
                                            if (customAccentHex.equals(hex, true)) Modifier.border(3.dp, Ink, CircleShape)
                                            else Modifier
                                        )
                                        .clickable {
                                            customAccentHex = hex
                                            save("appearance_custom_accent", hex)
                                        }
                                )
                            }
                        }
                        Text(
                            "This accent is applied across buttons, selections, and highlighted charts.",
                            color = Muted,
                            fontSize = 11.sp
                        )
                    }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(softSurface)), shape = cardShape) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Text("Accent colour", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Pick the highlight colour used for key actions", color = Muted, fontSize = 11.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        accents.forEach { (name, color) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.clickable { accent = name; save("appearance_accent", name) }) {
                                Box(Modifier.size(39.dp).clip(CircleShape).background(color).then(if (accent == name) Modifier.border(3.dp, if (AppDarkTheme) Color.White else Color(0xFF202638), CircleShape) else Modifier), contentAlignment = Alignment.Center) {
                                    if (accent == name) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                Text(name, color = if (accent == name) Ink else Muted, fontSize = 9.sp, fontWeight = if (accent == name) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(softSurface)), shape = cardShape) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Text("Monthly Overview chart", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Choose how the last six months of live income and expenses are displayed.", color = Muted, fontSize = 11.sp)
                    listOf("Area" to "Smooth cyan, blue and purple gradient").forEach { (value, label) ->
                        val selected = monthlyChartStyle == value
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(if (selected) SolidColor(selectedAccent.copy(alpha = .10f)) else appPageBrush())
                                .then(if (selected) Modifier.border(1.dp, selectedAccent, RoundedCornerShape(14.dp)) else Modifier)
                                .clickable {
                                    monthlyChartStyle = value
                                    save("appearance_monthly_chart", value)
                                }.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(
                                if (value == "Area") Brush.horizontalGradient(listOf(Color(0xFF22C9B0), Color(0xFF2878F0), Color(0xFF9B55E8)))
                                else Brush.verticalGradient(listOf(Color(0xFF22B8F0), Color(0xFF2867EA)))
                            ), contentAlignment = Alignment.Center) {
                                Icon(if (value == "Area") Icons.Default.ShowChart else Icons.Default.BarChart, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(if (value == "Area") "Gradient area chart" else "Bar chart", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(label, color = Muted, fontSize = 10.sp)
                            }
                            if (selected) Icon(Icons.Default.CheckCircle, null, tint = selectedAccent)
                        }
                    }
                    Text("Works with Light and Dark appearance themes. Your transaction data and totals are unchanged.", color = Muted, fontSize = 10.sp)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(softSurface)), shape = cardShape) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Interface density", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        listOf("Comfortable", "Compact").forEach { value ->
                            val selected = layout == value
                            Row(Modifier.weight(1f).clip(RoundedCornerShape(15.dp)).background(if (selected) selectedAccent.copy(alpha = .10f) else Page)
                                .then(if (selected) Modifier.border(1.dp, selectedAccent, RoundedCornerShape(15.dp)) else Modifier)
                                .clickable { layout = value; save("appearance_layout", value) }.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                Icon(if (value == "Compact") Icons.Default.ViewCompact else Icons.Default.ViewAgenda, null, tint = if (selected) selectedAccent else Muted, modifier = Modifier.size(19.dp))
                                Column { Text(value, color = Ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold); Text(if (value == "Compact") "More content" else "More space", color = Muted, fontSize = 9.sp) }
                            }
                        }
                    }
                    Text("Text size", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(appPageBrush()).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Small", "Medium", "Large").forEach { value ->
                            val selected = fontSize == value
                            Box(Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(if (selected) selectedAccent else Color.Transparent).clickable { fontSize = value; save("appearance_font_size", value) }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(value, color = if (selected) Color.White else Muted, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(softSurface)), shape = cardShape) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Currency", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Display preference only. Existing transaction values are not converted.", color = Muted, fontSize = 11.sp)
                    listOf("INR (₹)", "USD ($)", "EUR (€)").forEach { value ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { currency = value; save("appearance_currency", value) }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = currency == value, onClick = { currency = value; save("appearance_currency", value) }, colors = RadioButtonDefaults.colors(selectedColor = selectedAccent))
                            Text(value, color = Ink, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
        item {
            Text("Your theme preferences are saved on this device and restored when you reopen MoneyLog.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 3.dp, vertical = 3.dp))
        }
    }
}
private fun parseScheduleDate(raw: String): java.time.LocalDate? {
    val value = raw.trim()
    val patterns = listOf(
        "d MMM yyyy", "dd MMM yyyy", "d-MMM-yyyy", "dd-MMM-yyyy", "d-MMM-yy", "dd-MMM-yy",
        "d/MM/yyyy", "dd/MM/yyyy", "d-MM-yyyy", "dd-MM-yyyy",
        "yyyy-MM-dd", "d MMMM yyyy", "dd MMMM yyyy", "MMM d, yyyy"
    )
    runCatching { return java.time.LocalDate.parse(value) }
    patterns.forEach { pattern ->
        runCatching {
            return java.time.LocalDate.parse(value, java.time.format.DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH))
        }
    }
    listOf("d MMM", "dd MMM", "d MMMM", "dd MMMM").forEach { pattern ->
        runCatching {
            return java.time.LocalDate.parse(value + " " + java.time.LocalDate.now().year, java.time.format.DateTimeFormatter.ofPattern(pattern + " yyyy", Locale.ENGLISH))
        }
    }
    return null
}

internal fun calculatePendingEmiTotal(
    installments: List<Pair<String, Long>>,
    paidDates: Set<String>,
    amountOverrides: Map<String, Long> = emptyMap(),
    alreadyPaidCount: Long = 0L
): Long = installments.withIndex().sumOf { indexed ->
    val (date, scheduledAmount) = indexed.value
    if (indexed.index.toLong() < alreadyPaidCount || date in paidDates) 0L
    else (amountOverrides[date] ?: scheduledAmount).coerceAtLeast(0L)
}

internal fun calculateLoanEmi(principal: Double, annualRatePercent: Double, months: Int): Long? {
    if (!principal.isFinite() || !annualRatePercent.isFinite() ||
        principal <= 0.0 || annualRatePercent < 0.0 || months !in 1..600) return null
    val monthlyRate = annualRatePercent / 1200.0
    val emi = if (monthlyRate == 0.0) principal / months else {
        val denominator = 1.0 - Math.pow(1.0 + monthlyRate, -months.toDouble())
        if (denominator <= 0.0) return null
        principal * monthlyRate / denominator
    }
    if (!emi.isFinite() || emi <= 0.0 || emi > Long.MAX_VALUE.toDouble()) return null
    return kotlin.math.round(emi).toLong().coerceAtLeast(1L)
}

private fun nextLoanDueDate(due: String, today: java.time.LocalDate = java.time.LocalDate.now()): java.time.LocalDate? {
    val raw = due.trim()
    if (raw.isBlank() || raw.equals("Set due date", ignoreCase = true) || raw.equals("Not set", ignoreCase = true)) return null
    runCatching {
        val parsed = java.time.LocalDate.parse(raw)
        val candidate = runCatching { parsed.withYear(today.year) }.getOrNull() ?: return null
        return if (candidate.isBefore(today)) candidate.plusYears(1) else candidate
    }
    val dayMonth = Regex("^\\s*(\\d{1,2})\\s+([A-Za-z]{3,9})(?:\\s+(\\d{4}))?\\s*$").find(raw)
    val monthDay = Regex("^\\s*([A-Za-z]{3,9})\\s+(\\d{1,2})(?:,?\\s+(\\d{4}))?\\s*$").find(raw)
    val match = dayMonth ?: monthDay
    if (match != null) {
        val day = (if (dayMonth != null) match.groupValues[1] else match.groupValues[2]).toIntOrNull() ?: return null
        val monthText = if (dayMonth != null) match.groupValues[2] else match.groupValues[1]
        val explicitYear = (if (dayMonth != null) match.groupValues[3] else match.groupValues[3]).toIntOrNull()
        val month = runCatching {
            java.time.Month.valueOf(monthText.uppercase(Locale.ENGLISH).let { if (it.length > 3) it else it.take(3) }.let {
                when (it) {
                    "JAN" -> "JANUARY"; "FEB" -> "FEBRUARY"; "MAR" -> "MARCH"; "APR" -> "APRIL"
                    "MAY" -> "MAY"; "JUN" -> "JUNE"; "JUL" -> "JULY"; "AUG" -> "AUGUST"
                    "SEP" -> "SEPTEMBER"; "OCT" -> "OCTOBER"; "NOV" -> "NOVEMBER"; "DEC" -> "DECEMBER"
                    else -> it
                }
            })
        }.getOrNull() ?: return null
        if (explicitYear != null) return runCatching { java.time.LocalDate.of(explicitYear, month, day) }.getOrNull()
        var candidate = runCatching { java.time.LocalDate.of(today.year, month, day) }.getOrNull() ?: return null
        if (candidate.isBefore(today)) candidate = runCatching { candidate.plusYears(1) }.getOrNull() ?: return null
        return candidate
    }
    val dayOnly = raw.toIntOrNull()?.takeIf { it in 1..31 } ?: Regex("^\\s*(\\d{1,2})\\b").find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()
    if (dayOnly != null && dayOnly in 1..31) {
        for (offset in 0..12) {
            val month = java.time.YearMonth.from(today).plusMonths(offset.toLong())
            if (dayOnly <= month.lengthOfMonth()) {
                val candidate = month.atDay(dayOnly)
                if (!candidate.isBefore(today)) return candidate
            }
        }
    }
    return null
}

@Composable
private fun LoanDetailsScreen(loan: Loan, onEmiLongPress: (String, Long, String) -> Unit) {
    val firstDueDate = (parseScheduleDate(loan.due) ?: runCatching { loan.startDate.takeIf { it.isNotBlank() }?.let { java.time.LocalDate.parse(it.take(10)) } }.getOrNull() ?: nextLoanDueDate(loan.due))
        ?.plusMonths(loan.paymentsMade.coerceAtLeast(0L))
    var scheduleBalance = loan.balance.toDouble().coerceAtLeast(0.0)
    val monthlyRate = loan.annualRate.coerceAtLeast(0.0) / 1200.0
    // The remaining schedule starts at today's outstanding principal and contains only
    // installments not already counted as paid. This prevents past installments being counted twice.
    // A zero outstanding balance means there is no remaining estimated principal to amortize.
    // Do not manufacture future zero-value EMIs from the original tenure/payment count.
    val scheduleMonths = if (loan.balance <= 0L) 0 else if (loan.totalPayments in 1L..600L)
        (loan.totalPayments - loan.paymentsMade).coerceIn(0L, 600L).toInt()
    else if (loan.emi > 0L) 60 else 0
    val schedule = (0 until scheduleMonths).map { index ->
        val interest = kotlin.math.round(scheduleBalance * monthlyRate).toLong()
        val scheduledPayment = minOf(loan.emi, kotlin.math.ceil(scheduleBalance + interest).toLong())
        val principalPart = (scheduledPayment - interest).coerceAtLeast(0L).coerceAtMost(scheduleBalance.toLong())
        val closingBalance = (scheduleBalance - principalPart).coerceAtLeast(0.0)
        val row = Triple(interest, principalPart, closingBalance.toLong())
        scheduleBalance = closingBalance
        row
    }
    val paymentTooLow = monthlyRate > 0.0 && loan.emi.toDouble() <= loan.balance.toDouble() * monthlyRate
    val emerald = loanAccent(loan.lender)
    val forest = loanAccent(loan.lender)
    val mint = loanTint(loan.lender)
    val page = Color(0xFFF5F7FA)
    val paidGreen = Color(0xFF10B981)
    val paidTint = Color(0xFFE6FBF3)
    val upcomingAmber = Color(0xFFF59E0B)
    val upcomingTint = Color(0xFFFFF7ED)
    val progress = if (loan.originalPrincipal > 0L) ((loan.originalPrincipal - loan.balance).toFloat() / loan.originalPrincipal.toFloat()).coerceIn(0f, 1f) else 0f
    val monthsRemaining = if (loan.balance <= 0L) 0 else if (loan.totalPayments > 0L) (loan.totalPayments - loan.paymentsMade).coerceAtLeast(0L).toInt() else if (loan.emi > 0L) kotlin.math.ceil(loan.balance.toDouble() / loan.emi.toDouble()).toInt().coerceAtLeast(0) else 0
    var totalInterestEstimate = 0L
    var totalRepaymentEstimate = 0L
    var estimateValid = loan.balance > 0L && loan.emi > 0L && !paymentTooLow
    if (estimateValid) {
        var remaining = loan.balance.toDouble()
        var count = 0
        while (remaining > 0.0 && count < 1200) {
            val interest = kotlin.math.round(remaining * monthlyRate).toLong()
            val payment = minOf(loan.emi, kotlin.math.ceil(remaining + interest).toLong())
            val principalPart = payment - interest
            if (principalPart <= 0L) {
                estimateValid = false
                break
            }
            totalInterestEstimate += interest
            totalRepaymentEstimate += payment
            remaining = (remaining - principalPart).coerceAtLeast(0.0)
            count++
        }
        if (count >= 1200 && remaining > 0.0) estimateValid = false
    }
    var selectedSection by remember(loan.lender) { mutableStateOf("Schedule") }
    var selectedScheduleYear by remember(loan.lender) { mutableIntStateOf(java.time.LocalDate.now().year) }
    val scheduleYears = (0 until scheduleMonths).mapNotNull { firstDueDate?.plusMonths(it.toLong())?.year }.distinct().sorted()
    if (scheduleYears.isNotEmpty() && selectedScheduleYear !in scheduleYears) selectedScheduleYear = scheduleYears.first()
    var bankEmiAmount by remember(loan.lender) { mutableStateOf("") }
    var bankEmiDate by remember(loan.lender) { mutableStateOf("") }
    var bankCheckAttempted by remember(loan.lender) { mutableStateOf(false) }
    val context = LocalContext.current
    val schedulePrefs = remember(loan.lender) { context.getSharedPreferences("open_finance_data", android.content.Context.MODE_PRIVATE) }
    var importedSchedule by remember(loan.lender) {
        mutableStateOf(runCatching {
            val raw = schedulePrefs.getString("bank_schedule_${loan.lender}", null) ?: ""
            if (raw.isBlank()) emptyList() else {
                val arr = JSONArray(raw)
                val savedMetadata = runCatching { JSONObject(schedulePrefs.getString("loan_document_metadata_${loan.lender}", "{}") ?: "{}") }.getOrDefault(JSONObject())
                val alreadyPaise = savedMetadata.optString("moneyUnit") == "PAISE"
                (0 until arr.length()).map { n ->
                    val amount = arr.getJSONObject(n).getLong("amount")
                    arr.getJSONObject(n).getString("date").ifBlank { "Date not stated" } to if (alreadyPaise) amount else LoanMoney.rupeesToPaise(amount)
                }
            }
        }.getOrDefault(emptyList()))
    }
    val pendingScheduleRows = if (importedSchedule.isNotEmpty()) importedSchedule else schedule.indices.map { index ->
        val date = firstDueDate?.plusMonths(index.toLong())
            ?.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)).orEmpty()
        val (interest, principalPart, _) = schedule[index]
        date to (interest + principalPart)
    }
    val pendingPaidDates = pendingScheduleRows.mapNotNull { (date, _) ->
        date.takeIf { it.isNotBlank() && schedulePrefs.getString("emi_status_${loan.lender}_${it}", null) == "Paid" }
    }.toSet()
    val pendingAmountOverrides = pendingScheduleRows.mapNotNull { (date, amount) ->
        if (date.isNotBlank() && (schedulePrefs.contains("emi_amount_paise_${loan.lender}_${date}") || schedulePrefs.contains("emi_amount_${loan.lender}_${date}"))) {
            val paiseKey = "emi_amount_paise_${loan.lender}_${date}"
            val legacyKey = "emi_amount_${loan.lender}_${date}"
            val savedAmount = if (importedSchedule.isEmpty()) schedulePrefs.getLong(legacyKey, amount)
                else if (schedulePrefs.contains(paiseKey)) schedulePrefs.getLong(paiseKey, amount)
                else LoanMoney.rupeesToPaise(schedulePrefs.getLong(legacyKey, 0L))
            date to savedAmount
        }
        else null
    }.toMap()
    val totalPendingEmiAmount = calculatePendingEmiTotal(
        installments = pendingScheduleRows,
        paidDates = pendingPaidDates,
        amountOverrides = pendingAmountOverrides,
        alreadyPaidCount = if (importedSchedule.isNotEmpty()) loan.paymentsMade else 0L
    )
    var loanDocumentMetadata by remember(loan.lender) {
        mutableStateOf(runCatching {
            val saved = JSONObject(schedulePrefs.getString("loan_document_metadata_${loan.lender}", "{}") ?: "{}")
            if (saved.optString("moneyUnit") != "PAISE") {
                // The legacy SharedPreferences bank schedule also stored whole rupees.
                // Migrate it in the same one-time unit transition as the metadata rows.
                runCatching {
                    val scheduleKey = "bank_schedule_${loan.lender}"
                    val rawSchedule = schedulePrefs.getString(scheduleKey, null)
                    if (!rawSchedule.isNullOrBlank()) {
                        val schedule = JSONArray(rawSchedule)
                        for (index in 0 until schedule.length()) {
                            val row = schedule.getJSONObject(index)
                            if (row.has("amount") && !row.isNull("amount")) {
                                row.put("amount", LoanMoney.rupeesToPaise(row.getLong("amount")))
                            }
                        }
                        schedulePrefs.edit().putString(scheduleKey, schedule.toString()).apply()
                    }
                }
                listOf("principal", "emi", "totalInterest", "scheduleInterestTotal", "declaredTotalRepayment", "processingFee", "netDisbursedAmount").forEach { key ->
                    if (!saved.isNull(key)) saved.put(key, LoanMoney.rupeesToPaise(saved.optLong(key)))
                }
                saved.optJSONArray("scheduleRows")?.let { rows ->
                    for (index in 0 until rows.length()) {
                        val row = rows.getJSONObject(index)
                        listOf("openingPrincipal", "principal", "interest", "installment", "closingPrincipal").forEach { key ->
                            if (!row.isNull(key)) row.put(key, LoanMoney.rupeesToPaise(row.optLong(key)))
                        }
                    }
                }
                saved.put("moneyUnit", "PAISE")
                schedulePrefs.edit().putString("loan_document_metadata_${loan.lender}", saved.toString()).apply()
            }
            saved
        }.getOrDefault(JSONObject()))
    }
    // Prefer the verified Room schedule; SharedPreferences remains a legacy fallback for existing installs.
    LaunchedEffect(loan.lender) {
        val persisted = withContext(kotlinx.coroutines.Dispatchers.IO) {
            val dao = LoanScheduleDatabase.get(context).loanScheduleDao()
            val latest = dao.latestDocument(loan.lender) ?: return@withContext null
            latest to dao.installments(loan.lender, latest.documentId)
        }
        if (persisted != null) {
            val (record, rows) = persisted
            if (rows.isNotEmpty()) {
                importedSchedule = rows.map { (it.dueDate ?: "Date not stated") to it.installmentAmount }
                val persistedBankSchedule = JSONArray()
                rows.forEach { row ->
                    persistedBankSchedule.put(JSONObject().put("date", row.dueDate ?: "").put("amount", row.installmentAmount).put("installment", row.installmentNumber))
                }
                schedulePrefs.edit().putString("bank_schedule_${loan.lender}", persistedBankSchedule.toString()).apply()
                val rowJson = JSONArray()
                rows.forEach { row ->
                    rowJson.put(JSONObject().put("number", row.installmentNumber)
                        .put("openingPrincipal", row.openingBalance ?: JSONObject.NULL)
                        .put("principal", row.principal).put("interest", row.interest)
                        .put("installment", row.installmentAmount)
                        .put("annualRate", JSONObject.NULL)
                        .put("dueDate", row.dueDate ?: JSONObject.NULL)
                        .put("closingPrincipal", row.closingBalance ?: JSONObject.NULL))
                }
                loanDocumentMetadata = JSONObject()
                    .put("lender", record.lender ?: loan.lender)
                    .put("borrowerName", record.borrowerName ?: JSONObject.NULL)
                    .put("agreementNumber", record.agreementNumber ?: JSONObject.NULL)
                    .put("principal", record.principal ?: JSONObject.NULL)
                    .put("emi", rows.firstOrNull()?.installmentAmount ?: JSONObject.NULL)
                    .put("annualInterestRate", record.annualRatePercent ?: JSONObject.NULL)
                    .put("apr", record.aprPercent ?: JSONObject.NULL)
                    .put("tenureMonths", record.tenureMonths ?: JSONObject.NULL)
                    .put("repaymentStartDate", record.repaymentStartDate ?: JSONObject.NULL)
                    .put("repaymentEndDate", record.repaymentEndDate ?: JSONObject.NULL)
                    .put("totalInterest", record.declaredInterest ?: JSONObject.NULL)
                    .put("scheduleInterestTotal", rows.sumOf { it.interest })
                    .put("declaredTotalRepayment", record.declaredRepayment ?: JSONObject.NULL)
                    .put("scheduleRows", rowJson)
                    .put("roomDocumentId", record.documentId)
                    .put("moneyUnit", "PAISE")
            }
        }
    }
    val importedDocumentBreakdown = remember(loan.lender, loanDocumentMetadata.toString()) {
        runCatching {
            val rows = loanDocumentMetadata.optJSONArray("scheduleRows") ?: JSONArray()
            (0 until rows.length()).map { index -> rows.getJSONObject(index).let { row ->
                LoanDocumentScheduleRow(row.getInt("number"), row.optLong("openingPrincipal", 0L), row.getLong("principal"), row.getLong("interest"), row.getLong("installment"), if (row.has("annualRate") && !row.isNull("annualRate")) row.optDouble("annualRate") else null, if (row.has("dueDate") && !row.isNull("dueDate")) row.optString("dueDate") else null, if (row.has("closingPrincipal") && !row.isNull("closingPrincipal")) row.optLong("closingPrincipal") else null)
            } }
        }.getOrDefault(emptyList())
    }
    val importedOriginalPrincipalPaise = if (!loanDocumentMetadata.isNull("principal")) loanDocumentMetadata.optLong("principal") else LoanMoney.rupeesToPaise(loan.originalPrincipal)
    val leadingPaidScheduleCount = importedSchedule.takeWhile { it.first in pendingPaidDates }.size
    val exactPaidScheduleCount = maxOf(leadingPaidScheduleCount, loan.paymentsMade.coerceAtLeast(0L).coerceAtMost(importedSchedule.size.toLong()).toInt())
    val importedCurrentBalancePaise = if (importedDocumentBreakdown.isNotEmpty()) {
        when {
            exactPaidScheduleCount <= 0 ->
                importedDocumentBreakdown.first().openingPrincipal.takeIf { it > 0L }
            exactPaidScheduleCount >= importedDocumentBreakdown.size -> 0L
            else -> {
                val previous = importedDocumentBreakdown[exactPaidScheduleCount - 1]
                previous.closingPrincipal?.coerceAtLeast(0L)
                    ?: if (previous.openingPrincipal > 0L) {
                        (previous.openingPrincipal - previous.principal).coerceAtLeast(0L)
                    } else null
            }
        }
    } else null
    val importedEmiPaise = if (!loanDocumentMetadata.isNull("emi")) loanDocumentMetadata.optLong("emi")
        else importedSchedule.firstOrNull()?.second
    var pdfMessage by remember(loan.lender) { mutableStateOf("") }
    var pdfBusy by remember(loan.lender) { mutableStateOf(false) }
    val loanPdfScope = rememberCoroutineScope()
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pdfBusy = true
            pdfMessage = ""
            loanPdfScope.launch {
            val result = runCatching {
                val pageExtraction = withContext(kotlinx.coroutines.Dispatchers.IO) { LoanPdfExtractionEngine(context).extract(uri) }
                val extractedText = pageExtraction.combinedText
                val document = LoanDocumentParser.parse(extractedText)
                if (document.scheduleRows.isEmpty()) error("No complete monthly repayment rows could be read from this PDF. No data was saved.")
                val mappedRows = LoanDocumentScheduleMapper.map(document.scheduleRows, document.repaymentStartDate)
                val hasAnyExplicitDueDate = document.scheduleRows.any { !it.dueDate.isNullOrBlank() }
                val hasMissingExplicitDueDate = document.scheduleRows.any { it.dueDate.isNullOrBlank() }
                // Preserve complete lender financial rows when the agreement does not state dates.
                // Never fabricate calendar dates; mixed/invalid date columns remain a hard failure.
                val scheduleHasNoDates = !hasAnyExplicitDueDate && document.repaymentStartDate.isNullOrBlank()
                if (mappedRows.size != document.scheduleRows.size && !scheduleHasNoDates) {
                    error("The PDF schedule has missing, duplicated, invalid or unordered dates/rows. No data was saved.")
                }
                if (hasAnyExplicitDueDate && hasMissingExplicitDueDate) {
                    error("The PDF contains a partially readable due-date column. No dates were guessed and nothing was saved.")
                }
                if (document.tenureMonths != null && document.scheduleRows.size != document.tenureMonths) {
                    error("The PDF states ${document.tenureMonths} installments, but only ${document.scheduleRows.size} complete rows were extracted. No partial schedule was saved.")
                }
                val normalizeKey: (String) -> String = { value -> value.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() } }
                val documentLender = document.lender.orEmpty()
                if (documentLender.isNotBlank() && loan.lender.isNotBlank()) {
                    val actual = normalizeKey(documentLender)
                    val expected = normalizeKey(loan.lender)
                    if (!actual.contains(expected) && !expected.contains(actual)) {
                        error("This PDF names ${documentLender}, but the selected loan is ${loan.lender}. Choose the matching loan before importing.")
                    }
                }
                if (document.principal != null && loan.originalPrincipal > 0L &&
                    document.principal != LoanMoney.rupeesToPaise(loan.originalPrincipal)) {
                    error("The PDF principal ${LoanMoney.formatPaise(document.principal)} does not match this loan's original principal ${Money.format(loan.originalPrincipal)}. No data was saved.")
                }
                val financialRows = document.scheduleRows.map { row ->
                    FinancialScheduleRow(row.installmentNumber, row.dueDate, row.openingPrincipal, row.installment,
                        row.principal, row.interest, row.closingPrincipal)
                }
                val validation = LoanFinancialValidator.validate(
                    financialRows, document.tenureMonths, document.principal, document.totalInterest,
                    document.declaredTotalRepayment, document.processingFee
                )
                if (!validation.accepted) error("Financial validation failed. Nothing was saved: " + validation.errors.joinToString(" "))
                Triple(document, mappedRows, (document.warnings + pageExtraction.warnings + validation.warnings).distinct())
            }
            result.onSuccess { (document, mappedRows, sourceWarnings) ->
                val resolvedLender = document.lender
                    ?: loan.lender.takeIf { it.isNotBlank() }
                    ?: "Lender not identified"
                val financialRowsForRoom = document.scheduleRows.map { row ->
                    FinancialScheduleRow(row.installmentNumber, row.dueDate, row.openingPrincipal, row.installment,
                        row.principal, row.interest, row.closingPrincipal)
                }
                val roomValidation = LoanFinancialValidator.validate(
                    financialRowsForRoom, document.tenureMonths, document.principal,
                    document.totalInterest, document.declaredTotalRepayment, document.processingFee
                )
                VerifiedLoanScheduleRepository(LoanScheduleDatabase.get(context).loanScheduleDao()).save(
                    loan.lender, uri.lastPathSegment ?: "Loan PDF", document, financialRowsForRoom, roomValidation
                )
                val arr = JSONArray()
                document.scheduleRows.forEach { row ->
                    arr.put(JSONObject().put("date", row.dueDate ?: "").put("amount", row.installment).put("installment", row.installmentNumber))
                }
                val savedRows = JSONArray()
                document.scheduleRows.forEach { row ->
                    savedRows.put(JSONObject().put("number", row.installmentNumber)
                        .put("openingPrincipal", row.openingPrincipal).put("principal", row.principal)
                        .put("interest", row.interest).put("installment", row.installment)
                        .put("annualRate", row.annualRate ?: JSONObject.NULL)
                        .put("dueDate", row.dueDate ?: JSONObject.NULL)
                        .put("closingPrincipal", row.closingPrincipal ?: JSONObject.NULL))
                }
                val metadata = JSONObject()
                    .put("lender", resolvedLender)
                    .put("borrowerName", document.borrowerName ?: JSONObject.NULL)
                    .put("agreementNumber", document.loanNumber ?: JSONObject.NULL)
                    .put("principal", document.principal ?: JSONObject.NULL)
                    .put("emi", document.emi ?: JSONObject.NULL)
                    .put("annualInterestRate", document.annualInterestRate ?: JSONObject.NULL)
                    .put("apr", document.apr ?: JSONObject.NULL)
                    .put("tenureMonths", document.tenureMonths ?: JSONObject.NULL)
                    .put("repaymentStartDate", document.repaymentStartDate ?: JSONObject.NULL)
                    .put("repaymentEndDate", document.repaymentEndDate ?: JSONObject.NULL)
                    .put("totalInterest", document.totalInterest ?: JSONObject.NULL)
                    .put("scheduleInterestTotal", document.scheduleRows.sumOf { it.interest })
                    .put("declaredTotalRepayment", document.declaredTotalRepayment ?: JSONObject.NULL)
                    .put("netDisbursedAmount", document.netDisbursedAmount ?: JSONObject.NULL)
                    .put("processingFee", document.processingFee ?: JSONObject.NULL)
                    .put("prepaymentCharge", document.prepaymentCharge ?: JSONObject.NULL)
                    .put("foreclosureCharge", document.foreclosureCharge ?: JSONObject.NULL)
                    .put("bounceCharge", document.bounceCharge ?: JSONObject.NULL)
                    .put("illustrativeSchedule", document.illustrativeSchedule)
                    .put("scheduleRows", savedRows)
                    .put("warnings", JSONArray(sourceWarnings))
                    .put("moneyUnit", "PAISE")
                schedulePrefs.edit()
                    .putString("bank_schedule_${loan.lender}", arr.toString())
                    .putString("loan_document_metadata_${loan.lender}", metadata.toString())
                    .apply()
                importedSchedule = document.scheduleRows.map { (it.dueDate ?: "Date not stated") to it.installment }
                loanDocumentMetadata = metadata
                val totalInstallments = LoanMoney.sumPaise(document.scheduleRows.map { it.installment })
                val totalPrincipal = LoanMoney.sumPaise(document.scheduleRows.map { it.principal })
                val totalInterest = LoanMoney.sumPaise(document.scheduleRows.map { it.interest })
                pdfMessage = "Imported ${document.scheduleRows.size} installments · EMI total ${LoanMoney.formatPaise(totalInstallments)} · Principal ${LoanMoney.formatPaise(totalPrincipal)} · Interest ${LoanMoney.formatPaise(totalInterest)}. Source authenticity is not verified; confirm with your lender." +
                    if (sourceWarnings.isNotEmpty()) " Review ${sourceWarnings.size} document warning(s) in Loan Overview." else ""
            }.onFailure { error ->
                pdfMessage = error.message ?: "Could not validate this PDF. No schedule was saved."
            }
            pdfBusy = false
            }
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(if (AppBlueGlass) appPageBrush() else SolidColor(page)),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AccountBalance, contentDescription = null, tint = emerald, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Loan Details & EMI Schedule", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    if (loan.borrowerName.isNotBlank()) Text("Borrower: ${loan.borrowerName}", color = Muted, fontSize = 12.sp)
                        if (loan.agreementNumber.isNotBlank()) Text("Agreement / Loan No.: ${loan.agreementNumber}", color = Muted, fontSize = 12.sp)
                        Text(loanDocumentMetadata.optString("lender").takeIf { it.isNotBlank() } ?: loan.lender.ifBlank { "Lender not identified" }, color = Muted, fontSize = 12.sp)
                }
                Box(Modifier.clip(RoundedCornerShape(50)).background(mint).padding(horizontal = 10.dp, vertical = 7.dp)) {
                    Text("TRACKED", color = forest, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(20.dp)) {
                Row(Modifier.fillMaxWidth().padding(vertical = 17.dp, horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("MONTHLY EMI", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(7.dp))
                        Text(importedEmiPaise?.let { LoanMoney.formatPaise(it) } ?: Money.format(loan.emi), color = forest, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                    Box(Modifier.width(1.dp).height(42.dp).background(page))
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("TOTAL INTEREST*", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
                        Spacer(Modifier.height(7.dp))
                        Text(if (importedDocumentBreakdown.isNotEmpty()) LoanMoney.formatPaise(LoanMoney.sumPaise(importedDocumentBreakdown.drop(loan.paymentsMade.coerceIn(0L, importedDocumentBreakdown.size.toLong()).toInt()).map { it.interest })) else if (estimateValid) Money.format(totalInterestEstimate) else "—", color = forest, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
                    }
                    Box(Modifier.width(1.dp).height(42.dp).background(page))
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("TOTAL PENDING EMI", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
                        Spacer(Modifier.height(7.dp))
                        Text(if (importedSchedule.isNotEmpty()) LoanMoney.formatPaise(totalPendingEmiAmount) else Money.format(totalPendingEmiAmount), color = forest, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(forest)), shape = RoundedCornerShape(22.dp)) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(98.dp)) {
                        CircularProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxSize(), color = Color(0xFF34D399), trackColor = Color.White.copy(alpha = .18f), strokeWidth = 8.dp, strokeCap = StrokeCap.Round)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${(progress * 100).toInt()}%", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                            Text("reduced", color = Color.White.copy(alpha = .75f), fontSize = 10.sp)
                        }
                    }
                    Spacer(Modifier.width(18.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("OUTSTANDING BALANCE", color = Color.White.copy(alpha = .78f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(importedCurrentBalancePaise?.let { LoanMoney.formatPaise(it) } ?: Money.format(loan.balance), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text(if (loan.emi > 0L) "About $monthsRemaining EMI(s) remaining" else "Add an EMI to estimate remaining term", color = Color.White.copy(alpha = .85f), fontSize = 11.sp)
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)), color = Color(0xFF34D399), trackColor = Color.White.copy(alpha = .2f))
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (AppBlueGlass) Color(0x99FFFFFF) else Color.White).then(if (AppBlueGlass) Modifier.border(1.dp, GlassBorder, RoundedCornerShape(14.dp)) else Modifier).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Schedule", "Overview", "Bank Verify").forEach { section ->
                    val selected = selectedSection == section
                    Box(Modifier.weight(if (section == "Bank Verify") 1.2f else 1f).clip(RoundedCornerShape(11.dp)).background(if (selected) forest else Color.Transparent).clickable { selectedSection = section }.padding(horizontal = 5.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text(section, color = if (selected) Color.White else Muted, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        if (selectedSection == "Overview") {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Loan overview", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        LoanOverviewRow("Original principal", if (importedSchedule.isNotEmpty()) LoanMoney.formatPaise(importedOriginalPrincipalPaise) else Money.format(loan.originalPrincipal))
                        LoanOverviewRow("Current outstanding", importedCurrentBalancePaise?.let { LoanMoney.formatPaise(it) } ?: Money.format(loan.balance))
                        LoanOverviewRow("Monthly EMI", importedEmiPaise?.let { LoanMoney.formatPaise(it) } ?: Money.format(loan.emi))
                        LoanOverviewRow("Annual interest rate", if (loan.annualRate > 0.0) "${loan.annualRate}%" else "Not stated in source document")
                        LoanOverviewRow("Payments recorded", loan.paymentsMade.toString())
                        if (!loanDocumentMetadata.isNull("apr")) LoanOverviewRow("Document APR", loanDocumentMetadata.optDouble("apr").toString() + "%")
                        if (!loanDocumentMetadata.isNull("processingFee")) LoanOverviewRow("Document processing fee", LoanMoney.formatPaise(loanDocumentMetadata.optLong("processingFee")))
                        if (!loanDocumentMetadata.isNull("totalInterest")) LoanOverviewRow("Document total interest", LoanMoney.formatPaise(loanDocumentMetadata.optLong("totalInterest")))
                        if (!loanDocumentMetadata.isNull("declaredTotalRepayment")) LoanOverviewRow("Document-declared total repayment", LoanMoney.formatPaise(loanDocumentMetadata.optLong("declaredTotalRepayment")))
                        if (!loanDocumentMetadata.isNull("netDisbursedAmount")) LoanOverviewRow("Net disbursed amount", LoanMoney.formatPaise(loanDocumentMetadata.optLong("netDisbursedAmount")))
                        if (!loanDocumentMetadata.isNull("borrowerName")) LoanOverviewRow("Document borrower", loanDocumentMetadata.optString("borrowerName"))
                        if (!loanDocumentMetadata.isNull("agreementNumber")) LoanOverviewRow("Agreement number", loanDocumentMetadata.optString("agreementNumber"))
                        if (!loanDocumentMetadata.isNull("principal")) LoanOverviewRow("Document principal", LoanMoney.formatPaise(loanDocumentMetadata.optLong("principal")))
                        if (!loanDocumentMetadata.isNull("emi")) LoanOverviewRow("Document EMI", LoanMoney.formatPaise(loanDocumentMetadata.optLong("emi")))
                        if (!loanDocumentMetadata.isNull("tenureMonths")) LoanOverviewRow("Document tenure", loanDocumentMetadata.optString("tenureMonths") + " months")
                        if (!loanDocumentMetadata.isNull("loanId")) LoanOverviewRow("Document loan ID", loanDocumentMetadata.optString("loanId"))
                        if (!loanDocumentMetadata.isNull("prepaymentCharge")) LoanOverviewRow("Prepayment charges", loanDocumentMetadata.optString("prepaymentCharge"))
                        if (!loanDocumentMetadata.isNull("foreclosureCharge")) LoanOverviewRow("Foreclosure charges", loanDocumentMetadata.optString("foreclosureCharge"))
                        if (!loanDocumentMetadata.isNull("repaymentStartDate")) LoanOverviewRow("Repayment starts", loanDocumentMetadata.optString("repaymentStartDate"))
                        if (!loanDocumentMetadata.isNull("repaymentEndDate")) LoanOverviewRow("Repayment ends", loanDocumentMetadata.optString("repaymentEndDate"))
                        if (!loanDocumentMetadata.isNull("annualInterestRate")) LoanOverviewRow("Annual interest rate", loanDocumentMetadata.optString("annualInterestRate") + "%")
                        if (!loanDocumentMetadata.isNull("scheduleInterestTotal")) LoanOverviewRow("Total schedule interest", LoanMoney.formatPaise(loanDocumentMetadata.optLong("scheduleInterestTotal")))
                        if (!loanDocumentMetadata.isNull("bounceCharge")) LoanOverviewRow("Bounce charges", loanDocumentMetadata.optString("bounceCharge"))
                        if (importedDocumentBreakdown.isNotEmpty()) {
                            HorizontalDivider(color = page)
                            Text("Repayment breakdown extracted from PDF", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            if (loanDocumentMetadata.optBoolean("illustrativeSchedule")) Text("Illustrative only — confirm the final schedule with the lender.", color = Color(0xFFB45309), fontSize = 10.sp)
                            importedDocumentBreakdown.forEach { row ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("EMI " + row.installmentNumber, color = Ink, fontSize = 10.sp, modifier = Modifier.weight(.7f))
                                    Text("P " + LoanMoney.formatPaise(row.principal), color = Muted, fontSize = 10.sp, modifier = Modifier.weight(1f))
                                    Text("I " + LoanMoney.formatPaise(row.interest), color = Muted, fontSize = 10.sp, modifier = Modifier.weight(1f))
                                    Text(LoanMoney.formatPaise(row.installment), color = Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        val savedWarnings = loanDocumentMetadata.optJSONArray("warnings")
                        if (savedWarnings != null && savedWarnings.length() > 0) {
                            Text("Source document warnings", color = Color(0xFF9A5B00), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            (0 until savedWarnings.length()).forEach { index -> Text("• " + savedWarnings.getString(index), color = Color(0xFF7C4A03), fontSize = 10.sp) }
                        }
                        Text("Progress is estimated from the principal and outstanding balance entered in MoneyLog.", color = Muted, fontSize = 11.sp)
                    }
                }
            }
        } else {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (selectedSection == "Bank Verify") "Bank Schedule Verify" else "EMI Schedule", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(if (selectedSection == "Bank Verify") "Compare your lender statement" else if (importedSchedule.isNotEmpty()) "All installments · exact PDF values" else "All installments · estimate", color = Muted, fontSize = 11.sp)
                    }
                    Box(Modifier.clip(RoundedCornerShape(50)).background(mint).padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text(if (selectedSection == "Bank Verify") "VERIFY" else if (importedSchedule.isNotEmpty()) "PDF SOURCE" else "ESTIMATE", color = forest, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (selectedSection == "Schedule" && scheduleYears.isNotEmpty()) item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("EMI schedule by year", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        scheduleYears.forEach { year ->
                            val selectedYear = selectedScheduleYear == year
                            Surface(onClick = { selectedScheduleYear = year }, color = if (selectedYear) forest else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = if (selectedYear) null else androidx.compose.foundation.BorderStroke(1.dp, forest.copy(alpha = .25f))) {
                                Text(year.toString(), modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                                    color = if (selectedYear) Color.White else Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
            if (selectedSection == "Bank Verify") {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Compare a bank-statement installment", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("Or upload your lender's EMI schedule PDF. MoneyLog checks readable text and installment-row patterns only; it cannot authenticate the PDF or confirm that a bank/lender issued it. Verify the document through your lender before relying on it.", color = Muted, fontSize = 11.sp)
                            OutlinedButton(
                                onClick = { pdfPicker.launch(arrayOf("application/pdf", "*/*")) },
                                enabled = !pdfBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (pdfBusy) "Validating PDF…" else "Upload EMI Schedule PDF")
                            }
                            if (pdfMessage.isNotBlank()) {
                                Text(pdfMessage, color = if (pdfMessage.startsWith("Imported") || pdfMessage.startsWith("EMI schedule submitted")) forest else Color(0xFFB45309), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            if (importedSchedule.isNotEmpty()) {
                                Text("Saved schedule · ${importedSchedule.size} installments", color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                importedSchedule.take(12).forEachIndexed { index, row ->
                                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFFF5F8F7)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("${index + 1}. ${row.first}", modifier = Modifier.weight(1f), color = Ink, fontSize = 11.sp)
                                        Text(LoanMoney.formatPaise(row.second), color = forest, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (importedSchedule.size > 12) Text("Showing first 12 rows. All ${importedSchedule.size} installments are saved.", color = Muted, fontSize = 10.sp)
                            }
                            Text("Enter the EMI amount and date exactly as shown on your lender statement. This compares one installment only; it does not connect to your bank.", color = Muted, fontSize = 11.sp)
                            OutlinedTextField(value = bankEmiAmount, onValueChange = { bankEmiAmount = it.filter { ch -> ch.isDigit() || ch == '.' }; bankCheckAttempted = false }, label = { Text("Bank EMI amount (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            LoanDateField("Bank EMI date", bankEmiDate, { bankEmiDate = it; bankCheckAttempted = false })
                            Button(onClick = { bankCheckAttempted = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = forest)) { Text("Compare installment") }
                            if (bankCheckAttempted) {
                                val amountPaise = LoanMoney.parsePaise(bankEmiAmount)
                                val expectedAmountPaise = importedDocumentBreakdown.firstOrNull()?.installment ?: LoanMoney.rupeesToPaise(loan.emi)
                                val formatter = java.time.format.DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d MMM yyyy").toFormatter(Locale.ENGLISH)
                                val bankDate = runCatching { java.time.LocalDate.parse(bankEmiDate.trim().take(10)) }.getOrElse { runCatching { java.time.LocalDate.parse(bankEmiDate.trim(), formatter) }.getOrNull() }
                                val expectedDate = firstDueDate
                                val validInput = amountPaise != null && bankDate != null
                                val amountMatches = amountPaise != null && amountPaise == expectedAmountPaise
                                val dateMatches = bankDate != null && expectedDate != null && bankDate == expectedDate
                                Text(if (!validInput) "Unable to compare: enter a valid amount and date such as 5 Nov 2026." else if (amountMatches && dateMatches) "Amount and date match MoneyLog's current estimate." else "Difference found: " + listOfNotNull(if (!amountMatches) "bank amount differs from the EMI entered in MoneyLog" else null, if (!dateMatches) "bank date differs from MoneyLog's next due date" else null).joinToString("; ") + ".", color = if (validInput && amountMatches && dateMatches) forest else Color(0xFFB45309), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("This is a manual comparison, not bank verification. Confirm against the lender's official schedule.", color = Muted, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
            if (selectedSection != "Bank Verify") item {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(mint).padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("DATE", Modifier.weight(1.05f), color = forest, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("AMOUNT", Modifier.weight(1f), color = forest, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                    Text("STATUS", Modifier.weight(.85f), color = forest, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                }
            }
            if (selectedSection != "Bank Verify") {
                if (importedSchedule.isEmpty() && schedule.isEmpty()) item {
                    InfoCard("No pending EMIs", if (loan.balance <= 0L) "This loan has no outstanding balance, so there are no future estimated instalments." else "A schedule cannot be generated from the current loan details. Check the outstanding balance, EMI, interest rate and tenure.", Icons.Default.CheckCircle)
                }
                if (importedSchedule.isNotEmpty()) items(importedSchedule.indices.toList()) { index ->
                    val row = importedSchedule[index]
                    val originalDateLabel = row.first
                    val dateLabel = schedulePrefs.getString("emi_rescheduled_${loan.lender}_${originalDateLabel}", originalDateLabel) ?: originalDateLabel
                    val paiseOverrideKey = "emi_amount_paise_${loan.lender}_${originalDateLabel}"
                    val legacyOverrideKey = "emi_amount_${loan.lender}_${originalDateLabel}"
                    val amount = if (schedulePrefs.contains(paiseOverrideKey)) schedulePrefs.getLong(paiseOverrideKey, row.second)
                        else if (schedulePrefs.contains(legacyOverrideKey)) LoanMoney.rupeesToPaise(schedulePrefs.getLong(legacyOverrideKey, 0L)) else row.second
                    val actualDate = parseScheduleDate(dateLabel)
                    val savedStatus = schedulePrefs.getString("emi_status_${loan.lender}_${originalDateLabel}", null)
                    // Explicit per-installment payment records remain authoritative.
                    // The aggregate paid count must not mark future-dated installments as paid.
                    val today = java.time.LocalDate.now()
                    val installmentRecordedPaid = savedStatus == "Paid" ||
                        (index < loan.paymentsMade && (actualDate == null || !actualDate.isAfter(today)))
                    val importedStatus = when {
                        installmentRecordedPaid -> "Paid"
                        actualDate != null && actualDate.isBefore(today) -> "Overdue"
                        else -> "Upcoming"
                    }
                    val statusColor = when (importedStatus) { "Paid" -> Color(0xFF0E7490); "Overdue" -> Color(0xFFEF4444); else -> Color(0xFFF59E0B) }
                    val statusTint = when (importedStatus) { "Paid" -> Color(0xFFCCFBF1); "Overdue" -> Color(0xFFFFE4E6); else -> Color(0xFFFFF1D6) }
                    val breakdown = importedDocumentBreakdown.getOrNull(index)
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(if (AppBlueGlass) Color(0xCFFFFFFF) else Color.White).then(if (AppBlueGlass) Modifier.border(1.dp, GlassBorder, RoundedCornerShape(15.dp)) else Modifier).combinedClickable(onClick = { onEmiLongPress(originalDateLabel, amount, importedStatus) }, onLongClick = { onEmiLongPress(originalDateLabel, amount, importedStatus) }).padding(horizontal = 12.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1.05f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(dateLabel, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                            val displayedRate = breakdown?.annualRate ?: loan.annualRate.takeIf { it > 0.0 }
                            val rateLabel = displayedRate?.let { "Rate $it%" } ?: "Rate not stated"
                            if (breakdown != null) {
                                Text("Principal ${LoanMoney.formatPaise(breakdown.principal)} · Interest ${LoanMoney.formatPaise(breakdown.interest)}", color = Muted, fontSize = 9.sp)
                                val balances = listOfNotNull(
                                    breakdown.openingPrincipal.takeIf { it > 0L }?.let { "Opening ${LoanMoney.formatPaise(it)}" },
                                    breakdown.closingPrincipal?.let { "Closing ${LoanMoney.formatPaise(it)}" }
                                )
                                Text((balances + rateLabel).joinToString(" · "), color = Muted, fontSize = 8.sp)
                            } else Text("PDF EMI · $rateLabel", color = Muted, fontSize = 9.sp)
                        }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(LoanMoney.formatPaise(amount), color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(if (breakdown != null) "Principal + interest" else "Actual PDF amount", color = Muted, fontSize = 9.sp)
                        }
                        Box(Modifier.weight(.85f), contentAlignment = Alignment.CenterEnd) {
                            Box(Modifier.clip(RoundedCornerShape(50)).background(statusTint).padding(horizontal = 8.dp, vertical = 6.dp)) {
                                Text(importedStatus, color = statusColor, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                } else items(schedule.indices.toList().filter { index -> firstDueDate?.plusMonths(index.toLong())?.year == selectedScheduleYear }) { index ->
                val (interest, principalPart, closingBalance) = schedule[index]
                val installmentDate = firstDueDate?.plusMonths(index.toLong())
                val installmentLabel = installmentDate?.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH))
                    ?: if (loan.due.equals("Set due date", ignoreCase = true) || loan.due.isBlank()) "Set due date" else loan.due
                val installmentLabelOriginal = installmentLabel
                val displayInstallmentLabel = schedulePrefs.getString("emi_rescheduled_${loan.lender}_${installmentLabelOriginal}", installmentLabelOriginal) ?: installmentLabelOriginal
                val savedInstallmentStatus = schedulePrefs.getString("emi_status_${loan.lender}_${installmentLabelOriginal}", null)
                val computedInstallmentAmount = interest + principalPart
                val installmentAmount = schedulePrefs.getLong("emi_amount_${loan.lender}_${installmentLabelOriginal}", computedInstallmentAmount)
                val statusDate = parseScheduleDate(displayInstallmentLabel) ?: installmentDate
                val today = java.time.LocalDate.now()
                val paid = savedInstallmentStatus == "Paid"
                val overdue = !paid && statusDate != null && statusDate.isBefore(today)
                val installmentStatus = if (paid) "Paid" else if (overdue) "Overdue" else "Upcoming"
                val installmentStatusColor = if (paid) Color(0xFF0E7490) else if (overdue) Color(0xFFEF4444) else upcomingAmber
                val installmentStatusTint = if (paid) Color(0xFFCCFBF1) else if (overdue) Color(0xFFFFE4E6) else upcomingTint
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(if (AppBlueGlass) Color(0xCFFFFFFF) else Color.White).then(if (AppBlueGlass) Modifier.border(1.dp, GlassBorder, RoundedCornerShape(15.dp)) else Modifier).combinedClickable(onClick = { onEmiLongPress(installmentLabelOriginal, LoanMoney.rupeesToPaise(installmentAmount), installmentStatus) }, onLongClick = { onEmiLongPress(installmentLabelOriginal, LoanMoney.rupeesToPaise(installmentAmount), installmentStatus) }).padding(horizontal = 12.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1.05f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(displayInstallmentLabel, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                        Text("Principal ${Money.format(principalPart)}", color = Muted, fontSize = 9.sp)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(Money.format(installmentAmount), color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Int. ${Money.format(interest)}", color = Muted, fontSize = 9.sp)
                    }
                    Box(Modifier.weight(.85f), contentAlignment = Alignment.CenterEnd) {
                        Box(Modifier.clip(RoundedCornerShape(50)).background(installmentStatusTint).padding(horizontal = 8.dp, vertical = 6.dp)) {
                            Text(installmentStatus, color = installmentStatusColor, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
            }
            if (selectedSection != "Bank Verify" && paymentTooLow) item {
                InfoCard("EMI may not cover interest", "At the entered interest rate, the EMI is not greater than the estimated monthly interest. The balance may not reduce unless the EMI or rate changes.", Icons.Default.Warning)
            }
            item {
                Text(if (selectedSection == "Bank Verify") "Bank Schedule is a manual comparison, not a bank feed. Verify every value against your lender statement." else if (importedSchedule.isNotEmpty()) "Instalment dates, EMI amounts, principal and interest shown here are copied from the imported PDF. Values not stated in the PDF are not calculated or filled in." else "Schedule is estimated from the current outstanding balance, entered EMI and interest rate. Verify dates and amounts against your lender statement.", color = Muted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun LoanOverviewRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = Muted, fontSize = 12.sp)
        Text(value, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EmptyLoansScreen(onAddLoan: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("No loans tracked yet", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(12.dp))
        Text("Add a loan to start tracking outstanding balance and monthly EMIs.", color = Muted)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onAddLoan) { Text("Add loan") }
    }
}

private fun loanPresentValue(emi: Double, annualRate: Double, months: Int): Double {
    if (emi <= 0.0 || months <= 0 || annualRate < 0.0) return 0.0
    val monthlyRate = annualRate / 1200.0
    return if (monthlyRate == 0.0) emi * months
    else emi * (1.0 - Math.pow(1.0 + monthlyRate, -months.toDouble())) / monthlyRate
}

private fun loanOutstandingEstimate(emi: Double, annualRate: Double, remainingMonths: Int): Double =
    loanPresentValue(emi, annualRate, remainingMonths)


private fun normalizeLoanDate(raw: String): String = runCatching {
    val value = raw.trim()
    val patterns = listOf("d MMMM yyyy", "d MMM yyyy", "d-MMM-yyyy", "d/MM/yyyy", "dd/MM/yyyy", "yyyy-MM-dd")
    patterns.firstNotNullOfOrNull { pattern -> runCatching { java.time.LocalDate.parse(value, java.time.format.DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(pattern).toFormatter(Locale.ENGLISH)).toString() }.getOrNull() }
        ?: java.time.LocalDate.parse(value).toString()
}.getOrDefault(raw)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoanDateField(label: String, date: String, onDateChange: (String) -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    val initialMillis = remember(date) { runCatching { java.time.LocalDate.parse(date.take(10)).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli() }.getOrDefault(System.currentTimeMillis()) }
    OutlinedTextField(value = date, onValueChange = {}, readOnly = true, label = { Text(label) }, trailingIcon = { IconButton(onClick = { showPicker = true }) { Icon(Icons.Default.CalendarMonth, "Choose date") } }, modifier = Modifier.fillMaxWidth().clickable { showPicker = true }, singleLine = true)
    if (showPicker) GlassCalendarDialog(initialDate = date.take(10), accent = Green, onDismiss = { showPicker = false }, onSelect = { onDateChange(it); showPicker = false })
}

@Composable
private fun AddLoanScreen(onSave: (String, Long, Long, Long, Double, Long, Long, String, String, String, String) -> Unit) {
    val context = LocalContext.current
    var lender by remember { mutableStateOf("") }
    var borrowerName by remember { mutableStateOf("") }
    var agreementNumber by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf("") }
    var paymentsMade by remember { mutableStateOf("0") }
    var totalPayments by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("") }
    var emi by remember { mutableStateOf("") }
    var statementOutstanding by remember { mutableStateOf("") }
    var statementDate by remember { mutableStateOf("") }
    var importedPrincipal by remember { mutableStateOf("") }
    var calculatorLoanAmount by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var pdfBusy by remember { mutableStateOf(false) }
    var importedWarnings by remember { mutableStateOf(emptyList<String>()) }
    var importedScheduleRows by remember { mutableStateOf(emptyList<LoanDocumentScheduleRow>()) }
    var importedApr by remember { mutableStateOf<Double?>(null) }
    var importedProcessingFee by remember { mutableStateOf<Long?>(null) }
    var importedTotalInterest by remember { mutableStateOf<Long?>(null) }
    var importedDeclaredTotal by remember { mutableStateOf<Long?>(null) }
    var importedNetDisbursed by remember { mutableStateOf<Long?>(null) }
    var importedDocumentLoanId by remember { mutableStateOf<String?>(null) }
    var importedRepaymentEndDate by remember { mutableStateOf<String?>(null) }
    var importedPrepaymentCharge by remember { mutableStateOf<String?>(null) }
    var importedForeclosureCharge by remember { mutableStateOf<String?>(null) }
    var importedBounceCharge by remember { mutableStateOf<String?>(null) }
    var importedIllustrative by remember { mutableStateOf(false) }
    var warningsAcknowledged by remember { mutableStateOf(false) }
    val pdfImportScope = rememberCoroutineScope()
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pdfBusy = true
            error = ""
            saved = false
            startDate = ""
            importedScheduleRows = emptyList()
            importedWarnings = emptyList()
            importedApr = null
            importedProcessingFee = null
            importedTotalInterest = null
            importedDeclaredTotal = null
            importedNetDisbursed = null
            importedDocumentLoanId = null
            importedRepaymentEndDate = null
            importedPrepaymentCharge = null
            importedForeclosureCharge = null
            importedBounceCharge = null
            importedIllustrative = false
            pdfImportScope.launch {
                val result = runCatching {
                    withContext(kotlinx.coroutines.Dispatchers.IO) {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: throw IllegalArgumentException("Could not read the selected PDF. Please choose it again.")
                        require(bytes.size >= 8 && bytes.copyOfRange(0, 5).toString(Charsets.US_ASCII).startsWith("%PDF-")) {
                            "This file is not a readable PDF."
                        }
                        PDFBoxResourceLoader.init(context.applicationContext)
                        var extracted = PDDocument.load(bytes).use { document ->
                            require(!document.isEncrypted) { "Password-protected PDFs are not supported. Choose an unlocked PDF." }
                            require(document.numberOfPages in 1..300) { "The PDF has an unsupported page count." }
                            PDFTextStripper().apply { setSortByPosition(true) }.getText(document)
                        }
                        val extractedLabelCount = Regex("(?i)\\b(?:loan\\s+amount|principal\\s+amount|amount\\s+of\\s+loan|emi|equated\\s+monthly|interest\\s+rate|tenure|loan\\s+term|borrower|applicant|repayment|sanctioned\\s+amount|agreement\\s+number)\\b").findAll(extracted).count()
                        // Scanned PDFs can have short text layers containing only logos or page footers.
                        val hasReadableScheduleRows = Regex("(?m)^\\s*\\d{1,3}\\s+(?:[0-9][0-9,]*(?:\\.[0-9]{1,4})?\\s+){3,4}[0-9][0-9,]*(?:\\.[0-9]{1,4})?\\s*$").containsMatchIn(extracted)
                        if (extracted.trim().length < 40 || extractedLabelCount < 2 || !hasReadableScheduleRows) {
                            val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
                                ?: throw IllegalArgumentException("Could not render this PDF for OCR.")
                            descriptor.use { pfd ->
                                PdfRenderer(pfd).use { renderer ->
                                    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                                    try {
                                        val ocrText = StringBuilder()
                                        for (pageIndex in 0 until renderer.pageCount) {
                                            renderer.openPage(pageIndex).use { page ->
                                                val scale = minOf(2, maxOf(1, 1800 / maxOf(page.width, page.height)))
                                                val bitmap = android.graphics.Bitmap.createBitmap(page.width * scale, page.height * scale, android.graphics.Bitmap.Config.ARGB_8888)
                                                try {
                                                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                                    val recognized = com.google.android.gms.tasks.Tasks.await(recognizer.process(InputImage.fromBitmap(bitmap, 0)))
                                                    ocrText.append(recognized.text).append('\n')
                                                } finally { bitmap.recycle() }
                                            }
                                        }
                                        val recognizedText = ocrText.toString()
                                        // Preserve selectable text alongside OCR for mixed scanned/text lender PDFs.
                                        extracted = listOf(extracted, recognizedText).filter { it.isNotBlank() }.joinToString("\n")
                                    } finally { recognizer.close() }
                                }
                            }
                        }
                        require(Regex("(?i)\\b(loan|emi|installment|instalment|repayment|outstanding|principal)\\b").containsMatchIn(extracted)) {
                            "This PDF doesn't appear to contain a loan statement or repayment schedule."
                        }
                        // Preserve line boundaries: flattening the PDF before matching made the first
                        // unrelated number after "EMI" / "tenure" look like the field value.
                        val normalizedExtracted = extracted.replace('\u00A0', ' ').replace(Regex("[ \\t]+"), " ")
                        val normalizedSearchText = normalizedExtracted.replace(Regex("\\s+"), " ")
                        val extractedLines = normalizedExtracted.lines().map { it.trim() }
                        fun captureAnywhere(pattern: String): String? =
                            Regex(pattern, RegexOption.IGNORE_CASE).find(normalizedSearchText)?.groupValues?.getOrNull(1)
                                ?.replace(",", "")?.trim()
                        fun captureLabeled(labelPattern: String): String? {
                            val number = "([0-9][0-9,]*(?:\\.[0-9]{1,2})?)"
                            val suffix = "(?:%|months?|mos?\\.?|per\\s+month|/month)?"
                            val inline = Regex("^\\s*(?:[0-9]{1,2}\\s+)?(?:$labelPattern)\\s*(?:\\([^)]*\\))?\\s*[:\\-]?\\s*(?:₹|rs\\.?|inr)?\\s*$number\\s*$suffix(?:\\s+(?:p\\.?a\\.?|per\\s+annum))?\\s*$", RegexOption.IGNORE_CASE)
                            val labelOnly = Regex("^\\s*(?:[0-9]{1,2}\\s+)?(?:$labelPattern)\\s*(?:\\([^)]*\\))?\\s*[:\\-]?\\s*$", RegexOption.IGNORE_CASE)
                            val valueOnly = Regex("^\\s*(?:₹|rs\\.?|inr)?\\s*$number\\s*$suffix\\s*$", RegexOption.IGNORE_CASE)
                            for (index in extractedLines.indices) {
                                inline.find(extractedLines[index])?.let { return it.groupValues[1].replace(",", "").trim() }
                                if (labelOnly.matches(extractedLines[index])) {
                                    // Some lender PDFs place a table value immediately before its label.
                                    val previousLine = extractedLines.take(index).lastOrNull { it.isNotBlank() }
                                    if (previousLine != null) {
                                        valueOnly.find(previousLine)?.let { return it.groupValues[1].replace(",", "").trim() }
                                    }
                                    val nextLine = extractedLines.drop(index + 1).firstOrNull { it.isNotBlank() } ?: continue
                                    valueOnly.find(nextLine)?.let { return it.groupValues[1].replace(",", "").trim() }
                                }
                            }
                            return null
                        }
                        // PDFBox can emit table cells in a different order from their visual layout.
                        // Search within a label's own line first, then check adjacent standalone values.
                        fun captureLabeledNearby(labelPattern: String): String? {
                            val number = Regex("(?:₹|rs\\.?|inr)?\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)", RegexOption.IGNORE_CASE)
                            val standalone = Regex("^\\s*(?:₹|rs\\.?|inr)?\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s*(?:%|months?|mos?\\.?)?\\s*$", RegexOption.IGNORE_CASE)
                            for (index in extractedLines.indices) {
                                val line = extractedLines[index]
                                val label = Regex(labelPattern, RegexOption.IGNORE_CASE).find(line) ?: continue
                                val after = line.substring(label.range.last + 1)
                                    .replace(Regex("^\\s*\\([^)]*\\)\\s*"), "")
                                    .trim().trimStart(':', '-', ' ')
                                number.find(after)?.let { return it.groupValues[1].replace(",", "").trim() }
                                val previous = extractedLines.take(index).lastOrNull { it.isNotBlank() }
                                if (previous != null) standalone.find(previous)?.let { return it.groupValues[1].replace(",", "").trim() }
                                val next = extractedLines.drop(index + 1).firstOrNull { it.isNotBlank() }
                                if (next != null) standalone.find(next)?.let { return it.groupValues[1].replace(",", "").trim() }
                            }
                            return null
                        }
                        fun captureLabeledText(labelPattern: String): String? {
                            val inline = Regex("^\\s*(?:[0-9]{1,2}\\s+)?(?:$labelPattern)\\s*(?:\\([^)]*\\))?\\s*[:\\-]?\\s+(.{2,80}?)\\s*$", RegexOption.IGNORE_CASE)
                            val labelOnly = Regex("^\\s*(?:[0-9]{1,2}\\s+)?(?:$labelPattern)\\s*(?:\\([^)]*\\))?\\s*[:\\-]?\\s*$", RegexOption.IGNORE_CASE)
                            for (index in extractedLines.indices) {
                                inline.find(extractedLines[index])?.let { return it.groupValues[1].trim() }
                                if (labelOnly.matches(extractedLines[index])) {
                                    val nextLine = extractedLines.drop(index + 1).firstOrNull { it.isNotBlank() } ?: continue
                                    if (!Regex("(?i)^(?:[0-9]{1,2}\\s+)?(?:loan|emi|interest|tenure|agreement|lender|date|amount|rate|applicant|customer|borrower)\\b").containsMatchIn(nextLine)) return nextLine.takeIf { it.length in 2..80 }
                                }
                            }
                            return null
                        }
                        val fields = JSONObject()
                        val auditedDocument = LoanDocumentParser.parse(extracted)
                        val auditValidationWarnings = mutableListOf<String>()
                        if (auditedDocument.scheduleRows.isNotEmpty()) {
                            val financialRows = auditedDocument.scheduleRows.map { row ->
                                FinancialScheduleRow(row.installmentNumber, row.dueDate, row.openingPrincipal,
                                    row.installment, row.principal, row.interest, row.closingPrincipal)
                            }
                            val validation = LoanFinancialValidator.validate(
                                financialRows,
                                declaredTenure = auditedDocument.tenureMonths,
                                declaredPrincipal = auditedDocument.principal,
                                declaredInterest = auditedDocument.totalInterest,
                                // An illustrative KFS may intentionally disagree with the final
                                // disbursement schedule. Preserve and disclose that mismatch;
                                // do not certify its declared repayment total as reconciled.
                                declaredRepayment = auditedDocument.declaredTotalRepayment.takeUnless { auditedDocument.illustrativeSchedule },
                                processingFee = auditedDocument.processingFee
                            )
                            if (!validation.accepted) {
                                throw IllegalArgumentException("PDF schedule failed exact financial reconciliation. Nothing was imported: " + validation.errors.joinToString(" "))
                            }
                            auditValidationWarnings += validation.warnings
                            if (auditedDocument.illustrativeSchedule && auditedDocument.declaredTotalRepayment != null) {
                                val scheduleTotal = LoanMoney.sumPaise(auditedDocument.scheduleRows.map { it.installment })
                                if (scheduleTotal != auditedDocument.declaredTotalRepayment) {
                                    auditValidationWarnings += "Illustrative schedule instalments total ${LoanMoney.formatPaise(scheduleTotal)}, while the KFS declares ${LoanMoney.formatPaise(auditedDocument.declaredTotalRepayment)}. Both source figures are preserved; this is not a verified final repayment schedule."
                                }
                            }
                        }
                        // Use the document's own section headings rather than assuming that values
                        // always appear on page 1. PDFTextStripper separates pages with form feeds.
                        val pdfPages = extracted.split('\u000C')
                        val aprPage = pdfPages.firstOrNull { it.contains("Computation of APR", ignoreCase = true) }.orEmpty()
                        val scheduleHeading = Regex("(?i)Illustrative\\s+Repayment\\s+Schedule|Repayment\\s+Schedule").find(extracted)
                         // Include every page after the schedule heading; lender tables commonly continue on later pages.
                         val schedulePage = scheduleHeading?.let { extracted.substring(it.range.last + 1) }.orEmpty()
                        val emiLabel = "(?:amount\\s+of\\s+emi\\s+payable|(?:monthly\\s+)?(?:emi\\s*(?:amount|payable)?|equated\\s+monthly\\s+installments?|equated\\s+monthly\\s+instalments?|monthly\\s+installments?|monthly\\s+instalments?))"
                        val scheduleRowPattern = Regex("^\\s*(\\d{1,3})\\s+([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s+([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s+([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s+([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s*$")
                        val scheduleRows = auditedDocument.scheduleRows.map { it.installmentNumber to LoanMoney.decimalString(it.installment).toDouble() }.ifEmpty { schedulePage.lines().mapNotNull { line ->
                            scheduleRowPattern.find(line)?.let { match ->
                                match.groupValues[1].toIntOrNull()?.let { installmentNo ->
                                    installmentNo to (match.groupValues[5].replace(",", "").toDoubleOrNull())
                                }
                            }
                        } }
                        val scheduleInstallments = (if (scheduleRows.isNotEmpty()) scheduleRows.mapNotNull { it.second } else extractedLines.mapNotNull { line ->
                            Regex("^\\s*\\d{1,3}\\s+[0-9][0-9,]*(?:\\.[0-9]{1,2})?\\s+[0-9][0-9,]*(?:\\.[0-9]{1,2})?\\s+[0-9][0-9,]*(?:\\.[0-9]{1,2})?\\s+([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s*$")
                                .find(line)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull()
                        })
                        val recurringScheduleEmi = scheduleInstallments.groupingBy { it }.eachCount()
                            .maxByOrNull { it.value }?.takeIf { it.value >= 2 }?.key?.toString()
                        val scheduleTenure = scheduleRows.maxOfOrNull { it.first }?.toString()
                        // The APR computation table repeats the sanctioned term, EPI and repayment date.
                        val aprNormalized = aprPage.replace('\u00A0', ' ').replace(Regex("\\s+"), " ")
                        val aprTenure = Regex("(?i)Loan Term \\(in years/ months/ days\\).*?Part 1\\)\\s*([0-9]{1,3})").find(aprNormalized)?.groupValues?.get(1)
                        val aprEmi = Regex("(?i)Amount of each EPI.*?([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s+nos\\.\\s+of EPIs").find(aprNormalized)?.groupValues?.get(1)?.replace(",", "")
                        val aprStartDate = Regex("(?i)Commencement of repayments?, post sanction.*?\\b([0-9]{4}-[0-9]{2}-[0-9]{2})\\b").find(aprNormalized)?.groupValues?.get(1)
                        (captureLabeled(emiLabel) ?: captureLabeledNearby(emiLabel) ?: aprEmi ?: recurringScheduleEmi ?: scheduleRows.firstOrNull()?.second?.toString())
                            ?.let { fields.put("emi", it) }
                        val rateLabel = "(?:annual\\s+)?(?:interest\\s+rate(?:\\s+per\\s+annum)?|fixed\\s+rate\\s+of\\s+interest|rate\\s+of\\s+interest|roi)"
                        (captureLabeled(rateLabel) ?: captureLabeledNearby(rateLabel) ?: auditedDocument.scheduleRows.firstNotNullOfOrNull { it.annualRate }?.toString())?.let { fields.put("rate", it) }
                        val tenureLabel = "(?:(?:total|loan|repayment)\\s+)*(?:tenure|term|period|duration|tenor)(?:\\s+in\\s+(?:months?|years?))?"
                        fun captureTenureMonths(): String? {
                            val labelRegex = Regex(tenureLabel, RegexOption.IGNORE_CASE)
                            val valueRegex = Regex("(?:^|\\s)([0-9]{1,3})\\s*(years?|yrs?)(?:\\s+([0-9]{1,2})\\s*(months?|mos?))?|(?:^|\\s)([0-9]{1,3})\\s*(months?|mos?)", RegexOption.IGNORE_CASE)
                            for (index in extractedLines.indices) {
                                val labelMatch = labelRegex.find(extractedLines[index]) ?: continue
                                val after = extractedLines[index].substring(labelMatch.range.last + 1).trim().trimStart(':', '-', ' ')
                                val inline = valueRegex.find(after)
                                val adjacent = if (inline == null) extractedLines.drop(index + 1).firstOrNull { it.isNotBlank() } else null
                                val match = inline ?: adjacent?.let { valueRegex.find(it) } ?: continue
                                val years = match.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() }?.toIntOrNull()
                                if (years != null) {
                                    val extraMonths = match.groupValues.getOrNull(3)?.toIntOrNull() ?: 0
                                    return (years * 12 + extraMonths).takeIf { it > 0 }?.toString()
                                }
                                val months = match.groupValues.getOrNull(5)?.takeIf { it.isNotBlank() }?.toIntOrNull()
                                if (months != null) return months.takeIf { it > 0 }?.toString()
                            }
                            return null
                        }
                        (captureTenureMonths() ?: captureLabeled(tenureLabel) ?: captureLabeledNearby(tenureLabel) ?: aprTenure ?: scheduleTenure)?.let { fields.put("totalPayments", it) }
                            ?: captureLabeled("(?:total\\s+number\\s+of\\s+)?(?:emi|installments?|instalments?)(?:\\s+(?:count|tenure|months?))?")?.let { fields.put("totalPayments", it) }
                        captureLabeled("(?:number\\s+of\\s+)?(?:emi|installments?|instalments?)\\s+(?:paid|completed)")?.let { fields.put("paymentsMade", it) }
                        captureLabeled("(?:(?:current|total)\\s+)?(?:outstanding\\s+(?:principal|balance|amount)?|principal\\s+outstanding)")?.let { fields.put("statementOutstanding", it) }
                        val principalLabel = "(?:(?:sanctioned|approved|total|original)\\s+)?(?:loan\\s+amount|amount\\s+of\\s+loan|principal\\s+amount|loan\\s+principal|amount\\s+financed|sanctioned\\s+amount|amount\\s+sanctioned|approved\\s+amount|credit\\s+facility\\s+amount)"
                        (captureLabeled(principalLabel) ?: captureLabeledNearby(principalLabel))?.let { fields.put("principal", it) }
                        captureAnywhere("(?:statement\\s*date|as\\s*of)\\s*[:\\-]?\\s*([0-9]{1,2}[\\-/ ][A-Za-z0-9]{2,9}[\\-/ ][0-9]{2,4}|[0-9]{4}-[0-9]{2}-[0-9]{2})")?.let { fields.put("statementDate", it) }
                        (captureAnywhere("(?:repayment|first\\s*(?:emi|installment|instalment)|emi)\\s*(?:start|commencement|starting)?\\s*date\\s*[:\\-]?\\s*([0-9]{1,2}[\\-/ ][A-Za-z]{3,9}[\\-/ ][0-9]{2,4}|[0-9]{4}-[0-9]{2}-[0-9]{2}|[0-9]{1,2}[/-][0-9]{1,2}[/-][0-9]{4})")
                            ?: aprStartDate
                            ?: captureAnywhere("commencement\\s+of\\s+repayments?[^\\n]{0,250}?([0-9]{4}-[0-9]{2}-[0-9]{2})"))?.let { raw -> fields.put("startDate", normalizeLoanDate(raw)) }
                        LoanIdentitySanitizer.borrower(captureLabeledText("(?:name\\s+of\\s+(?:the\\s+)?borrower|borrower(?:'s)?(?:\\s+(?:full\\s+)?name)?|customer(?:\\s+(?:full\\s+)?name)?|applicant(?:\\s+(?:full\\s+)?name)?|name\\s+of\\s+(?:the\\s+)?applicant)"))?.let { fields.put("borrowerName", it) }
                        captureAnywhere("(?:agreement|contract)\\s*(?:number|no\\.?|#)\\s*[:\\-]?\\s*([A-Z0-9/-]{4,40})")?.let { fields.put("agreementNumber", it) }
                        LoanIdentitySanitizer.lender(captureLabeledText("(?:name\\s+of\\s+(?:the\\s+)?(?:lender|regulated\\s+entity|bank|financial\\s+institution)|(?:lender|bank|nbfc|financial\\s+institution)\\s+name|lender|bank|financial\\s+institution|nbfc)")
                            ?: Regex("(?im)^\\s*(?:lender|bank|financial institution|name of (?:the )?regulated entity)\\s*[:\\-]\\s*(.{2,80})$").find(extracted)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
                            ?: Regex("(?m)^\\s*([A-Z][A-Z &.-]{3,50}\\b(?:BANK|FINANCE|FINANCIAL|LIMITED|LTD\\.?))\\s*$").find(extracted)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() })?.let { fields.put("lender", it) }
                        auditedDocument.principal?.let { fields.put("principal", LoanMoney.decimalString(it)) }
                        auditedDocument.emi?.let { fields.put("emi", LoanMoney.decimalString(it)) }
                        auditedDocument.annualInterestRate?.let { fields.put("rate", it.toString()) }
                        auditedDocument.tenureMonths?.let { fields.put("totalPayments", it.toString()) }
                        auditedDocument.repaymentStartDate?.let { fields.put("startDate", it) }
                        auditedDocument.repaymentEndDate?.let { fields.put("auditRepaymentEndDate", it) }
                        auditedDocument.lender?.let { fields.put("lender", it) }
                        auditedDocument.borrowerName?.let { fields.put("borrowerName", it) }
                        auditedDocument.loanNumber?.let { fields.put("auditLoanId", it) }
                        auditedDocument.apr?.let { fields.put("auditApr", it) }
                        auditedDocument.processingFee?.let { fields.put("auditProcessingFee", it) }
                        auditedDocument.totalInterest?.let { fields.put("auditTotalInterest", it) }
                        auditedDocument.declaredTotalRepayment?.let { fields.put("auditDeclaredTotal", it) }
                        auditedDocument.netDisbursedAmount?.let { fields.put("auditNetDisbursed", it) }
                        auditedDocument.prepaymentCharge?.let { fields.put("auditPrepaymentCharge", it) }
                        auditedDocument.foreclosureCharge?.let { fields.put("auditForeclosureCharge", it) }
                        auditedDocument.bounceCharge?.let { fields.put("auditBounceCharge", it) }
                        fields.put("auditIllustrative", auditedDocument.illustrativeSchedule)
                        fields.put("auditWarnings", JSONArray((auditedDocument.warnings + auditValidationWarnings).distinct()))
                        val auditRows = JSONArray()
                        auditedDocument.scheduleRows.forEach { row ->
                            auditRows.put(JSONObject().put("number", row.installmentNumber)
                                .put("openingPrincipal", row.openingPrincipal).put("principal", row.principal)
                                .put("interest", row.interest).put("installment", row.installment)
                                .put("annualRate", row.annualRate ?: JSONObject.NULL)
                                .put("dueDate", row.dueDate ?: JSONObject.NULL)
                                .put("closingPrincipal", row.closingPrincipal ?: JSONObject.NULL))
                        }
                        fields.put("auditScheduleRows", auditRows)
                        fields
                    }
                }
                result.onSuccess { fields ->
                    if (fields.has("emi")) emi = fields.getString("emi")
                    if (fields.has("rate")) rate = fields.getString("rate")
                    if (fields.has("totalPayments")) totalPayments = fields.getString("totalPayments")
                    if (fields.has("paymentsMade")) paymentsMade = fields.getString("paymentsMade")
                    if (fields.has("statementOutstanding")) statementOutstanding = fields.getString("statementOutstanding")
                    if (fields.has("statementDate")) statementDate = fields.getString("statementDate")
                    importedPrincipal = if (fields.has("principal")) fields.getString("principal") else ""
                    calculatorLoanAmount = importedPrincipal
                    if (fields.has("lender")) lender = fields.getString("lender")
                    if (fields.has("borrowerName")) borrowerName = fields.getString("borrowerName")
                    importedDocumentLoanId = fields.optString("auditLoanId").takeIf { it.isNotBlank() }
                    if (fields.has("agreementNumber")) agreementNumber = fields.getString("agreementNumber")
                    if (fields.has("startDate")) startDate = fields.getString("startDate")
                    importedRepaymentEndDate = fields.optString("auditRepaymentEndDate").takeIf { it.isNotBlank() }
                    importedApr = fields.optString("auditApr").toDoubleOrNull()
                    importedProcessingFee = fields.optString("auditProcessingFee").toLongOrNull()
                    importedTotalInterest = fields.optString("auditTotalInterest").toLongOrNull()
                    importedDeclaredTotal = fields.optString("auditDeclaredTotal").toLongOrNull()
                    importedNetDisbursed = fields.optString("auditNetDisbursed").toLongOrNull()
                    importedPrepaymentCharge = fields.optString("auditPrepaymentCharge").takeIf { it.isNotBlank() }
                    importedForeclosureCharge = fields.optString("auditForeclosureCharge").takeIf { it.isNotBlank() }
                    importedBounceCharge = fields.optString("auditBounceCharge").takeIf { it.isNotBlank() }
                    importedIllustrative = fields.optBoolean("auditIllustrative", false)
                    importedWarnings = fields.optJSONArray("auditWarnings")?.let { array -> (0 until array.length()).map { array.getString(it) } } ?: emptyList()
                    importedScheduleRows = fields.optJSONArray("auditScheduleRows")?.let { array ->
                        (0 until array.length()).map { index -> array.getJSONObject(index).let { row ->
                            LoanDocumentScheduleRow(row.getInt("number"), row.optLong("openingPrincipal", 0L), row.getLong("principal"), row.getLong("interest"), row.getLong("installment"), if (row.has("annualRate") && !row.isNull("annualRate")) row.optDouble("annualRate") else null, if (row.has("dueDate") && !row.isNull("dueDate")) row.optString("dueDate") else null, if (row.has("closingPrincipal") && !row.isNull("closingPrincipal")) row.optLong("closingPrincipal") else null)
                        } }
                    } ?: emptyList()
                    if (startDate.isBlank()) importedScheduleRows.firstOrNull()?.dueDate?.let { startDate = it }
                    val mappedDates = LoanDocumentScheduleMapper.map(importedScheduleRows, startDate)
                    if (importedScheduleRows.isNotEmpty() && mappedDates.size == importedScheduleRows.size) {
                        paymentsMade = LoanPaidInstallmentPolicy.countPastDue(mappedDates, java.time.LocalDate.now()).toString()
                    }
                    if (importedScheduleRows.isNotEmpty() && runCatching { java.time.LocalDate.parse(startDate) }.isFailure && importedScheduleRows.any { it.dueDate.isNullOrBlank() }) {
                        importedWarnings = (importedWarnings + "The PDF contains monthly repayment rows but no reliable first repayment date. Enter the exact first due date from the lender document before saving the monthly schedule.").distinct()
                    }
                    warningsAcknowledged = false
                    if (listOf("emi", "rate", "totalPayments").none { fields.has(it) }) {
                        error = "PDF opened, but no EMI amount, interest rate, or tenure could be identified. Enter those values manually or upload a text-based lender statement."
                    } else {
                        error = "PDF text extracted. Review every field and fill any missing values before saving; the PDF source is not authenticated."
                    }
                }.onFailure { failure ->
                    error = failure.message ?: "Unable to read loan details from this PDF."
                }
                pdfBusy = false
            }
        } else {
            error = "No PDF selected."
        }
    }
    val monthly = emi.toDoubleOrNull() ?: 0.0
    val total = totalPayments.toIntOrNull() ?: 0
    val hasCompletePdfSchedule = importedScheduleRows.size == total && total > 0 &&
        importedScheduleRows.map { it.installmentNumber } == (1..importedScheduleRows.size).toList()
    // Some lender schedules disclose exact monthly interest but omit an annual ROI.
    // Keep the rate unknown (stored as 0 only for the legacy Loan model) and use PDF rows for calculations.
    val annualRate = rate.toDoubleOrNull() ?: if (hasCompletePdfSchedule) 0.0 else -1.0
    val paid = paymentsMade.toIntOrNull() ?: 0
    val validInputs = monthly > 0.0 && annualRate >= 0.0 && total > 0 && paid in 0..total
    val originalPrincipal = importedPrincipal.toDoubleOrNull()?.takeIf { it > 0.0 }
        ?: calculatorLoanAmount.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 0.0
    val remainingMonths = (total - paid).coerceAtLeast(0)
    val calculatedOutstanding = if (validInputs) loanOutstandingEstimate(monthly, annualRate, remainingMonths) else 0.0
    val actualStatementBalance = statementOutstanding.toDoubleOrNull()
    val scheduleBasedOutstanding = importedScheduleRows.takeIf { rows -> rows.isNotEmpty() && rows.map { it.installmentNumber } == (1..rows.size).toList() }?.let { rows ->
        when {
            paid == 0 -> rows.first().openingPrincipal
            paid in 1..rows.size -> (rows[paid - 1].openingPrincipal - rows[paid - 1].principal).coerceAtLeast(0L)
            else -> null
        }
    }
    val currentOutstandingPaise = if (actualStatementBalance != null) LoanMoney.parsePaise(statementOutstanding) ?: 0L
        else scheduleBasedOutstanding ?: (LoanMoney.calculatedRupeesToPaise(calculatedOutstanding) ?: 0L)
    val completePdfSchedule = importedScheduleRows.takeIf { rows -> rows.size == total && rows.map { it.installmentNumber } == (1..rows.size).toList() }
    val remainingPdfRows = completePdfSchedule?.drop(paid.coerceIn(0, completePdfSchedule.size))
    val remainingPaymentsPaise = remainingPdfRows?.let { rows -> LoanMoney.sumPaise(rows.map { it.installment }) }
        ?: (LoanMoney.calculatedRupeesToPaise(monthly) ?: 0L).let { Math.multiplyExact(it, remainingMonths.toLong()) }
    val remainingInterestPaise = remainingPdfRows?.let { rows -> LoanMoney.sumPaise(rows.map { it.interest }) }
        ?: (remainingPaymentsPaise - currentOutstandingPaise).coerceAtLeast(0L)
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(LavenderTint), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.AccountBalance, null, tint = Green, modifier = Modifier.size(25.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Add Loan", fontSize = 27.sp, color = Ink, fontWeight = FontWeight.Bold)
                    Text("Set up your loan and EMI tracking", color = Muted, fontSize = 13.sp)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Text("Import or enter loan details", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Option 1 · Import a lender statement or EMI schedule PDF", color = Muted, fontSize = 12.sp)
                    OutlinedButton(onClick = { pdfPicker.launch(arrayOf("application/pdf", "*/*")) }, enabled = !pdfBusy, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.PictureAsPdf, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (pdfBusy) "Reading PDF…" else "Import Loan PDF")
                    }
                    Text("Review the extracted values. Only lender, principal, EMI and tenure are essential; rate and dates may remain unknown when the PDF provides exact monthly schedule rows.", color = Muted, fontSize = 12.sp)
                    OutlinedTextField(lender, { lender = it; error = ""; saved = false }, modifier = Modifier.fillMaxWidth(), label = { Text("Lender / Bank") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(borrowerName, { borrowerName = it; saved = false }, modifier = Modifier.fillMaxWidth(), label = { Text("Borrower name (optional)") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(agreementNumber, { agreementNumber = it; saved = false }, modifier = Modifier.fillMaxWidth(), label = { Text("Agreement / Loan No. (primary identifier)") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                    if (importedScheduleRows.isEmpty() || importedScheduleRows.any { it.dueDate.isNullOrBlank() }) {
                        LoanDateField("First EMI date (required only if PDF has no row dates)", startDate, { startDate = it; saved = false })
                    }
                    OutlinedTextField(emi, { emi = it.filter { c -> c.isDigit() || c == '.' }; importedPrincipal = ""; error = ""; saved = false }, modifier = Modifier.fillMaxWidth(), label = { Text("Monthly EMI (₹)") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(rate, { rate = it.filter { c -> c.isDigit() || c == '.' }; importedPrincipal = ""; error = ""; saved = false }, modifier = Modifier.fillMaxWidth(), label = { Text("Annual interest rate (%) · optional when PDF gives monthly interest") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                    if (rate.isBlank() && importedScheduleRows.isNotEmpty()) Text("Annual rate is not stated in this PDF. MoneyLog keeps it unknown and uses the exact monthly principal and interest amounts from the lender schedule.", color = Muted, fontSize = 10.sp)
                    OutlinedTextField(totalPayments, { totalPayments = it.filter(Char::isDigit); importedPrincipal = ""; error = ""; saved = false }, modifier = Modifier.fillMaxWidth(), label = { Text("Total tenure (months)") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                    val calculatorEmi = calculateLoanEmi(
                        calculatorLoanAmount.toDoubleOrNull() ?: 0.0,
                        rate.toDoubleOrNull() ?: -1.0,
                        totalPayments.toIntOrNull() ?: 0
                    )
                    OutlinedTextField(
                        value = calculatorLoanAmount,
                        onValueChange = { calculatorLoanAmount = it.filter { c -> c.isDigit() || c == '.' }; saved = false; error = "" },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Loan principal (₹)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(paymentsMade, { paymentsMade = it.filter(Char::isDigit); error = ""; saved = false }, modifier = Modifier.fillMaxWidth(), label = { Text("EMIs already paid") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(statementOutstanding, { statementOutstanding = it.filter { c -> c.isDigit() || c == '.' }; error = ""; saved = false }, modifier = Modifier.fillMaxWidth(), label = { Text("Statement outstanding principal (optional, ₹)") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                    if (statementDate.isNotBlank()) Text("Statement date: $statementDate", color = Muted, fontSize = 11.sp)
                    if (importedApr != null || importedProcessingFee != null || importedTotalInterest != null || importedDeclaredTotal != null || importedNetDisbursed != null || importedDocumentLoanId != null || importedPrepaymentCharge != null || importedForeclosureCharge != null || importedBounceCharge != null) {
                        Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(Color(0xFFF0F6FF))), shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("Additional figures extracted from lender document", color = Ink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                importedApr?.let { Text("APR: $it%", color = Ink, fontSize = 11.sp) }
                                importedProcessingFee?.let { Text("Processing fee: ${LoanMoney.formatPaise(it)}", color = Ink, fontSize = 11.sp) }
                                importedTotalInterest?.let { Text("Stated total interest: ${LoanMoney.formatPaise(it)}", color = Ink, fontSize = 11.sp) }
                                importedDeclaredTotal?.let { Text("Document-declared total repayment: ${LoanMoney.formatPaise(it)}", color = Ink, fontSize = 11.sp) }
                                importedNetDisbursed?.let { Text("Net disbursed amount: ${LoanMoney.formatPaise(it)}", color = Ink, fontSize = 11.sp) }
                                importedDocumentLoanId?.let { Text("Document loan ID: $it (not an agreement number)", color = Ink, fontSize = 11.sp) }
                                importedPrepaymentCharge?.let { Text("Prepayment charges: $it", color = Ink, fontSize = 11.sp) }
                                importedForeclosureCharge?.let { Text("Foreclosure charges: $it", color = Ink, fontSize = 11.sp) }
                                importedBounceCharge?.let { Text("Bounce charges: $it", color = Ink, fontSize = 11.sp) }
                            }
                        }
                    }
                    if (importedScheduleRows.isNotEmpty()) {
                        Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text("Repayment rows extracted from PDF (${importedScheduleRows.size})", color = Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                if (importedIllustrative) Text("Illustrative schedule only — not a final disbursement-based schedule.", color = Color(0xFFB45309), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                importedScheduleRows.forEach { row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1.05f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("EMI ${row.installmentNumber}${row.dueDate?.let { " · $it" } ?: ""}", color = Ink, fontSize = 10.sp)
                                            Text("Opening ${LoanMoney.formatPaise(row.openingPrincipal)} · Closing ${row.closingPrincipal?.let { LoanMoney.formatPaise(it) } ?: "Not stated"}", color = Muted, fontSize = 8.sp)
                                        }
                                        Text("P ${LoanMoney.formatPaise(row.principal)}", color = Muted, fontSize = 9.sp, modifier = Modifier.weight(.9f))
                                        val displayedRate = row.annualRate ?: rate.toDoubleOrNull()
                                        Text("I ${LoanMoney.formatPaise(row.interest)} · ${displayedRate?.let { "Rate $it%" } ?: "Rate not stated"}", color = Muted, fontSize = 9.sp, modifier = Modifier.weight(1.2f))
                                        Text(LoanMoney.formatPaise(row.installment), color = Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    if (importedWarnings.isNotEmpty()) {
                        Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(Color(0xFFFFF7E8))), shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Document conflicts — review required", color = Color(0xFF9A5B00), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                importedWarnings.forEach { warning -> Text("• $warning", color = Color(0xFF7C4A03), fontSize = 10.sp) }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = warningsAcknowledged, onCheckedChange = { warningsAcknowledged = it })
                                    Text("I reviewed these source conflicts. Save the PDF values as shown; no missing figures will be estimated.", color = Ink, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                    if (validInputs) {
                        Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(Mint)), shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("Estimated loan summary", color = Green, fontWeight = FontWeight.Bold)
                                Text("Original principal: ${LoanMoney.formatPaise(LoanMoney.parsePaise(originalPrincipal.toString()) ?: 0L)}", color = Ink, fontWeight = FontWeight.SemiBold)
                                Text("Outstanding principal: ${LoanMoney.formatPaise(currentOutstandingPaise)}", color = Ink, fontWeight = FontWeight.SemiBold)
                                Text("EMIs remaining: $remainingMonths", color = Ink)
                                Text("Total remaining EMI payments: ${LoanMoney.formatPaise(remainingPaymentsPaise)}", color = Ink)
                                Text("${if (remainingPdfRows != null) "Remaining interest from PDF" else "Estimated remaining interest"}: ${LoanMoney.formatPaise(remainingInterestPaise)}", color = Ink)
                                Text(if (actualStatementBalance != null) "Outstanding balance uses the imported statement value; verify its date." else if (scheduleBasedOutstanding != null) "Outstanding principal is derived from the lender's schedule and the paid-installment count above." else "Outstanding balance is an estimate for a fixed-rate reducing-balance loan.", color = Muted, fontSize = 10.sp)
                            }
                        }
                    } else {
                        Text("Enter a positive EMI, a non-negative annual rate, total tenure in months, and EMIs paid between zero and total tenure.", color = Muted, fontSize = 11.sp)
                    }
                    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    if (pdfBusy) Text("Opening PDF and extracting loan details…", color = Green, fontSize = 12.sp)
                    Button(onClick = {
                        val lenderName = lender.trim()
                        val original = kotlin.math.round(originalPrincipal).toLong()
                        val balance = currentOutstandingPaise / 100L
                        val count = paid.toLong()
                        val monthlyEmi = kotlin.math.round(monthly).toLong()
                        val datedPdfSchedule = LoanDocumentScheduleMapper.map(importedScheduleRows, startDate)
                        if (lenderName.isBlank() || !validInputs || original <= 0L || balance < 0L ||
                            statementOutstanding.isNotBlank() && actualStatementBalance == null ||
                            importedScheduleRows.isNotEmpty() && datedPdfSchedule.size != importedScheduleRows.size) {
                            error = if (importedScheduleRows.isNotEmpty() && datedPdfSchedule.size != importedScheduleRows.size) {
                                "Enter the exact first EMI date from the lender PDF, or correct the incomplete date column. The schedule was not saved."
                            } else "Check lender, EMI, interest rate, tenure and EMIs paid. Confirm the statement balance if provided."
                            saved = false
                        } else {
                            onSave(lenderName, original, balance, count, annualRate, monthlyEmi, total.toLong(), borrowerName.trim(), agreementNumber.trim(), "", startDate)
                            if (datedPdfSchedule.isNotEmpty()) {
                                val pastDueCount = LoanPaidInstallmentPolicy.countPastDue(datedPdfSchedule, java.time.LocalDate.now())
                                val statusEditor = context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE).edit()
                                datedPdfSchedule.take(pastDueCount).forEach { row ->
                                    statusEditor.putString("emi_status_${lenderName}_${row.date}", "Paid")
                                }
                                statusEditor.apply()
                                val liveSchedule = JSONArray()
                                datedPdfSchedule.forEach { row -> liveSchedule.put(JSONObject().put("date", row.date).put("amount", row.amount).put("installment", row.installmentNumber)) }
                                context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE).edit()
                                    .putString("bank_schedule_$lenderName", liveSchedule.toString()).apply()
                            }
                            if (importedScheduleRows.isNotEmpty() || importedWarnings.isNotEmpty() || importedApr != null || importedProcessingFee != null || importedTotalInterest != null || importedNetDisbursed != null || importedDocumentLoanId != null || importedPrepaymentCharge != null || importedForeclosureCharge != null || importedBounceCharge != null) {
                                val savedRows = JSONArray()
                                importedScheduleRows.forEach { row -> savedRows.put(JSONObject().put("number", row.installmentNumber)
                                    .put("openingPrincipal", row.openingPrincipal).put("principal", row.principal)
                                    .put("interest", row.interest).put("installment", row.installment)
                                    .put("annualRate", row.annualRate ?: JSONObject.NULL).put("dueDate", row.dueDate ?: JSONObject.NULL)
                                    .put("closingPrincipal", row.closingPrincipal ?: JSONObject.NULL)) }
                                val metadata = JSONObject().put("apr", importedApr ?: JSONObject.NULL)
                                    .put("moneyUnit", "PAISE")
                                    .put("lender", lenderName)
                                    .put("borrowerName", borrowerName.trim().takeIf { it.isNotBlank() } ?: JSONObject.NULL)
                                    .put("agreementNumber", agreementNumber.trim().takeIf { it.isNotBlank() } ?: JSONObject.NULL)
                                    .put("principal", LoanMoney.parsePaise(importedPrincipal) ?: LoanMoney.rupeesToPaise(original))
                                    .put("emi", LoanMoney.parsePaise(emi) ?: LoanMoney.rupeesToPaise(monthlyEmi))
                                    .put("annualInterestRate", rate.toDoubleOrNull() ?: JSONObject.NULL)
                                    .put("tenureMonths", total)
                                    .put("repaymentStartDate", startDate.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
                                    .put("scheduleInterestTotal", LoanMoney.sumPaise(importedScheduleRows.map { it.interest }))
                                    .put("processingFee", importedProcessingFee ?: JSONObject.NULL)
                                    .put("totalInterest", importedTotalInterest ?: JSONObject.NULL)
                                    .put("declaredTotalRepayment", importedDeclaredTotal ?: JSONObject.NULL)
                                    .put("netDisbursedAmount", importedNetDisbursed ?: JSONObject.NULL)
                                    .put("loanId", importedDocumentLoanId ?: JSONObject.NULL)
                                    .put("repaymentEndDate", importedRepaymentEndDate ?: JSONObject.NULL)
                                    .put("prepaymentCharge", importedPrepaymentCharge ?: JSONObject.NULL)
                                    .put("foreclosureCharge", importedForeclosureCharge ?: JSONObject.NULL)
                                    .put("bounceCharge", importedBounceCharge ?: JSONObject.NULL)
                                    .put("illustrativeSchedule", importedIllustrative)
                                    .put("scheduleRows", savedRows).put("warnings", JSONArray(importedWarnings))
                                context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE).edit()
                                    .putString("loan_document_metadata_$lenderName", metadata.toString()).apply()
                            }
                            error = ""
                            saved = true
                        }
                    }, enabled = !pdfBusy && (importedWarnings.isEmpty() || warningsAcknowledged) &&
                        importedWarnings.none { it.contains("paise-level decimal amounts") }, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
                        Icon(Icons.Default.Save, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Save Loan", fontWeight = FontWeight.Bold)
                    }
                    if (saved) Text("Loan saved on this device.", color = IncomeGreen, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun TransactionDetailsDialog(
    transaction: Transaction,
    allTransactions: List<Transaction>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onAddNote: () -> Unit,
    onAddTag: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onTips: () -> Unit
) {
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val categoryTotal = allTransactions.filter { it.category.equals(transaction.category, ignoreCase = true) && it.income == transaction.income }.sumOf { it.amount }
    val currency = Money
    val isLinkedLoanTransaction = transaction.transactionKind == "Loan repayment / EMI" || transaction.transactionKind == "Loan received"
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.92f),
            shape = RoundedCornerShape(30.dp),
            colors = CardDefaults.cardColors(containerColor = appCardSurface(Color(0xFFFCFCFF))),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(Modifier.width(54.dp).height(5.dp).clip(RoundedCornerShape(50)).background(Color(0xFFC9CDE0)))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close transaction details", tint = Ink) }
                        Text("TRANSACTION DETAILS", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        IconButton(onClick = onTips) { Icon(Icons.Default.Lightbulb, contentDescription = "Transaction tips", tint = Purple) }
                    }
                }
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(68.dp).clip(CircleShape).background(categoryTint(transaction.category)), contentAlignment = Alignment.Center) {
                            FinanceIconDisplay(savedFinanceIconKey(context, "category", transaction.category), categoryColor(transaction.category), Modifier.size(34.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(transaction.category, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text(transaction.title, color = Muted, fontSize = 14.sp)
                            Text((if (transaction.income) "+" else "−") + currency.format(transaction.amount), color = if (transaction.income) IncomeGreen else Ink, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                            Surface(color = if (transaction.income) IncomeTint else ExpenseTint, shape = RoundedCornerShape(50)) {
                                Text(if (transaction.income) "  INCOME  " else "  EXPENSE  ", modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp), color = if (transaction.income) IncomeGreen else ExpenseRed, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(Color(0xFFEEF4FC))), shape = RoundedCornerShape(18.dp)) {
                        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(48.dp).clip(CircleShape).background(IncomeGreen), contentAlignment = Alignment.Center) { Icon(Icons.Default.AccountBalanceWallet, null, tint = Color.White) }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Total in this category", color = Muted, fontSize = 12.sp)
                                Text(currency.format(categoryTotal), color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                            }
                            Icon(Icons.Default.ChevronRight, null, tint = Muted)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        if (!isLinkedLoanTransaction) DetailQuickAction("Edit", Icons.Default.Edit, LavenderTint, Purple, onEdit)
                        DetailQuickAction("Delete", Icons.Default.Delete, ExpenseTint, ExpenseRed) { showDeleteConfirm = true }
                        DetailQuickAction("Duplicate", Icons.Default.ContentCopy, SkyTint, Blue, onDuplicate)
                        if (!isLinkedLoanTransaction) {
                            DetailQuickAction("Add Note", Icons.Default.Notes, SkyTint, Blue, onAddNote)
                            DetailQuickAction("Add Tag", Icons.Default.LocalOffer, LavenderTint, Purple, onAddTag)
                        }
                    }
                    if (isLinkedLoanTransaction) {
                        Text(
                            if (transaction.transactionKind == "Loan repayment / EMI") "This payment is linked to the loan balance. Change its amount from Loans → EMI Quick Actions to keep the installment and balance synchronized." else "This loan receipt is linked to the loan balance. Delete it to reverse the recorded loan amount.",
                            color = Muted,
                            fontSize = 11.sp
                        )
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE1E6F1)), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 4.dp)) {
                            TransactionDetailRow(Icons.Default.FolderOpen, "Category", transaction.category)
                            TransactionDetailRow(Icons.Default.LocalOffer, "Tag", transaction.tag.ifBlank { "No tag added" })
                            TransactionDetailRow(Icons.Default.CalendarMonth, "Date", transaction.date)
                            TransactionDetailRow(Icons.Default.CreditCard, "Payment Method", transaction.paymentMethod.ifBlank { "Not set" })
                            TransactionDetailRow(Icons.Default.Storefront, "Merchant / Description", transaction.title)
                            TransactionDetailRow(Icons.Default.Notes, "Notes", transaction.notes.ifBlank { "No notes added" })
                            if (transaction.source.isNotBlank()) TransactionDetailRow(Icons.Default.NotificationsActive, "Captured from", transaction.source)
                            if (transaction.captureStatus.isNotBlank()) TransactionDetailRow(Icons.Default.Info, "Capture status", transaction.captureStatus)
                        }
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(Color(0xFFE6F8F5))), shape = RoundedCornerShape(18.dp)) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lightbulb, null, tint = Teal, modifier = Modifier.size(28.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("MoneyLog tip", color = Teal, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(if (transaction.income) "Check that this income is categorized correctly to keep reports accurate." else "Use consistent categories and tags to make monthly reports more useful.", color = Ink, fontSize = 12.sp)
                            }
                            IconButton(onClick = onTips) { Icon(Icons.Default.ChevronRight, null, tint = Teal) }
                        }
                    }
                }
                if (!isLinkedLoanTransaction) {
                    Button(onClick = onEdit, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(28.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0BAA83), contentColor = Color.White)) {
                        Icon(Icons.Default.Edit, null)
                        Spacer(Modifier.width(9.dp))
                        Text("Edit Transaction", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }
    }
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete transaction?") },
            text = { Text(if (isLinkedLoanTransaction) "This will permanently remove the linked loan transaction and reverse its saved loan balance adjustment and installment status." else "This will permanently remove this transaction from MoneyLog on this device.") },
            confirmButton = { TextButton(onClick = { showDeleteConfirm = false; onDelete() }) { Text("Delete", color = ExpenseRed) } },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
}


@Composable
private fun TransactionNoteDialog(
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var note by remember(initialNote) { mutableStateOf(initialNote) }
    val remaining = 500 - note.length
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = appGlassSurface(),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(42.dp).clip(CircleShape).background(SkyTint), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.EditNote, contentDescription = null, tint = Blue)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(if (initialNote.isBlank()) "Add transaction note" else "Edit transaction note", color = Ink, fontWeight = FontWeight.Bold)
                    Text("Keep a private reminder with this transaction", color = Muted, fontSize = 11.sp)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 500) note = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("e.g. Paid back for dinner, receipt number…") },
                    minLines = 4,
                    maxLines = 6,
                    shape = RoundedCornerShape(16.dp),
                    leadingIcon = { Icon(Icons.Default.Notes, null, tint = Muted) }
                )
                Text("$remaining characters remaining", color = Muted, fontSize = 11.sp, modifier = Modifier.align(Alignment.End))
            }
        },
        confirmButton = {
            Button(onClick = { onSave(note.trim()) }, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Default.Check, null); Spacer(Modifier.width(6.dp)); Text("Save note")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun TransactionTagDialog(
    initialTags: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val context = LocalContext.current
    val store = remember(context) {
        FinanceManagementStore(
            context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE),
            DEFAULT_MONEY_CATEGORIES,
            DEFAULT_MONEY_TAGS
        )
    }
    val initialSelected = remember(initialTags) {
        initialTags.split(Regex("[,;]"))
            .map { it.trim().removePrefix("#").trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.ROOT) }
    }
    val savedOptions = remember(initialTags) {
        store.loadTags().filter { it.isNotBlank() }.distinctBy { it.trim().lowercase(Locale.ROOT) }
    }
    var selected by remember(initialTags) { mutableStateOf(initialSelected) }
    var search by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val query = search.trim().removePrefix("#").trim()
    val filtered = savedOptions.filter { query.isBlank() || it.contains(query, ignoreCase = true) }
    val exactSaved = savedOptions.firstOrNull { it.equals(query, ignoreCase = true) }
    val alreadySelected = selected.any { it.equals(query, ignoreCase = true) }
    val canCreateTemporary = query.isNotBlank() && exactSaved == null && !alreadySelected

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = appGlassSurface(),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(42.dp).clip(CircleShape).background(LavenderTint), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.LocalOffer, contentDescription = null, tint = Purple)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Add tags", color = Ink, fontWeight = FontWeight.Bold)
                    Text("Choose saved tags or create one for this transaction", color = Muted, fontSize = 11.sp)
                }
            }
        },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it; error = "" },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Search or type a tag name") },
                    placeholder = { Text("e.g. Family, Travel, Reimbursement") },
                    singleLine = true,
                    shape = RoundedCornerShape(15.dp),
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = Muted) },
                    trailingIcon = {
                        if (search.isNotBlank()) IconButton(onClick = { search = "" }) {
                            Icon(Icons.Default.Close, "Clear search", tint = Muted)
                        }
                    }
                )
                if (selected.isNotEmpty()) {
                    Text("SELECTED · ${selected.size}", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        selected.forEach { tag ->
                            Surface(shape = RoundedCornerShape(50), color = LavenderTint) {
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Default.LocalOffer, null, tint = Purple, modifier = Modifier.size(13.dp))
                                    Text(tag, color = Ink, fontSize = 11.sp)
                                    Icon(Icons.Default.Close, null, tint = Muted, modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                    }
                }
                Text("AVAILABLE TAGS", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Column(Modifier.fillMaxWidth().heightIn(max = 210.dp).verticalScroll(rememberScrollState())) {
                    filtered.forEach { option ->
                        val checked = selected.any { it.equals(option, ignoreCase = true) }
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                selected = if (checked) selected.filterNot { it.equals(option, ignoreCase = true) }
                                    else (selected + option).distinctBy { it.lowercase(Locale.ROOT) }
                            }.padding(horizontal = 7.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Box(Modifier.size(34.dp).clip(CircleShape).background(categoryTint(option)), contentAlignment = Alignment.Center) {
                                Icon(financeIcon(financeIconKeyForName(option)), contentDescription = option, tint = categoryColor(option), modifier = Modifier.size(18.dp))
                            }
                            Text(option, color = Ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Checkbox(checked = checked, onCheckedChange = { value ->
                                selected = if (value) (selected + option).distinctBy { it.lowercase(Locale.ROOT) }
                                    else selected.filterNot { it.equals(option, ignoreCase = true) }
                            })
                        }
                    }
                    if (filtered.isEmpty() && !canCreateTemporary) {
                        Text("No matching saved tags.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
                    }
                }
                if (canCreateTemporary) {
                    OutlinedButton(
                        onClick = {
                            selected = (selected + query).distinctBy { it.lowercase(Locale.ROOT) }
                            search = ""
                            error = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(13.dp)
                    ) {
                        Icon(financeIcon(financeIconKeyForName(query)), null, tint = Purple)
                        Spacer(Modifier.width(8.dp))
                        Text("Create and select “$query”")
                    }
                    Text("This tag will be attached only to this transaction. It will not be added to Tag Management.", color = Muted, fontSize = 10.sp)
                }
                if (exactSaved != null && !alreadySelected) {
                    TextButton(onClick = {
                        selected = (selected + exactSaved).distinctBy { it.lowercase(Locale.ROOT) }
                        search = ""
                    }) {
                        Icon(Icons.Default.LocalOffer, null); Spacer(Modifier.width(5.dp)); Text("Select $exactSaved")
                    }
                }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selected.joinToString(", ")) }, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Default.Check, null); Spacer(Modifier.width(6.dp)); Text("Apply tags")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun DetailQuickAction(label: String, icon: ImageVector, tint: Color, iconColor: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.widthIn(min = 48.dp).clickable(onClick = onClick).padding(vertical = 3.dp)) {
        Box(Modifier.size(43.dp).clip(CircleShape).background(tint), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = iconColor, modifier = Modifier.size(21.dp))
        }
        Text(label, color = Ink, fontSize = 9.sp, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun TransactionDetailRow(icon: ImageVector, label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        Icon(icon, null, tint = Color(0xFF50617D), modifier = Modifier.size(19.dp))
        Text(label, color = Muted, fontSize = 12.sp, modifier = Modifier.weight(0.85f))
        Text(value, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End, modifier = Modifier.weight(1.15f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditTransactionDialog(transaction: Transaction, onDismiss: () -> Unit, onSave: (Transaction) -> Unit) {
    val accent = Color(0xFF5948F5)
    val context = LocalContext.current
    var title by remember(transaction) { mutableStateOf(transaction.title) }
    var amount by remember(transaction) { mutableStateOf(transaction.amount.toString()) }
    var category by remember(transaction) { mutableStateOf(transaction.category) }
    val categoryStore = remember(context) {
        val preferences = context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
        FinanceManagementStore(preferences, DEFAULT_MONEY_CATEGORIES, DEFAULT_MONEY_TAGS)
    }
    val categoryOptions = remember(transaction.category) {
        mutableStateListOf<String>().apply {
            addAll((categoryStore.loadCategories() + listOf(transaction.category, "Salary", "Other income", "Other", "Income"))
                .filter { it.isNotBlank() }
                .distinctBy { it.trim().lowercase(Locale.ROOT) })
        }
    }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var tag by remember(transaction) { mutableStateOf(transaction.tag) }
    var date by remember(transaction) { mutableStateOf(transaction.date) }
    var showDatePicker by remember { mutableStateOf(false) }
    var isIncome by remember(transaction) { mutableStateOf(transaction.income) }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.96f).border(2.dp, Color(0xFFB8D5F1), RoundedCornerShape(28.dp)),
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        shape = RoundedCornerShape(28.dp),
        containerColor = if (AppBlueGlass) appGlassSurface() else Color(0xFFFCFBFF),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(Modifier.width(54.dp).height(5.dp).clip(CircleShape).background(Color(0xFFD8D7E8)))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(54.dp).clip(RoundedCornerShape(18.dp)).background(accent), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(25.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Edit Transaction", color = Color(0xFF151B3D), fontWeight = FontWeight.Bold, fontSize = 21.sp)
                        Text("Update the details of your transaction", color = Color(0xFF66718F), fontSize = 12.sp)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(0xFFF0EFF8))) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF47516E))
                    }
                }
            }
        },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color(0xFFF0EFF8)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(if (!isIncome) accent else Color.Transparent).clickable { isIncome = false }.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text("Expense", color = if (!isIncome) Color.White else Color(0xFF59627F), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(if (isIncome) accent else Color.Transparent).clickable { isIncome = true }.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text("Income", color = if (isIncome) Color.White else Color(0xFF59627F), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Description") }, leadingIcon = { Icon(Icons.Default.ReceiptLong, null, tint = accent) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = accent, focusedLabelColor = accent, cursorColor = accent))
                OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("Amount (₹)") }, leadingIcon = { Icon(Icons.Default.CurrencyRupee, null, tint = accent) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = accent, focusedLabelColor = accent, cursorColor = accent))
                Box(Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        leadingIcon = { FinanceIconDisplay(savedFinanceIconKey(context, "category", category), categoryColor(category), Modifier.size(20.dp)) },
                        trailingIcon = {
                            IconButton(onClick = { showCategoryMenu = true }) {
                                Icon(Icons.Default.ExpandMore, contentDescription = "Choose category", tint = accent)
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().clickable { showCategoryMenu = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = accent, focusedLabelColor = accent)
                    )
                    DropdownMenu(
                        expanded = showCategoryMenu,
                        onDismissRequest = { showCategoryMenu = false },
                        modifier = Modifier.heightIn(max = 320.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text("+ Create category", color = accent, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, tint = accent) },
                            onClick = {
                                newCategoryName = ""
                                showCategoryMenu = false
                                showCreateCategoryDialog = true
                            }
                        )
                        HorizontalDivider()
                        categoryOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                leadingIcon = {
                                    if (category.equals(option, ignoreCase = true)) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = accent)
                                    }
                                },
                                onClick = {
                                    category = option
                                    showCategoryMenu = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(value = tag, onValueChange = { tag = it.removePrefix("#") }, label = { Text("Tag (optional)") }, leadingIcon = {
                    val primaryTag = tag.substringBefore(",").trim()
                    if (primaryTag.isBlank()) Icon(Icons.Default.LocalOffer, null, tint = accent, modifier = Modifier.size(20.dp))
                    else FinanceIconDisplay(savedFinanceIconKey(context, "tag", primaryTag), accent, Modifier.size(20.dp))
                }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = accent, focusedLabelColor = accent, cursorColor = accent))
                OutlinedTextField(value = date, onValueChange = {}, readOnly = true, label = { Text("Transaction date") }, leadingIcon = { Icon(Icons.Default.CalendarMonth, null, tint = accent) }, trailingIcon = { IconButton(onClick = { showDatePicker = true }) { Icon(Icons.Default.CalendarMonth, "Choose date", tint = accent) } }, modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true }, singleLine = true, shape = RoundedCornerShape(14.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = accent, focusedLabelColor = accent))
                if (showDatePicker) GlassCalendarDialog(initialDate = date, accent = accent, onDismiss = { showDatePicker = false }, onSelect = { date = it; showDatePicker = false })
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                val parsed = amount.toLongOrNull()
                if (title.isBlank() || parsed == null || parsed <= 0L) error = "Enter a description and valid amount."
                else {
                    val newCategory = if (isIncome) "Income" else category.ifBlank { "Other" }
                    // A category the user changed is "manual" and is never overwritten by re-categorisation.
                    val origin = CategoryOrigin.afterEdit(transaction.category, transaction.categoryOrigin, newCategory)
                    onSave(transaction.copy(title = title.trim(), amount = parsed, category = newCategory, date = date.ifBlank { "Date not set" }, income = isIncome, tag = tag.trim(), categoryOrigin = origin))
                }
            }, shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White), modifier = Modifier.height(50.dp)) {
                Icon(Icons.Default.Save, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(7.dp)); Text("Save changes", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(16.dp), modifier = Modifier.height(50.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF252C50))) { Text("Cancel", fontWeight = FontWeight.SemiBold) }
        }
    )
    if (showCreateCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showCreateCategoryDialog = false },
            title = { Text("Create category") },
            text = {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    label = { Text("Category name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = newCategoryName.trim()
                    if (name.isNotBlank()) {
                        val existing = categoryOptions.firstOrNull { it.equals(name, ignoreCase = true) }
                        if (existing != null) {
                            category = existing
                        } else {
                            // One-time category: keep it in this transaction editor only.
                            // Do not write it to Category Management preferences.
                            categoryOptions.add(name)
                            category = name
                        }
                        showCreateCategoryDialog = false
                    }
                }) { Text("Create", color = accent) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCategoryDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EditLoanDialog(loan: Loan, onDismiss: () -> Unit, onSave: (Loan) -> Unit) {
    var lender by remember(loan) { mutableStateOf(loan.lender) }
    var balance by remember(loan) { mutableStateOf(loan.balance.toString()) }
    var emi by remember(loan) { mutableStateOf(loan.emi.toString()) }
    var rate by remember(loan) { mutableStateOf(loan.annualRate.toString()) }
    var originalPrincipal by remember(loan) { mutableStateOf(loan.originalPrincipal.toString()) }
    var paymentsMade by remember(loan) { mutableStateOf(loan.paymentsMade.toString()) }
    var due by remember(loan) { mutableStateOf(loan.due) }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (AppBlueGlass) appGlassSurface() else Color(0xFFF8FAFF),
        shape = RoundedCornerShape(28.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Edit Loan / EMI", color = Color(0xFF14284B), fontWeight = FontWeight.Bold)
                Text("Update your loan details and EMI information", color = Color(0xFF64748B), fontSize = 12.sp)
            }
        },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(lender, { lender = it }, label = { Text("Lender") }, leadingIcon = { Icon(Icons.Default.AccountBalance, null, tint = Blue) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(originalPrincipal, { originalPrincipal = it.filter(Char::isDigit) }, label = { Text("Original principal (₹)") }, leadingIcon = { Icon(Icons.Default.CurrencyRupee, null, tint = Blue) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(15.dp))
                    OutlinedTextField(balance, { balance = it.filter(Char::isDigit) }, label = { Text("Outstanding balance (₹)") }, leadingIcon = { Icon(Icons.Default.AccountBalanceWallet, null, tint = Blue) }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(15.dp))
                }
                OutlinedTextField(paymentsMade, { paymentsMade = it.filter(Char::isDigit) }, label = { Text("EMI payments made (count)") }, leadingIcon = { Icon(Icons.Default.EventAvailable, null, tint = Blue) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp))
                OutlinedTextField(emi, { emi = it.filter(Char::isDigit) }, label = { Text("Monthly EMI (₹)") }, leadingIcon = { Icon(Icons.Default.CurrencyRupee, null, tint = Blue) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp))
                OutlinedTextField(rate, { rate = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Annual interest (%)") }, leadingIcon = { Icon(Icons.Default.Percent, null, tint = Blue) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp))
                LoanDateField("Next due date", due, { due = it })
                Text("Your outstanding balance will be saved as entered; changing the EMI or rate will not silently recalculate it.", color = Color(0xFF526783), fontSize = 11.sp, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFEAF4FF)).padding(12.dp))
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                val parsedBalance = balance.toLongOrNull()
                val parsedPrincipal = originalPrincipal.toLongOrNull()
                val parsedPayments = paymentsMade.toLongOrNull()
                val parsedEmi = emi.toLongOrNull()
                val parsedRate = rate.toDoubleOrNull()
                if (lender.isBlank() || parsedBalance == null || parsedBalance < 0L || parsedPrincipal == null || parsedPrincipal <= 0L || parsedBalance > parsedPrincipal || parsedPayments == null || parsedPayments < 0L || parsedEmi == null || parsedEmi <= 0L || parsedRate == null || parsedRate < 0.0) error = "Check lender, principal, outstanding balance, payment count, EMI and rate."
                else onSave(loan.copy(lender = lender.trim(), balance = parsedBalance, originalPrincipal = parsedPrincipal, paymentsMade = parsedPayments, emi = parsedEmi, annualRate = parsedRate, due = due.ifBlank { "Not set" }, startDate = due.takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) } ?: loan.startDate))
            }, shape = RoundedCornerShape(15.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue), modifier = Modifier.height(48.dp)) { Text("Save changes", fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(15.dp), modifier = Modifier.height(48.dp)) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)@Composable
private fun AddTransactionDialog(
    onDismiss: () -> Unit,
    initialIncome: Boolean = false,
    categoryRefreshToken: Int = 0,
    loans: List<Loan>,
    onAddLoan: (Loan) -> Unit,
    onSave: (String, Long, String, String, String, String, String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    val context = LocalContext.current
    // Read the same on-device category list used by Settings > Categories.
    // The refresh token changes whenever categories are added, renamed, or deleted.
    val savedCategories = remember(context, categoryRefreshToken) {
        val categoryPrefs = context.getSharedPreferences("open_finance_data", android.content.Context.MODE_PRIVATE)
        FinanceManagementStore(categoryPrefs, DEFAULT_MONEY_CATEGORIES, DEFAULT_MONEY_TAGS).loadCategories()
    }
    // Category Management has no income/expense type field, so show every saved
    // category for either transaction type instead of hiding user-created entries.
    val transactionCategoryOptions = (savedCategories + listOf("Salary", "Other income", "Other"))
        .distinctBy { it.lowercase(Locale.ROOT) }
    var isIncome by remember { mutableStateOf(initialIncome) }
    var transactionKind by remember { mutableStateOf(if (initialIncome) "Income" else "Expense") }
    var selectedLoanId by remember { mutableStateOf(loans.firstOrNull()?.id.orEmpty()) }
    val selectedLoan = loans.firstOrNull { it.id == selectedLoanId }
    val selectedLoanLender = selectedLoan?.lender.orEmpty()
    var selectedEmiDate by remember { mutableStateOf("") }
    var loanMenuExpanded by remember { mutableStateOf(false) }
    var emiMenuExpanded by remember { mutableStateOf(false) }
    var showInlineAddLoan by remember { mutableStateOf(false) }
    var newLoanLender by remember { mutableStateOf("") }
    var newLoanEmi by remember { mutableStateOf("") }
    var newLoanRate by remember { mutableStateOf("0") }
    var newLoanTenure by remember { mutableStateOf("12") }
    var newLoanDue by remember { mutableStateOf(java.time.LocalDate.now().plusMonths(1).withDayOfMonth(1).toString()) }
    var newLoanError by remember { mutableStateOf("") }
    val emiChoices = remember(selectedLoanId, loans) {
        val currentLoan = loans.firstOrNull { it.id == selectedLoanId }
        if (currentLoan == null) emptyList() else runCatching {
            val prefs = context.getSharedPreferences("open_finance_data", android.content.Context.MODE_PRIVATE)
            val raw = prefs.getString("bank_schedule_${currentLoan.lender}", null)
            val imported = if (raw.isNullOrBlank()) emptyList() else { val arr = JSONArray(raw); (0 until arr.length()).map { i -> arr.getJSONObject(i).getString("date") to arr.getJSONObject(i).getLong("amount") } }
            val generated = if (imported.isNotEmpty()) imported else {
                val first = parseScheduleDate(currentLoan.due) ?: nextLoanDueDate(currentLoan.due)
                val count = if (currentLoan.totalPayments > 0L) currentLoan.totalPayments.coerceIn(1L, 600L).toInt() else 60
                (0 until count).mapNotNull { i -> first?.plusMonths(i.toLong())?.let { it.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)) to currentLoan.emi } }
            }
            generated.filter { (label, _) -> prefs.getString("emi_status_${currentLoan.lender}_${label}", null) != "Paid" }
        }.getOrDefault(emptyList())
    }
    var category by remember {
        mutableStateOf(
            savedCategories.firstOrNull {
                it.equals(if (initialIncome) "Income" else "Food", ignoreCase = true)
            } ?: savedCategories.firstOrNull() ?: if (initialIncome) "Salary" else "Other"
        )
    }
    LaunchedEffect(savedCategories, transactionCategoryOptions) {
        if (category !in transactionCategoryOptions) {
            category = savedCategories.firstOrNull() ?: "Other"
        }
    }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    val preferences = remember { context.getSharedPreferences("open_finance_data", android.content.Context.MODE_PRIVATE) }
    val store = remember(preferences) { FinanceManagementStore(preferences, DEFAULT_MONEY_CATEGORIES, DEFAULT_MONEY_TAGS) }
    var tags by remember(store) { mutableStateOf(store.loadTags()) }
    var selectedTags by remember { mutableStateOf(listOf<String>()) }
    var tagMenuExpanded by remember { mutableStateOf(false) }
    var showCreateTag by remember { mutableStateOf(false) }
    var tagDraft by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(java.time.LocalDate.now().toString()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var paymentMethod by remember { mutableStateOf("UPI / Google Pay") }
    var paymentMenuExpanded by remember { mutableStateOf(false) }
    var showNotesEditor by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    LaunchedEffect(selectedLoanId, amount, date, emiChoices) {
        if (emiChoices.isNotEmpty()) {
            val parsedAmount = amount.toLongOrNull()
            val transactionDate = runCatching { java.time.LocalDate.parse(date) }.getOrNull()
            val best = emiChoices.minByOrNull { (label, emiAmount) ->
                val dueDate = parseScheduleDate(label)
                val dateDistance = if (dueDate != null && transactionDate != null) kotlin.math.abs(java.time.temporal.ChronoUnit.DAYS.between(transactionDate, dueDate)) else 36500L
                (if (parsedAmount != null && parsedAmount == emiAmount) 0L else 100000L) + dateDistance
            }
            if (selectedEmiDate.isBlank() || emiChoices.none { it.first == selectedEmiDate } || parsedAmount != null || transactionDate != null) selectedEmiDate = best?.first.orEmpty()
        } else selectedEmiDate = ""
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.96f).widthIn(max = 640.dp),
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        shape = if (AppBlueGlass) appGlassCardShape() else RoundedCornerShape(30.dp),
        containerColor = if (AppBlueGlass) appGlassSurface() else Color(0xFFFCFBFF),
        titleContentColor = Ink,
        textContentColor = Ink,
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(54.dp).clip(appGlassControlShape())
                        .background(if (AppBlueGlass) appGlassAccentBrush() else SolidColor(Green)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(27.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Add Transaction", color = Ink, fontWeight = FontWeight.Bold, fontSize = 21.sp)
                    Text("Record your transaction details", color = Muted, fontSize = 12.sp)
                }
                IconButton(onClick = onDismiss) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(if (AppBlueGlass) Color.White.copy(alpha = .56f) else Page), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Close, "Close", tint = Ink)
                    }
                }
            }
        },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 590.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Row(Modifier.fillMaxWidth().clip(appGlassCardShape()).background(if (AppBlueGlass) Color.White.copy(alpha = .48f) else Color(0xFFF0F2F8)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Expense", "Income", "Loan").forEach { option ->
                        val selected = if (option == "Loan") transactionKind.startsWith("Loan") else transactionKind == option
                        val accent = when (option) { "Expense" -> ExpenseRed; "Income" -> IncomeGreen; else -> Purple }
                        Box(Modifier.weight(1f).clip(appGlassControlShape()).background(if (selected) { if (AppBlueGlass) appGlassAccentBrush() else SolidColor(accent) } else SolidColor(Color.Transparent)).clickable {
                            transactionKind = option
                            isIncome = option == "Income"
                            if (option == "Expense" && (category.equals("Salary", true) || category.equals("Other income", true) || category.equals("Income", true))) category = "Other"
                            if (option == "Income" && !category.equals("Salary", true) && !category.equals("Other income", true) && !category.equals("Income", true)) category = "Salary"
                            if (option == "Loan") {
                                transactionKind = "Loan repayment / EMI"; isIncome = false
                                title = if (title.isBlank()) "Loan EMI payment" else title
                                category = "Loan repayment"
                            }
                        }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text(option, color = if (selected) Color.White else Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Card(shape = appGlassCardShape(), colors = CardDefaults.cardColors(containerColor = appCardSurface(Color(0xFFF1F3F7))), border = if (AppBlueGlass) androidx.compose.foundation.BorderStroke(1.dp, appGlassBorder()) else null, elevation = CardDefaults.cardElevation(defaultElevation = if (AppBlueGlass) appGlassCardElevation() else 1.dp)) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Amount", color = Color(0xFF25365C), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = amount, onValueChange = { amount = it.filter(Char::isDigit) },
                            modifier = Modifier.fillMaxWidth(), placeholder = { Text("0", fontSize = 30.sp) },
                            leadingIcon = { Icon(Icons.Default.CurrencyRupee, null, tint = Color(0xFF252C50), modifier = Modifier.size(25.dp)) },
                            trailingIcon = { Icon(Icons.Default.Calculate, "Calculator", tint = Color(0xFF66718F)) },
                            singleLine = true, shape = RoundedCornerShape(14.dp),
                            textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, color = Color(0xFF151B3D)),
                            colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.Transparent, focusedContainerColor = Color.Transparent, unfocusedBorderColor = Color.Transparent, focusedBorderColor = Color.Transparent)
                        )
                        Text("Enter transaction amount", color = Color(0xFF66718F), fontSize = 10.sp)
                    }
                }
                Text("Transaction Details", color = Color(0xFF151B3D), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Card(shape = appGlassCardShape(), colors = CardDefaults.cardColors(containerColor = appGlassSurface()), border = if (AppBlueGlass) androidx.compose.foundation.BorderStroke(1.dp, appGlassBorder()) else null, elevation = CardDefaults.cardElevation(defaultElevation = if (AppBlueGlass) appGlassCardElevation() else 1.dp)) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        ExposedDropdownMenuBox(expanded = categoryMenuExpanded, onExpandedChange = { categoryMenuExpanded = it }) {
                            Row(Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable).padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                                Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFFFFE9E5)), contentAlignment = Alignment.Center) {
                                    FinanceIconDisplay(savedFinanceIconKey(context, "category", category), categoryColor(category))
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Category", color = Color(0xFF66718F), fontSize = 10.sp)
                                    Text(category, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }
                                Icon(Icons.Default.KeyboardArrowDown, null, tint = Muted)
                            }
                            ExposedDropdownMenu(expanded = categoryMenuExpanded, onDismissRequest = { categoryMenuExpanded = false }) {
                                transactionCategoryOptions.forEach { option ->
                                    DropdownMenuItem(text = { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                        FinanceIconDisplay(savedFinanceIconKey(context, "category", option), categoryColor(option)); Text(option)
                                    } }, onClick = { category = option; categoryMenuExpanded = false })
                                }
                            }
                        }
                        Divider(color = Color(0xFFECEEF3))
                        Box {
                            Row(Modifier.fillMaxWidth().clickable { paymentMenuExpanded = true }.padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFE7F0FF)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.CreditCard, null, tint = Color(0xFF2369D8), modifier = Modifier.size(23.dp))
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Payment Method", color = Color(0xFF25365C), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(paymentMethod, color = Color(0xFF60708E), fontSize = 13.sp)
                                }
                                Icon(Icons.Default.ChevronRight, null, tint = Color(0xFF45658E))
                            }
                            DropdownMenu(expanded = paymentMenuExpanded, onDismissRequest = { paymentMenuExpanded = false }) {
                                listOf("UPI / Google Pay", "UPI", "Google Pay", "Cash", "Debit Card", "Credit Card", "PayPal", "Bank").forEach { method ->
                                    DropdownMenuItem(text = { Text(method) }, onClick = { paymentMethod = method; paymentMenuExpanded = false })
                                }
                            }
                        }
                        Divider(color = Color(0xFFECEEF3))
                        Row(Modifier.fillMaxWidth().clickable { showDatePicker = true }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                            Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFFF0E9FF)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.CalendarMonth, null, tint = Color(0xFF8A5BD6))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Date", color = Color(0xFF66718F), fontSize = 10.sp)
                                Text(if (date == java.time.LocalDate.now().toString()) "Select date" else date, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                            Icon(Icons.Default.KeyboardArrowDown, null, tint = Muted)
                        }
                        Divider(color = Color(0xFFECEEF3))
                        ExposedDropdownMenuBox(expanded = tagMenuExpanded, onExpandedChange = { tagMenuExpanded = it }) {
                            Row(Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable).padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                                Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFFE5F6ED)), contentAlignment = Alignment.Center) {
                                    val primaryTag = selectedTags.firstOrNull()
                                    if (primaryTag != null) FinanceIconDisplay(savedFinanceIconKey(context, "tag", primaryTag), savedFinanceColor(context, "tag", primaryTag), Modifier.size(21.dp))
                                    else Icon(Icons.Default.LocalOffer, null, tint = Color(0xFF299B68))
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Tags", color = Color(0xFF66718F), fontSize = 10.sp)
                                    Text(selectedTags.joinToString(", ").ifBlank { "Add tags" }, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }
                                Icon(Icons.Default.KeyboardArrowDown, null, tint = Muted)
                            }
                            ExposedDropdownMenu(expanded = tagMenuExpanded, onDismissRequest = { tagMenuExpanded = false }) {
                                DropdownMenuItem(text = { Text("Clear tags") }, onClick = { selectedTags = emptyList(); tagMenuExpanded = false })
                                tags.forEach { option ->
                                    DropdownMenuItem(text = { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                        FinanceIconDisplay(savedFinanceIconKey(context, "tag", option), savedFinanceColor(context, "tag", option), Modifier.size(20.dp))
                                        Text(option, Modifier.weight(1f)); if (option in selectedTags) Icon(Icons.Default.Check, null, tint = Green)
                                    } }, onClick = { selectedTags = if (option in selectedTags) selectedTags - option else selectedTags + option })
                                }
                                DropdownMenuItem(text = { Text("+ Create tag", color = Color(0xFF2878E8)) }, onClick = { tagMenuExpanded = false; tagDraft = ""; showCreateTag = true })
                            }
                        }
                        Divider(color = Color(0xFFECEEF3))
                        Column {
                            Row(Modifier.fillMaxWidth().clickable { showNotesEditor = !showNotesEditor }.padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFE9DE)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.ReceiptLong, null, tint = Color(0xFFC94B2D), modifier = Modifier.size(23.dp))
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Notes / Description", color = Color(0xFF25365C), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(if (notes.isBlank()) "Add notes (optional)" else notes, color = Color(0xFF60708E), fontSize = 13.sp, maxLines = 1)
                                }
                                Icon(Icons.Default.ChevronRight, null, tint = Color(0xFF45658E))
                            }
                            if (showNotesEditor) {
                                OutlinedTextField(value = notes, onValueChange = { notes = it }, modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text("Add notes (optional)") }, minLines = 2, shape = RoundedCornerShape(12.dp))
                            }
                        }
                    }
                }
                if (transactionKind.startsWith("Loan")) {
                    Card(colors = CardDefaults.cardColors(containerColor = appCardSurface(loanTint(selectedLoanLender.ifBlank { "Loan" }))), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text("LOAN DETAILS", color = loanAccent(selectedLoanLender.ifBlank { "Loan" }), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(selected = transactionKind == "Loan received", onClick = { transactionKind = "Loan received"; isIncome = true; category = "Loan received"; if (title.isBlank()) title = "Loan received" }, label = { Text("Loan received") }, modifier = Modifier.weight(1f))
                                FilterChip(selected = transactionKind == "Loan repayment / EMI", onClick = { transactionKind = "Loan repayment / EMI"; isIncome = false; category = "Loan repayment"; if (title.isBlank()) title = "Loan EMI payment" }, label = { Text("Repayment / EMI") }, modifier = Modifier.weight(1f))
                            }
                            ExposedDropdownMenuBox(expanded = loanMenuExpanded, onExpandedChange = { loanMenuExpanded = it }) {
                                OutlinedTextField(value = selectedLoanLender, onValueChange = {}, readOnly = true, modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(), label = { Text("Select existing loan") }, placeholder = { Text("Choose a loan") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = loanMenuExpanded) }, singleLine = true, shape = RoundedCornerShape(12.dp))
                                ExposedDropdownMenu(expanded = loanMenuExpanded, onDismissRequest = { loanMenuExpanded = false }) {
                                    loans.forEach { loan -> DropdownMenuItem(text = { Text(listOf(loan.lender, loan.loanNumber, loan.agreementNumber).filter { it.isNotBlank() }.distinct().joinToString(" · ")) }, onClick = { selectedLoanId = loan.id; loanMenuExpanded = false; selectedEmiDate = "" }) }
                                }
                            }
                            OutlinedButton(onClick = { newLoanLender = ""; newLoanEmi = ""; newLoanRate = "0"; newLoanTenure = "12"; newLoanDue = java.time.LocalDate.now().plusMonths(1).withDayOfMonth(1).toString(); newLoanError = ""; showInlineAddLoan = true }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Add a new loan")
                            }
                            if (transactionKind == "Loan repayment / EMI") {
                                ExposedDropdownMenuBox(expanded = emiMenuExpanded, onExpandedChange = { emiMenuExpanded = it }) {
                                    OutlinedTextField(value = selectedEmiDate, onValueChange = {}, readOnly = true, modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(), label = { Text("EMI installment (auto-matched)") }, placeholder = { Text("Select installment") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = emiMenuExpanded) }, singleLine = true, shape = RoundedCornerShape(12.dp))
                                    ExposedDropdownMenu(expanded = emiMenuExpanded, onDismissRequest = { emiMenuExpanded = false }) {
                                        emiChoices.forEach { (label, scheduledAmount) -> DropdownMenuItem(text = { Text("$label · ${Money.format(scheduledAmount)}") }, onClick = { selectedEmiDate = label; emiMenuExpanded = false }) }
                                    }
                                }
                                if (selectedLoan != null && selectedEmiDate.isNotBlank()) {
                                    val expectedAmount = emiChoices.firstOrNull { it.first == selectedEmiDate }?.second ?: selectedLoan.emi
                                    val enteredAmount = amount.toLongOrNull() ?: 0L
                                    Text(if (enteredAmount >= expectedAmount) "Full EMI amount covered — installment can be marked Paid." else "Partial payment: ${Money.format((expectedAmount - enteredAmount).coerceAtLeast(0L))} still due.", color = if (enteredAmount >= expectedAmount) IncomeGreen else Color(0xFFB45309), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
                if (showDatePicker) GlassCalendarDialog(initialDate = date, accent = Color(0xFF2878E8), onDismiss = { showDatePicker = false }, onSelect = { date = it; showDatePicker = false })
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Box(
                Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(18.dp))
                    .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color(0xFF5427E8), Color(0xFF8A35F0))))
                    .clickable {
                        val parsed = amount.toLongOrNull()
                        val validDate = runCatching { java.time.LocalDate.parse(date); true }.getOrDefault(false)
                        if (parsed == null || parsed <= 0) error = "Enter a valid amount."
                        else if (!validDate) error = "Enter the date as YYYY-MM-DD."
                        else if (transactionKind.startsWith("Loan") && selectedLoanLender.isBlank()) error = "Select an existing loan or add a new loan first."
                        else if (transactionKind == "Loan repayment / EMI" && selectedEmiDate.isBlank()) error = "Select the EMI installment to match this repayment."
                        else onSave(title.trim().ifBlank { notes.trim().ifBlank { category.ifBlank { "Other" } } }, parsed, transactionKind, category.ifBlank { "Other" }, date, paymentMethod, notes.trim(), selectedTags.joinToString(", "), selectedLoanLender, selectedEmiDate, selectedLoanId)
                    },
                contentAlignment = Alignment.Center
            ) { Text("Save Transaction", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = if (AppBlueGlass) Green else Green) } }
    )
    if (showCreateTag) {
        AlertDialog(
            onDismissRequest = { showCreateTag = false },
            title = { Text("Create Tag") },
            text = { OutlinedTextField(tagDraft, { tagDraft = it }, label = { Text("Tag name") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    val name = tagDraft.trim().removePrefix("#").trim()
                    if (name.isNotBlank()) {
                        val existing = tags.firstOrNull { it.equals(name, ignoreCase = true) }
                        if (existing != null) selectedTags = (selectedTags + existing).distinct()
                        else {
                            // One-time tag: available only in this transaction form.
                            // The selected tag is saved with the transaction, not Tag Management.
                            tags = (tags + name).distinctBy { it.trim().lowercase(Locale.ROOT) }
                            selectedTags = (selectedTags + name).distinct()
                        }
                        showCreateTag = false
                    }
                }) { Text("Save tag", color = Green) }
            },
            dismissButton = { TextButton(onClick = { showCreateTag = false }) { Text("Cancel") } }
        )
    }

    if (showInlineAddLoan) {
        AlertDialog(
            onDismissRequest = { showInlineAddLoan = false },
            title = { Text("Add a new loan") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Create the loan here, then link this transaction to it.", color = Muted, fontSize = 12.sp)
                    OutlinedTextField(newLoanLender, { newLoanLender = it; newLoanError = "" }, label = { Text("Bank / lender name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(newLoanEmi, { newLoanEmi = it.filter(Char::isDigit); newLoanError = "" }, label = { Text("Monthly EMI (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(newLoanRate, { newLoanRate = it.filter { c -> c.isDigit() || c == '.' }; newLoanError = "" }, label = { Text("Annual interest rate (%)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(newLoanTenure, { newLoanTenure = it.filter(Char::isDigit); newLoanError = "" }, label = { Text("Tenure (months)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LoanDateField("First EMI date", newLoanDue) { newLoanDue = it; newLoanError = "" }
                    if (newLoanError.isNotBlank()) Text(newLoanError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsedEmi = newLoanEmi.toLongOrNull()
                    val parsedRate = newLoanRate.toDoubleOrNull()
                    val parsedTenure = newLoanTenure.toLongOrNull()
                    val validDue = runCatching { java.time.LocalDate.parse(newLoanDue); true }.getOrDefault(false)
                    if (newLoanLender.isBlank() || loans.any { it.lender.equals(newLoanLender.trim(), true) }) newLoanError = "Enter a lender name that is not already in your loan list."
                    else if (parsedEmi == null || parsedEmi <= 0L || parsedRate == null || parsedRate < 0.0 || parsedTenure == null || parsedTenure !in 1L..600L || !validDue) newLoanError = "Check EMI, interest rate, tenure and first EMI date."
                    else {
                        val principal = amount.toLongOrNull()?.coerceAtLeast(1L) ?: parsedEmi
                        val newLoan = Loan(newLoanLender.trim(), 0L, parsedEmi, newLoanDue, parsedRate, principal, 0L, parsedTenure, startDate = newLoanDue)
                        onAddLoan(newLoan)
                        selectedLoanId = newLoan.id
                        selectedEmiDate = ""
                        if (transactionKind == "Expense" || transactionKind == "Income") {
                            transactionKind = "Loan received"
                            isIncome = true
                            category = "Loan received"
                            if (title.isBlank()) title = "Loan received"
                        }
                        showInlineAddLoan = false
                    }
                }) { Text("Add loan") }
            },
            dismissButton = { TextButton(onClick = { showInlineAddLoan = false }) { Text("Cancel") } }
        )
    }

    if (showInlineAddLoan) {
        AlertDialog(
            onDismissRequest = { showInlineAddLoan = false },
            title = { Text("Add a new loan") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Create the loan here, then link this transaction to it.", color = Muted, fontSize = 12.sp)
                    OutlinedTextField(newLoanLender, { newLoanLender = it; newLoanError = "" }, label = { Text("Bank / lender name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(newLoanEmi, { newLoanEmi = it.filter(Char::isDigit); newLoanError = "" }, label = { Text("Monthly EMI (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(newLoanRate, { newLoanRate = it.filter { c -> c.isDigit() || c == '.' }; newLoanError = "" }, label = { Text("Annual interest rate (%)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(newLoanTenure, { newLoanTenure = it.filter(Char::isDigit); newLoanError = "" }, label = { Text("Tenure (months)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LoanDateField("First EMI date", newLoanDue) { newLoanDue = it; newLoanError = "" }
                    if (newLoanError.isNotBlank()) Text(newLoanError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsedEmi = newLoanEmi.toLongOrNull()
                    val parsedRate = newLoanRate.toDoubleOrNull()
                    val parsedTenure = newLoanTenure.toLongOrNull()
                    val validDue = runCatching { java.time.LocalDate.parse(newLoanDue); true }.getOrDefault(false)
                    if (newLoanLender.isBlank() || loans.any { it.lender.equals(newLoanLender.trim(), true) }) newLoanError = "Enter a lender name that is not already in your loan list."
                    else if (parsedEmi == null || parsedEmi <= 0L || parsedRate == null || parsedRate < 0.0 || parsedTenure == null || parsedTenure !in 1L..600L || !validDue) newLoanError = "Check EMI, interest rate, tenure and first EMI date."
                    else {
                        val principal = amount.toLongOrNull()?.coerceAtLeast(1L) ?: parsedEmi
                        val newLoan = Loan(newLoanLender.trim(), 0L, parsedEmi, newLoanDue, parsedRate, principal, 0L, parsedTenure, startDate = newLoanDue)
                        onAddLoan(newLoan)
                        selectedLoanId = newLoan.id
                        selectedEmiDate = ""
                        if (transactionKind == "Expense" || transactionKind == "Income") {
                            transactionKind = "Loan received"
                            isIncome = true
                            category = "Loan received"
                            if (title.isBlank()) title = "Loan received"
                        }
                        showInlineAddLoan = false
                    }
                }) { Text("Add loan") }
            },
            dismissButton = { TextButton(onClick = { showInlineAddLoan = false }) { Text("Cancel") } }
        )
    }

}



private fun transactionDateOrNull(transaction: Transaction, today: java.time.LocalDate = java.time.LocalDate.now()): java.time.LocalDate? {
    val raw = transaction.date.trim()
    if (raw.isBlank()) return null
    return runCatching {
        when {
            raw.equals("today", ignoreCase = true) || raw.equals("just now", ignoreCase = true) -> today
            raw.equals("yesterday", ignoreCase = true) -> today.minusDays(1)
            Regex("^\\d{4}-\\d{2}-\\d{2}(?:[T ].*)?$").matches(raw) -> java.time.LocalDate.parse(raw.take(10))
            Regex("^\\d{4}/\\d{1,2}/\\d{1,2}$").matches(raw) -> { val p = raw.split("/"); java.time.LocalDate.of(p[0].toInt(), p[1].toInt(), p[2].toInt()) }
            Regex("^\\d{1,2}[/-]\\d{1,2}[/-]\\d{4}$").matches(raw) -> { val p = raw.split(Regex("[/-]")); java.time.LocalDate.of(p[2].toInt(), p[1].toInt(), p[0].toInt()) }
            Regex("^\\d{1,2} [A-Za-z]{3,9}(?: \\d{4})?$").matches(raw) -> {
                val p = raw.split(" "); val hasYear = p.size == 3; val monthPattern = if (p[1].length > 3) "MMMM" else "MMM"
                val fmt = java.time.format.DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d $monthPattern" + if (hasYear) " yyyy" else "").toFormatter(Locale.ENGLISH)
                val parsed = fmt.parse(raw); val year = if (hasYear) parsed.get(java.time.temporal.ChronoField.YEAR) else today.year
                java.time.LocalDate.of(year, parsed.get(java.time.temporal.ChronoField.MONTH_OF_YEAR), parsed.get(java.time.temporal.ChronoField.DAY_OF_MONTH))
            }
            Regex("^[A-Za-z]{3,9} \\d{1,2}(?:,? \\d{4})?$").matches(raw) -> {
                val normalized = raw.replace(",", ""); val p = normalized.split(" "); val hasYear = p.size == 3; val monthPattern = if (p[0].length > 3) "MMMM" else "MMM"
                val fmt = java.time.format.DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("$monthPattern d" + if (hasYear) " yyyy" else "").toFormatter(Locale.ENGLISH)
                val parsed = fmt.parse(normalized); val year = if (hasYear) parsed.get(java.time.temporal.ChronoField.YEAR) else today.year
                java.time.LocalDate.of(year, parsed.get(java.time.temporal.ChronoField.MONTH_OF_YEAR), parsed.get(java.time.temporal.ChronoField.DAY_OF_MONTH))
            }
            else -> null
        }
    }.getOrNull()
}
private fun transactionBelongsToMonth(transaction: Transaction, month: YearMonth, today: java.time.LocalDate = java.time.LocalDate.now()): Boolean =
    transactionDateOrNull(transaction, today)?.let { YearMonth.from(it) == month } ?: false

private fun transactionKey(transaction: Transaction): String {
    fun normalize(value: String): String = value.trim()
        .replace(Regex("\\s+"), " ")
        .lowercase(Locale.ROOT)
    // Inbox message IDs make SMS re-scans idempotent without merging two legitimate
    // same-amount purchases from the same sender on the same day.
    if (transaction.notificationKey.startsWith("sms-import:")) return transaction.notificationKey
    val normalizedDate = transactionDateOrNull(transaction)?.toString() ?: normalize(transaction.date)
    return "${normalize(transaction.title)}|${normalizedDate}|${transaction.amount}|${transaction.income}"
}

private fun saveTransactions(context: android.content.Context, transactions: List<Transaction>) {
    val array = JSONArray()
    transactions.forEach { transaction ->
        array.put(JSONObject().apply {
            put("title", transaction.title)
            put("category", transaction.category)
            put("date", transaction.date)
            put("amount", transaction.amount)
            put("income", transaction.income)
            put("source", transaction.source)
            put("notificationKey", transaction.notificationKey)
            put("captureStatus", transaction.captureStatus)
            put("paymentMethod", transaction.paymentMethod)
            put("notes", transaction.notes)
            put("tag", transaction.tag)
            put("loanLender", transaction.loanLender)
            put("emiInstallmentDate", transaction.emiInstallmentDate)
            put("transactionKind", transaction.transactionKind)
            put("loanPrincipalReduction", transaction.loanPrincipalReduction)
            put("loanInterestPortion", transaction.loanInterestPortion)
            put("loanPaymentCounted", transaction.loanPaymentCounted)
            put("loanAllocationRecorded", transaction.loanAllocationRecorded)
            put("loanReceiptPrincipalAdded", transaction.loanReceiptPrincipalAdded)
            put("categoryOrigin", transaction.categoryOrigin)
            put("loanId", transaction.loanId)
            put("payeeName", transaction.payeeName)
            put("payeeContact", transaction.payeeContact)
            put("payeeUpiId", transaction.payeeUpiId)
        })
    }
    context.getSharedPreferences("open_finance_data", android.content.Context.MODE_PRIVATE)
        .edit().putString("transactions", array.toString()).apply()
}

private fun loadTransactions(context: android.content.Context): List<Transaction>? = runCatching {
    val raw = context.getSharedPreferences("open_finance_data", android.content.Context.MODE_PRIVATE)
        .getString("transactions", null) ?: return null
    val array = JSONArray(raw)
    (0 until array.length()).map { index ->
        val item = array.getJSONObject(index)
        Transaction(
            item.getString("title"),
            item.optString("category", "Other"),
            item.optString("date", ""),
            item.getLong("amount"),
            item.optBoolean("income", false),
            item.optString("source", ""),
            item.optString("notificationKey", ""),
            item.optString("captureStatus", ""),
            item.optString("paymentMethod", "Not set"),
            item.optString("notes", ""),
            item.optString("tag", ""),
            item.optString("loanLender", ""),
            item.optString("emiInstallmentDate", ""),
            item.optString("transactionKind", ""),
            item.optLong("loanPrincipalReduction", 0L),
            item.optLong("loanInterestPortion", 0L),
            item.optBoolean("loanPaymentCounted", false),
            item.optBoolean("loanAllocationRecorded", false),
            item.optLong("loanReceiptPrincipalAdded", 0L),
            item.optString("categoryOrigin", CategoryOrigin.UNKNOWN),
            item.optString("loanId", ""),
            item.optString("payeeName", ""),
            item.optString("payeeContact", ""),
            item.optString("payeeUpiId", "")
        )
    }
}.getOrNull()


private fun loadLoans(context: Context): List<Loan>? = runCatching {
    val prefs = context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
    val raw = prefs.getString("loans", null) ?: return null
    val legacy = LoanIdMigration.parseLegacy(raw) ?: return null
    val plan = LoanIdMigration.plan(legacy)
    val loans = plan.loans.map { planned ->
        val item = planned.legacy
        Loan(
            lender = item.lender,
            balance = item.balance,
            emi = item.emi,
            due = item.due,
            annualRate = item.annualRate,
            originalPrincipal = item.originalPrincipal,
            paymentsMade = item.paymentsMade,
            totalPayments = item.totalPayments,
            borrowerName = item.borrowerName,
            agreementNumber = item.agreementNumber,
            loanNumber = item.loanNumber,
            startDate = item.startDate,
            id = planned.loanId
        )
    }
    // Persist generated IDs immediately so they remain stable even if the user closes the app before editing a loan.
    if (legacy.indices.any { legacy[it].existingId != loans[it].id }) saveLoans(context, loans)
    loans
}.getOrNull()

private fun saveLoans(context: Context, loans: List<Loan>) {
    val array = JSONArray()
    loans.forEach { loan ->
        array.put(JSONObject()
            .put("id", loan.id)
            .put("lender", loan.lender)
            .put("balance", loan.balance)
            .put("emi", loan.emi)
            .put("due", loan.due)
            .put("annualRate", loan.annualRate)
            .put("originalPrincipal", loan.originalPrincipal)
            .put("paymentsMade", loan.paymentsMade)
            .put("totalPayments", loan.totalPayments)
            .put("borrowerName", loan.borrowerName)
            .put("agreementNumber", loan.agreementNumber)
            .put("loanNumber", loan.loanNumber)
            .put("startDate", loan.startDate))
    }
    context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
        .edit().putString("loans", array.toString()).apply()
}

private fun csvEscape(value: String): String =
    if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
        "\"" + value.replace("\"", "\"\"") + "\""
    } else value

@Composable
private fun SalarySettingsScreen(onSave: (Boolean, Long) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("salary_auto_enabled", false)) }
    var amountText by remember { mutableStateOf(prefs.getLong("salary_auto_amount", 0L).takeIf { it > 0L }?.toString().orEmpty()) }
    var message by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(appPageBrush()).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Salary automation", fontSize = 26.sp, color = Ink, fontWeight = FontWeight.Bold)
        InfoCard("Monthly payday rule", "MoneyLog records salary on the 31st when it is Monday–Friday. If the 31st is Saturday or Sunday, it uses the preceding Friday. In months with fewer than 31 days, it uses the last Monday–Friday of that month.", Icons.Default.CalendarMonth)
        Card(colors = CardDefaults.cardColors(containerColor = appGlassSurface()), shape = appGlassCardShape()) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Automatically add salary", color = Ink, fontWeight = FontWeight.SemiBold)
                        Text("Adds one income transaction per month.", color = Muted, fontSize = 12.sp)
                    }
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                OutlinedTextField(value = amountText, onValueChange = { amountText = it.filter(Char::isDigit) }, label = { Text("Monthly salary amount") }, leadingIcon = { Text("₹") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    val amount = amountText.toLongOrNull()
                    if (enabled && (amount == null || amount <= 0L)) message = "Enter a valid salary amount before enabling automation."
                    else {
                        onSave(enabled, amount ?: 0L)
                        message = if (enabled) "Salary automation saved." else "Salary automation is turned off."
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Save salary settings") }
                if (message.isNotBlank()) Text(message, color = Ink, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun RecategorizePreviewDialog(
    proposals: List<RecategorizeProposal>,
    onDismiss: () -> Unit,
    onApply: (List<RecategorizeProposal>) -> Unit
) {
    var selected by remember(proposals) { mutableStateOf(proposals.toSet()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Review suggested categories") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Untick anything you want to keep as Other. Only the category changes; the amount, date and title stay the same.",
                    color = Muted,
                    fontSize = 12.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { selected = proposals.toSet() }) { Text("Select all") }
                    TextButton(onClick = { selected = emptySet() }) { Text("Select none") }
                }
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(proposals) { proposal ->
                        val checked = proposal in selected
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                selected = if (checked) selected - proposal else selected + proposal
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { selected = if (it) selected + proposal else selected - proposal }
                            )
                            Column(Modifier.weight(1f)) {
                                Text(proposal.transaction.title, color = Ink, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                Text(
                                    proposal.transaction.date + " · " + Money.format(proposal.transaction.amount),
                                    color = Muted,
                                    fontSize = 12.sp
                                )
                                Text(
                                    "Other → " + proposal.newCategory + " (" + SmsRecategorizer.describe(proposal.kind) + ")",
                                    color = categoryColor(proposal.newCategory),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(proposals.filter { it in selected }) }, enabled = selected.isNotEmpty()) {
                Text("Apply " + selected.size)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ImportTransactionsScreen(
    message: String,
    preview: List<Transaction>,
    onChooseFile: () -> Unit,
    onChooseReceipt: () -> Unit,
    onReviewRecategorize: () -> Unit,
    onScanSms: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onImport: () -> Unit
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(appPageBrush()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Import transactions", fontSize = 26.sp, color = Ink, fontWeight = FontWeight.Bold)
            Text("Import a bank statement or manage bank SMS transactions. New eligible bank alerts are saved automatically after permission is granted.", color = Muted)
        }
        item {
            InfoCard(
                "Scan bank SMS",
                "After you grant SMS permissions, new clear bank debit and credit alerts are imported automatically and saved on this device directly into your transactions. Message contents are processed locally and are not uploaded. OTPs, failed payments and unclear messages are ignored. Hourly sync checks for missed alerts.",
                Icons.Default.Sms
            )
        }
        item {
            Button(onClick = onScanSms, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.MarkEmailRead, null)
                Spacer(Modifier.width(8.dp))
                Text("Enable auto-import & scan older SMS")
            }
            Text(
                "If Android says access was denied or restricted, open App Info. On some APK installs, use the three-dot menu > Allow restricted settings (if shown), then Permissions > SMS. Android controls this restriction; MoneyLog cannot bypass it.",
                color = Muted,
                fontSize = 12.sp
            )
            OutlinedButton(onClick = onOpenAppSettings, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Settings, null)
                Spacer(Modifier.width(8.dp))
                Text("Open app settings")
            }
        }
        item {
            InfoCard(
                "Import a UPI payment receipt",
                "Share a completed receipt from any UPI app to MoneyLog, or choose an image or PDF below. MoneyLog reads the receipt on this device and suggests the amount, payee and category for your review.",
                Icons.Default.Share
            )
        }
        item {
            OutlinedButton(onClick = onChooseReceipt, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.ReceiptLong, null)
                Spacer(Modifier.width(8.dp))
                Text("Choose receipt image or PDF")
            }
        }
        item {
            InfoCard(
                "CSV import",
                "Choose a bank statement CSV with columns such as Date, Description/Narration, Amount, and optionally Category or separate Debit and Credit columns. Duplicate transactions are skipped.",
                Icons.Default.FolderOpen
            )
        }
        item {
            OutlinedButton(onClick = onChooseFile, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.FolderOpen, null)
                Spacer(Modifier.width(8.dp))
                Text("Choose CSV file")
            }
        }
        item {
            InfoCard(
                "Re-categorise older SMS transactions",
                "Looks at SMS-imported expenses still labelled Other and suggests categories from the merchant or payee. You review every change first, and categories you chose yourself are never changed.",
                Icons.Default.Sms
            )
        }
        item {
            OutlinedButton(onClick = onReviewRecategorize, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Sms, null)
                Spacer(Modifier.width(8.dp))
                Text("Review suggested categories")
            }
        }
        if (message.isNotBlank()) item { Text(message, color = Ink) }
        if (preview.isNotEmpty()) {
            item {
                Text(
                    if (preview.any { it.source == "Payment app share" }) "Review shared payment" else "New SMS transactions are added automatically.",
                    color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp
                )
            }
            items(preview.take(100)) { transaction ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = appGlassSurface()),
                    border = androidx.compose.foundation.BorderStroke(1.dp, appGlassBorder())
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            Modifier.size(42.dp).clip(CircleShape).background((if (transaction.income) IncomeGreen else ExpenseRed).copy(alpha = .13f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(if (transaction.income) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward, null, tint = if (transaction.income) IncomeGreen else ExpenseRed)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(transaction.title, color = Ink, fontWeight = FontWeight.SemiBold, maxLines = 2)
                            Text(transaction.date + " · " + transaction.category, color = Muted, fontSize = 12.sp)
                            if (transaction.source == "Payment app share") {
                                if (transaction.payeeName.isNotBlank()) Text("Recipient: " + transaction.payeeName, color = Muted, fontSize = 12.sp)
                                if (transaction.payeeContact.isNotBlank()) Text("Contact: " + transaction.payeeContact, color = Muted, fontSize = 12.sp)
                                if (transaction.payeeUpiId.isNotBlank()) Text("UPI ID: " + transaction.payeeUpiId, color = Muted, fontSize = 12.sp)
                                Text("Note: " + transaction.notes, color = Muted, fontSize = 12.sp, maxLines = 3)
                            }
                            Text(if (transaction.income) "Income" else "Expense", color = if (transaction.income) IncomeGreen else ExpenseRed, fontSize = 12.sp)
                        }
                        Text((if (transaction.income) "+" else "−") + Money.format(transaction.amount), color = if (transaction.income) IncomeGreen else ExpenseRed, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (preview.size > 100) item { Text("Showing the first 100 of " + preview.size + " detected transactions.", color = Muted, fontSize = 12.sp) }
        }
        item {
            Text("New transactions ready: " + preview.size, color = Ink, fontWeight = FontWeight.SemiBold)
            Button(onClick = onImport, enabled = preview.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                Text(if (preview.any { it.source == "Payment app share" }) "Import shared payment" else "Import reviewed transactions")
            }
        }
    }
}


private fun readRecentBankSms(context: Context): List<Transaction> {
    val cutoff = System.currentTimeMillis() - 90L * 24L * 60L * 60L * 1000L
    // Collected first so own-account keys learned from every scanned SMS are available when categorising.
    val pending = mutableListOf<PendingSms>()
    val projection = arrayOf(android.provider.Telephony.Sms._ID, android.provider.Telephony.Sms.ADDRESS, android.provider.Telephony.Sms.BODY, android.provider.Telephony.Sms.DATE)
    context.contentResolver.query(
        android.provider.Telephony.Sms.Inbox.CONTENT_URI,
        projection,
        android.provider.Telephony.Sms.DATE + " >= ?",
        arrayOf(cutoff.toString()),
        android.provider.Telephony.Sms.DATE + " DESC"
    )?.use { cursor ->
        val idIndex = cursor.getColumnIndex(android.provider.Telephony.Sms._ID)
        val addressIndex = cursor.getColumnIndex(android.provider.Telephony.Sms.ADDRESS)
        val bodyIndex = cursor.getColumnIndex(android.provider.Telephony.Sms.BODY)
        val dateIndex = cursor.getColumnIndex(android.provider.Telephony.Sms.DATE)
        var scanned = 0
        while (cursor.moveToNext() && scanned < 500) {
            scanned++
            val body = cursor.getString(bodyIndex).orEmpty()
            val smsDate = cursor.getLong(dateIndex)
            val receivedDate = java.time.Instant.ofEpochMilli(smsDate)
                .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
            SmsTransactionImporter.learnOwnAccount(context, body)
            val parsed = BankSmsParser.parse(body, receivedDate) ?: continue
            val sender = if (addressIndex >= 0) cursor.getString(addressIndex).orEmpty().trim() else ""
            pending += PendingSms(sender, body, smsDate, parsed)
        }
    }
    return pending.map { sms ->
        val parsed = sms.parsed
        val sender = sms.sender
        val id = sender.lowercase(Locale.ROOT) + ":" + sms.smsDate + ":" + sms.body.hashCode()
        val notes = buildString {
            append("Detected from a bank SMS. Verify details before relying on this entry.")
            if (parsed.exactAmount.contains('.')) {
                append(" Exact SMS amount: ₹").append(parsed.exactAmount)
                append(". Stored amount is rounded to the nearest rupee; verify before import.")
            }
        }
        Transaction(
            title = parsed.merchant?.let { (if (parsed.income) "From " else "To ") + it }
                ?: if (sender.isBlank()) "Bank SMS transaction" else "Bank SMS · " + sender,
            category = SmsTransactionImporter.categorize(context, sender, sms.body, parsed).category,
            date = parsed.date,
            amount = parsed.amount,
            income = parsed.income,
            source = "SMS import",
            notificationKey = "sms-import:" + id,
            captureStatus = "",
            notes = notes,
            categoryOrigin = CategoryOrigin.AUTO
        )
    }
}

private data class PendingSms(val sender: String, val body: String, val smsDate: Long, val parsed: ParsedBankSmsTransaction)

internal fun parseTransactionCsv(csv: String): List<Transaction> {
    val rows = mutableListOf<List<String>>()
    var row = mutableListOf<String>()
    var cell = StringBuilder()
    var quoted = false
    var i = 0
    while (i < csv.length) {
        val ch = csv[i]
        when {
            ch == '"' && quoted && i + 1 < csv.length && csv[i + 1] == '"' -> { cell.append('"'); i++ }
            ch == '"' -> quoted = !quoted
            (ch == ',' || ch == ';' || ch == '\t') && !quoted -> { row.add(cell.toString().trim()); cell = StringBuilder() }
            (ch == '\n' || ch == '\r') && !quoted -> {
                if (ch == '\r' && i + 1 < csv.length && csv[i + 1] == '\n') i++
                row.add(cell.toString().trim())
                if (row.any { it.isNotBlank() }) rows.add(row)
                row = mutableListOf()
                cell = StringBuilder()
            }
            else -> cell.append(ch)
        }
        i++
    }
    row.add(cell.toString().trim())
    if (row.any { it.isNotBlank() }) rows.add(row)
    require(rows.size >= 2) { "CSV must contain a header row and at least one transaction." }
    val header = rows.first().map { it.replace("\uFEFF", "").trim().lowercase(Locale.ROOT).replace("_", " ") }
    fun findHeader(vararg names: String) = names.firstNotNullOfOrNull { name -> header.indexOf(name).takeIf { it >= 0 } }
    val dateIndex = findHeader("date", "transaction date", "txn date", "value date", "posting date", "posted date", "date of transaction")
    val titleIndex = findHeader("description", "narration", "details", "merchant", "particulars", "transaction details", "title")
    val amountIndex = findHeader("amount", "transaction amount", "txn amount")
    val debitIndex = findHeader("debit", "withdrawal", "withdrawals", "money out")
    val creditIndex = findHeader("credit", "deposit", "deposits", "money in")
    val typeIndex = findHeader("type", "transaction type", "dr/cr")
    val categoryIndex = findHeader("category")
    val paymentMethodIndex = findHeader("payment method", "payment mode", "mode")
    val notesIndex = findHeader("notes", "note", "remarks", "comments")
    val tagIndex = findHeader("tag", "tags")
    require(dateIndex != null) { "Could not identify a Date column. Include Date or Transaction Date in the CSV header." }
    require(titleIndex != null && (amountIndex != null || debitIndex != null || creditIndex != null)) {
        "Could not identify columns. Include Description/Narration and Amount, or separate Debit and Credit columns."
    }
    fun amountAt(values: List<String>, index: Int?): Long {
        if (index == null || index !in values.indices) return 0L
        val cleaned = values[index].replace(",", "").replace("₹", "").replace("INR", "", ignoreCase = true).replace(" ", "").trim()
        return cleaned.replace(Regex("[^0-9.()-]"), "").replace("(", "-").replace(")", "").toDoubleOrNull()?.let { kotlin.math.abs(it).toLong() } ?: 0L
    }
    return rows.drop(1).mapNotNull { values ->
        val title = values.getOrNull(titleIndex)?.trim().orEmpty()
        val transactionDate = values.getOrNull(dateIndex)?.trim().orEmpty()
        if (title.isBlank() || transactionDate.isBlank()) return@mapNotNull null
        val debit = amountAt(values, debitIndex)
        val credit = amountAt(values, creditIndex)
        val rawAmount = if (amountIndex != null) amountAt(values, amountIndex) else maxOf(debit, credit)
        if (rawAmount <= 0L) return@mapNotNull null
        val type = values.getOrNull(typeIndex ?: -1).orEmpty().lowercase(Locale.ROOT)
        val isIncome = if (creditIndex != null || debitIndex != null) credit > 0L && debit == 0L
            else type.contains("cr") || type.contains("credit") || (amountIndex != null && values.getOrNull(amountIndex)?.trim()?.startsWith("+") == true)
        Transaction(
            title = title,
            category = values.getOrNull(categoryIndex ?: -1)?.takeIf { it.isNotBlank() } ?: if (isIncome) "Income" else "Imported",
            date = transactionDate,
            amount = rawAmount,
            income = isIncome,
            paymentMethod = values.getOrNull(paymentMethodIndex ?: -1)?.takeIf { it.isNotBlank() } ?: "Not set",
            notes = values.getOrNull(notesIndex ?: -1).orEmpty(),
            tag = values.getOrNull(tagIndex ?: -1).orEmpty().removePrefix("#").trim()
        )
    }.also { require(it.isNotEmpty()) { "No valid transaction rows found. Check the CSV column names and amounts." } }
}


@Composable
internal fun GlassCalendarDialog(
    initialDate: String,
    accent: Color = Color(0xFF167DE5),
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    transactionDates: Set<String> = emptySet(),
    selectImmediatelyOnTap: Boolean = false
) {
    val today = remember { java.time.LocalDate.now() }
    var selectedDate by remember(initialDate) {
        mutableStateOf(runCatching { java.time.LocalDate.parse(initialDate.take(10)) }.getOrDefault(today))
    }
    var visibleMonth by remember(initialDate) { mutableStateOf(YearMonth.from(selectedDate)) }
    val daysInMonth = visibleMonth.lengthOfMonth()
    val firstDayOffset = visibleMonth.atDay(1).dayOfWeek.value % 7
    val cellCount = ((firstDayOffset + daysInMonth + 6) / 7) * 7
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp),
            shape = RoundedCornerShape(30.dp),
            color = if (AppBlueGlass) Color(0xF2F7FCFF) else MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = if (AppBlueGlass) .95f else .65f)),
            shadowElevation = 22.dp
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("SELECT DATE", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Text(visibleMonth.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + visibleMonth.year, color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    }
                    Row {
                        IconButton(onClick = { visibleMonth = visibleMonth.minusMonths(1) }) {
                            Icon(Icons.Default.ChevronLeft, "Previous month", tint = accent)
                        }
                        IconButton(onClick = { visibleMonth = visibleMonth.plusMonths(1) }) {
                            Icon(Icons.Default.ChevronRight, "Next month", tint = accent)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { weekday ->
                        Box(Modifier.weight(1f).height(28.dp), contentAlignment = Alignment.Center) {
                            Text(weekday, color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                (0 until cellCount / 7).forEach { week ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        (0..6).forEach { weekday ->
                            val day = week * 7 + weekday - firstDayOffset + 1
                            val validDay = day in 1..daysInMonth
                            val date = if (validDay) visibleMonth.atDay(day) else null
                            val isSelected = date == selectedDate
                            val isToday = date == today
                            val hasTransactions = date?.toString() in transactionDates
                            Box(
                                Modifier.weight(1f).aspectRatio(1f).padding(2.dp)
                                    .clip(CircleShape)
                                    .background(when {
                                        isSelected -> accent
                                        hasTransactions -> accent.copy(alpha = .20f)
                                        isToday -> accent.copy(alpha = .12f)
                                        else -> Color.Transparent
                                    })
                                    .then(if (validDay) Modifier.clickable { selectedDate = date!!; if (selectImmediatelyOnTap) onSelect(date.toString()) } else Modifier),
                                contentAlignment = Alignment.Center
                            ) {
                                if (validDay) Text(
                                    day.toString(),
                                    color = when {
                                        isSelected -> Color.White
                                        isToday -> accent
                                        else -> Ink
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected || isToday || hasTransactions) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { selectedDate = today; visibleMonth = YearMonth.from(today) }) { Text("Today", color = accent) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onDismiss) { Text("Cancel", color = Muted) }
                        Spacer(Modifier.width(4.dp))
                        Button(onClick = { onSelect(selectedDate.toString()) }, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = accent)) {
                            Text("Select date", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

