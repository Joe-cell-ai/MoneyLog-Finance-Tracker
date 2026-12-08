package com.openfinanceai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/**
 * Shared, idempotent SMS persistence used by the live receiver and hourly inbox sync.
 * All work is local; entries are regular transactions, not review-queue items.
 */
internal object SmsTransactionImporter {
    private val lock = Any()

    private const val OWN_ACCOUNT_KEYS = "sms_own_account_keys"
    private const val DELETED_TRANSACTION_KEYS = "sms_deleted_transaction_keys"

    /** Accounts (for example "icici:450") that bank SMS have shown to belong to this user. */
    fun ownAccountKeys(context: Context): Set<String> =
        context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
            .getStringSet(OWN_ACCOUNT_KEYS, emptySet()).orEmpty().toSet()

    /**
     * Remembers the account an SMS was sent about so later transfers to it are recognised as
     * own-account transfers. Only the bank name and last digits are stored.
     */
    fun learnOwnAccount(context: Context, body: String) {
        val key = SmsCategorizer.ownAccountKeyFrom(body) ?: return
        val prefs = context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
        val current = prefs.getStringSet(OWN_ACCOUNT_KEYS, emptySet()).orEmpty()
        if (key in current) return
        prefs.edit().putStringSet(OWN_ACCOUNT_KEYS, HashSet(current).apply { add(key) }).apply()
    }

    /** The single categorisation entry point shared by automatic and manual SMS import. */
    fun categorize(context: Context, sender: String, body: String, parsed: ParsedBankSmsTransaction): SmsCategorization =
        SmsCategorizer.categorize(
            SmsCategoryInput(
                sender = sender,
                payee = parsed.merchant,
                body = body,
                income = parsed.income,
                ownAccountKeys = ownAccountKeys(context)
            )
        )

    fun import(context: Context, senderRaw: String, timestamp: Long, body: String): Boolean = synchronized(lock) {
        val sender = senderRaw.trim()
        learnOwnAccount(context, body)
        val receivedDate = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        val parsed = BankSmsParser.parse(body, receivedDate) ?: return false
        val key = "sms-import:${sender.lowercase(Locale.ROOT)}:$timestamp:${body.hashCode()}"
        val prefs = context.getSharedPreferences("open_finance_data", Context.MODE_PRIVATE)
        // A deleted imported SMS remains suppressed even when the inbox is rescanned.
        if (key in prefs.getStringSet(DELETED_TRANSACTION_KEYS, emptySet()).orEmpty()) return false
        val rows = runCatching { JSONArray(prefs.getString("transactions", "[]") ?: "[]") }
            .getOrElse { JSONArray() }
        for (i in 0 until rows.length()) {
            val existing = rows.optJSONObject(i) ?: continue
            val existingKey = existing.optString("notificationKey")
            if (existingKey == key) return false

            // Inbox sync and the SMS receiver can see the same message at different
            // times. The received timestamp therefore cannot be part of duplicate
            // identity; sender + original message hash remains stable across replays.
            if (isSameSmsMessage(existingKey, sender, body.hashCode())) return false
        }

        val title = parsed.merchant?.let { (if (parsed.income) "From " else "To ") + it }
            ?: if (sender.isBlank()) "Bank SMS transaction" else "Bank SMS · $sender"
        val reference = Regex("""(?i)\b(?:txn(?:\s*id)?|transaction\s*id|upi\s*ref(?:erence)?(?:\s*(?:no|number))?|rrn|utr)\s*[:：#-]?\s*([A-Z0-9]{8,})\b""")
            .find(body)?.groupValues?.getOrNull(1).orEmpty()
        val notes = buildString {
            append("Imported automatically from a bank SMS.")
            if (reference.isNotBlank()) append(" UPI reference: ").append(reference).append(".")
            if (parsed.exactAmount.contains('.')) {
                append(" Exact SMS amount: ₹").append(parsed.exactAmount)
                append(". Stored amount is rounded to the nearest rupee.")
            }
        }
        val newRow = JSONObject()
            .put("title", title)
            .put("category", categorize(context, sender, body, parsed).category)
            .put("date", parsed.date)
            .put("amount", parsed.amount)
            .put("income", parsed.income)
            .put("source", "SMS auto import")
            .put("notificationKey", key)
            .put("captureStatus", "")
            .put("paymentMethod", "Not set")
            .put("notes", notes)
            .put("tag", "")
            .put("categoryOrigin", CategoryOrigin.AUTO)

        // Keep all automatically imported SMS transactions together at the top,
        // sorted by the original SMS timestamp (newest first). This also repairs
        // older mixed ordering as the hourly inbox sync encounters existing rows.
        val smsRows = mutableListOf<JSONObject>()
        val otherRows = mutableListOf<JSONObject>()
        for (index in 0 until rows.length()) {
            val existing = rows.optJSONObject(index) ?: continue
            if (existing.optString("source").equals("SMS auto import", ignoreCase = true)) {
                smsRows.add(existing)
            } else {
                otherRows.add(existing)
            }
        }
        smsRows.add(newRow)
        val reordered = JSONArray()
        smsRows.sortedByDescending { timestampFromKey(it.optString("notificationKey")) }
            .forEach(reordered::put)
        otherRows.forEach(reordered::put)
        prefs.edit().putString("transactions", reordered.toString()).commit()
    }

    /** True when an existing import key represents the same sender and SMS body. */
    internal fun isSameSmsMessage(existingKey: String, senderRaw: String, bodyHash: Int): Boolean {
        if (!existingKey.startsWith("sms-import:")) return false
        val keySender = existingKey.removePrefix("sms-import:").substringBefore(':')
        val keyBodyHash = existingKey.substringAfterLast(':', "").toIntOrNull() ?: return false
        return keySender.equals(senderRaw.trim(), ignoreCase = true) && keyBodyHash == bodyHash
    }

    private fun timestampFromKey(key: String): Long {
        if (!key.startsWith("sms-import:")) return Long.MIN_VALUE
        val withoutPrefix = key.removePrefix("sms-import:")
        val timestampPart = withoutPrefix.substringAfter(':', "").substringBeforeLast(':', "")
        return timestampPart.toLongOrNull() ?: Long.MIN_VALUE
    }
}

