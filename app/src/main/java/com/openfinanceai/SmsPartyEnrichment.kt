package com.openfinanceai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Normalizes bank-SMS payee names while retaining the app's existing JSON transaction store.
 * Keep aliases centralized so live imports and legacy migration use identical rules.
 */
internal object SmsPartyEnrichment {
    private data class Alias(val tokens: List<String>, val display: String, val category: String)

    private val aliases = listOf(
        Alias(listOf("myjio", "jio recharge", "jiofiber", "jio fiber"), "MyJio", "Utilities/Phone"),
        Alias(listOf("apsrtc", "andhra pradesh state road transport"), "APSRTC", "Transport/Public transit"),
        Alias(listOf("tsrtc", "telangana state road transport"), "TSRTC", "Transport/Public transit"),
        Alias(listOf("airtel", "bharti airtel"), "Airtel", "Utilities/Phone"),
        Alias(listOf("bsnl"), "BSNL", "Utilities/Phone"),
        Alias(listOf("vi recharge", "vodafone idea", "idea cellular"), "Vi", "Utilities/Phone"),
        Alias(listOf("amazon", "amzn"), "Amazon", "Shopping"),
        Alias(listOf("flipkart"), "Flipkart", "Shopping"),
        Alias(listOf("swiggy"), "Swiggy", "Food"),
        Alias(listOf("zomato"), "Zomato", "Food"),
        Alias(listOf("google play", "google"), "Google", "Subscriptions"),
        Alias(listOf("netflix"), "Netflix", "Subscriptions"),
        Alias(listOf("spotify"), "Spotify", "Subscriptions"),
        Alias(listOf("uber"), "Uber", "Transport/Public transit"),
        Alias(listOf("ola cabs", "ola"), "Ola", "Transport/Public transit")
    )

    private val bankPattern = Regex(
        "\\b(State Bank of India|IDFC FIRST|Bank of Baroda|Kotak|HDFC|SBI|ICICI|Axis|PNB|Canara|Union|BOB|IDFC|Yes|IndusInd|Federal|Indian Bank)\\b(?:\\s+Bank)?",
        RegexOption.IGNORE_CASE
    )
    private val accountPattern = Regex(
        "(?:A/c|AC|Acct|Account)\\s*(?:no\\.?)?\\s*[X*]*([0-9]{3,6})",
        RegexOption.IGNORE_CASE
    )
    private val bankAccountPhrase = Regex(
        ".*?(?:A/c|AC|Acct|Account)\\s*(?:no\\.?)?\\s*[X*]*[0-9]{3,6}\\s*",
        RegexOption.IGNORE_CASE
    )

    private data class Parties(val bank: String?, val last4: String?, val merchant: String?, val category: String?)

