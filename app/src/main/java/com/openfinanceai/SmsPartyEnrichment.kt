package com.openfinanceai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Backward-compatible enrichment for SMS transactions. The app's existing JSON transaction
 * store remains the source of truth; new fields are optional and old backups remain readable.
 */
internal object SmsPartyEnrichment {
    private val bankPattern = Regex(
        "\\b(State Bank of India|IDFC FIRST|Bank of Baroda|Kotak|HDFC|SBI|ICICI|Axis|PNB|Canara|Union|BOB|IDFC|Yes|IndusInd|Federal|Indian Bank)\\b(?:\\s+Bank)?",
        RegexOption.IGNORE_CASE
    )
    private val accountPattern = Regex("(?:A/c|AC|Acct|Account)\\s*(?:no\\.?)?\\s*[X*]*([0-9]{3,6})", RegexOption.IGNORE_CASE)
    private val bankAccountPhrase = Regex(
        ".*?(?:A/c|AC|Acct|Account)\\s*(?:no\\.?)?\\s*[X*]*[0-9]{3,6}\\s*",
        RegexOption.IGNORE_CASE
    )
    private val aliases = listOf(
        "myjio" to ("MyJio" to "Utilities/Phone"),
        "apsrtc" to ("APSRTC" to "Transport/Public transit"),
        "tsrtc" to ("TSRTC" to "Transport/Public transit"),
        "airtel" to ("Airtel" to "Utilities/Phone"),
        "bharti" to ("Airtel" to "Utilities/Phone"),
        "flipkart" to ("Flipkart" to "Shopping"),
        "amazon" to ("Amazon" to "Shopping"),
        "swiggy" to ("Swiggy" to "Food"),
        "zomato" to ("Zomato" to "Food"),
        "google" to ("Google" to "Subscriptions"),
        "jio" to ("Jio" to "Utilities/Phone")
    )

    private data class Parties(val bank: String?, val last4: String?, val merchant: String?)

    private fun parse(raw: String): Parties {
        val bankRaw = bankPattern.find(raw)?.groupValues?.get(1)
        val bank = when (bankRaw?.lowercase(Locale.ROOT)) {
            "state bank of india", "sbi" -> "SBI"
            "idfc first", "idfc" -> "IDFC"
            "bob", "bank of baroda" -> "Bank of Baroda"
            else -> bankRaw?.split(" ")?.joinToString(" ") { it.lowercase(Locale.ROOT).replaceFirstChar(Char::uppercase) }
        }
        val last = accountPattern.find(raw)?.groupValues?.get(1)?.takeLast(4)
        var merchant = bankAccountPhrase.replace(raw.trim(), "")
        merchant = merchant.replace(Regex("^(?:to|from|at|paid to|sent to)\\s+", RegexOption.IGNORE_CASE), "")
        merchant = merchant.replace(Regex("\\s+(?:on|ref|upi|txn|utr)\\b.*$", RegexOption.IGNORE_CASE), "")
        merchant = merchant.replace(Regex("@[A-Za-z0-9.\\-]+"), "")
        merchant = merchant.replace(Regex("[^A-Za-z0-9 .&'-]"), " ").replace(Regex("\\s+"), " ").trim()
        val clean = merchant.takeIf { it.isNotBlank() && !it.all(Char::isDigit) }
            ?.let { value ->
                val alias = aliases.firstOrNull { value.contains(it.first, ignoreCase = true) }?.second?.first
                alias ?: value.split(" ").joinToString(" ") { word ->
                    if (word.length <= 5 && word.any(Char::isLetter) && word == word.uppercase(Locale.ROOT)) word
                    else word.lowercase(Locale.ROOT).replaceFirstChar(Char::uppercase)
                }
            }
        return Parties(bank, last, clean)
    }

    private fun categoryFor(merchant: String?): String? {
        val value = merchant?.lowercase(Locale.ROOT) ?: return null
        return aliases.firstOrNull { value.contains(it.second.first, ignoreCase = true) || value.contains(it.first, ignoreCase = true) }?.second?.second
    }

    /** Enriches a newly created transaction JSON object without changing its existing schema. */
    fun enrichNew(row: JSONObject, rawSms: String) {
        val parties = parse(rawSms)
        val oldTitle = row.optString("title")
        val merchant = parties.merchant ?: oldTitle.removePrefix("To ").removePrefix("From ").takeIf { it.isNotBlank() }
        if (!merchant.isNullOrBlank()) row.put("title", merchant)
        parties.bank?.let { row.put("bankName", it) }
        parties.last4?.let { row.put("accountLast4", it) }
        categoryFor(merchant)?.let { suggested ->
            if (row.optString("categoryOrigin") == CategoryOrigin.AUTO || row.optString("category") in setOf("Other", "Bank transfer")) {
                row.put("category", suggested)
                row.put("categoryOrigin", CategoryOrigin.AUTO)
            }
        }
        row.put("partyParseVersion", 1)
    }

    /**
     * One-time safe migration of legacy SMS titles. Only auto-imported rows are touched;
     * rows with an explicit user category origin or user-edited marker are preserved.
     */
    fun migrateLegacyTransactions(context: Context): Int {
        val prefs = context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
        val marker = "sms_party_legacy_migration_v1"
        if (prefs.getBoolean(marker, false)) return 0
        synchronized(this) {
            if (prefs.getBoolean(marker, false)) return 0
            val rows = runCatching { JSONArray(prefs.getString("transactions", "[]") ?: "[]") }.getOrElse { JSONArray() }
            var changed = 0
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                if (row.optString("source") !in setOf("SMS auto import", "SMS import")) continue
                if (row.optBoolean("userEdited", false)) continue
                if (row.optString("categoryOrigin").equals("USER", true) || row.optString("categoryOrigin").equals("MANUAL", true)) continue
                if (row.optInt("partyParseVersion", 0) >= 1) continue
                val oldTitle = row.optString("title")
                val parties = parse(oldTitle)
                if (parties.bank == null && parties.last4 == null && parties.merchant == null) {
                    row.put("partyParseVersion", 1)
                    continue
                }
                parties.bank?.let { row.put("bankName", it) }
                parties.last4?.let { row.put("accountLast4", it) }
                parties.merchant?.let { row.put("title", it) }
                categoryFor(parties.merchant)?.let { suggested ->
                    if (row.optString("category") in setOf("Other", "Bank transfer")) row.put("category", suggested)
                }
                row.put("partyParseVersion", 1)
                changed++
            }
            val migrationWrite = prefs.edit()
            if (changed > 0) migrationWrite.putString("transactions", rows.toString())
            // Commit the completion marker together with the transaction rewrite so a failed
            // persistence operation never causes the migration to be skipped on the next launch.
            migrationWrite.putBoolean(marker, true).commit()
            return changed
        }
    }
}