    private fun findAlias(text: String): Alias? {
        val normalized = text.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), " ").trim()
        return aliases.firstOrNull { alias ->
            alias.tokens.any { token ->
                val needle = token.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), " ").trim()
                needle.isNotEmpty() && Regex("(^| )" + Regex.escape(needle) + "($| )").containsMatchIn(normalized)
            }
        }
    }

    private fun extractPayee(raw: String, income: Boolean): String? {
        // Explicit salary credits have no merchant/payee. Use a stable Salary title
        // and let the category be Salary rather than exposing the bank's NEFT narration.
        if (income && Regex("""(?i)\\b salary \\b""".replace(" ", "")).containsMatchIn(raw)) {
            return "Salary"
        }
        val candidate = if (income) {
            Regex("""(?is)\bfrom\s+(.+?)(?=\s+(?:UPI\s*[:#]|IMPS\b|NEFT\b|UTR\b)|[.;,\n]|$)""")
                .find(raw)?.groupValues?.getOrNull(1)
        } else {
            // In ICICI alerts "CRED Club credited" names the beneficiary, not the account owner.
            Regex("""(?is);\s*(.+?)\s+credited\s*(?:\.|$)""")
                .find(raw)?.groupValues?.getOrNull(1)
        }
        return candidate?.trim(' ', '.', ',', ';', ':', '-')
            ?.takeIf { it.isNotBlank() }
    }

    private fun parse(raw: String): Parties {
        val alias = findAlias(raw)
        val bankRaw = bankPattern.find(raw)?.groupValues?.get(1)
        val bank = when (bankRaw?.lowercase(Locale.ROOT)) {
            "state bank of india", "sbi" -> "SBI"
            "idfc first", "idfc" -> "IDFC"
            "bob", "bank of baroda" -> "Bank of Baroda"
            else -> bankRaw?.split(" ")?.joinToString(" ") { it.lowercase(Locale.ROOT).replaceFirstChar(Char::uppercase) }
        }
        val last4 = accountPattern.find(raw)?.groupValues?.get(1)?.takeLast(4)
        val merchant = raw
            .replace(Regex("""(?i)^(?:to|from)\s+"""), "")
            .replace(Regex("""(?i)\s+(?:UPI|IMPS|NEFT|UTR|RRN)\s*[:#].*$"""), "")
            .replace(Regex("""@[A-Za-z0-9.\-]+"""), "")
            .replace(Regex("""[^A-Za-z0-9 .&'-]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        val cleaned = alias?.display ?: merchant
            .takeIf { it.isNotBlank() && !it.all(Char::isDigit) }
            ?.split(" ")?.joinToString(" ") { word ->
                if (word.length <= 5 && word.any(Char::isLetter) && word == word.uppercase(Locale.ROOT)) word
                else word.lowercase(Locale.ROOT).replaceFirstChar(Char::uppercase)
            }
        return Parties(bank, last4, cleaned, alias?.category)
    }

    /** Enrich a newly created transaction JSON object with normalized merchant details. */
    fun enrichNew(row: JSONObject, rawSms: String) {
        val income = row.optBoolean("income", false)
        val extractedPayee = extractPayee(rawSms, income)
        val parties = parse(extractedPayee ?: rawSms)
        val merchant = parties.merchant
            ?: row.optString("title").removePrefix("To ").removePrefix("From ").takeIf { it.isNotBlank() }
        if (!merchant.isNullOrBlank()) row.put("title", merchant)
        parties.bank?.let { row.put("bankName", it) }
        parties.last4?.let { row.put("accountLast4", it) }
        val suggestedCategory = when {
            income && Regex("""(?i)\\bsalary\\b""").containsMatchIn(rawSms) -> "Salary"
            else -> parties.category
        }
        suggestedCategory?.let { suggested ->
            if (row.optString("categoryOrigin") == CategoryOrigin.AUTO ||
                row.optString("category") in setOf("Other", "Bank transfer")) {
                row.put("category", suggested)
                row.put("categoryOrigin", CategoryOrigin.AUTO)
            }
        }
        row.put("partyParseVersion", 3)
    }

    /**
     * Versioned migration: v1 already ran on some installs with incomplete parsing rules.
     * v2 deliberately revisits those rows, using both saved title and notes as parse input.
     */
    fun migrateLegacyTransactions(context: Context): Int {
        val prefs = context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
        val marker = "sms_party_legacy_migration_v2"
        if (prefs.getBoolean(marker, false)) return 0
        synchronized(this) {
            if (prefs.getBoolean(marker, false)) return 0
            val rows = runCatching { JSONArray(prefs.getString("transactions", "[]") ?: "[]") }
                .getOrElse { JSONArray() }
            var changed = 0
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                if (row.optString("source") !in setOf("SMS auto import", "SMS import")) continue
                if (row.optBoolean("userEdited", false)) continue
                val origin = row.optString("categoryOrigin")
                if (origin.equals("USER", true) || origin.equals("MANUAL", true)) continue

                val oldTitle = row.optString("title")
                val parseInput = listOf(oldTitle, row.optString("notes"))
                    .filter { it.isNotBlank() }.joinToString(" ")
                val parties = parse(parseInput)
                val canonicalMerchant = parties.merchant
                var rowChanged = false

                if (!canonicalMerchant.isNullOrBlank() && canonicalMerchant != oldTitle) {
                    row.put("title", canonicalMerchant)
                    rowChanged = true
                }
                parties.bank?.let {
                    if (row.optString("bankName") != it) { row.put("bankName", it); rowChanged = true }
                }
                parties.last4?.let {
                    if (row.optString("accountLast4") != it) { row.put("accountLast4", it); rowChanged = true }
                }
                parties.category?.let { suggested ->
                    if (origin == CategoryOrigin.AUTO || row.optString("category") in setOf("Other", "Bank transfer")) {
                        if (row.optString("category") != suggested) {
                            row.put("category", suggested)
                            row.put("categoryOrigin", CategoryOrigin.AUTO)
                            rowChanged = true
                        }
                    }
                }
                if (row.optInt("partyParseVersion", 0) < 2) {
                    row.put("partyParseVersion", 2)
                    rowChanged = true
                }
                if (rowChanged) changed++
            }
            val editor = prefs.edit()
            if (changed > 0) editor.putString("transactions", rows.toString())
            editor.putBoolean(marker, true).commit()
            return changed
        }
    }
}
