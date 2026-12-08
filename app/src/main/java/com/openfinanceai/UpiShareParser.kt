package com.openfinanceai

import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Parses user-shared payment receipts. Payment apps do not expose a common private-note API;
 * this parser only uses text the user explicitly shares with MoneyLog.
 */
internal object UpiShareParser {
    private val amountPattern = Regex("""(?i)(?:₹|rs\.?|inr)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""")
    private val notePatterns = listOf(
        Regex("""(?im)^\s*(?:add\s+note|note|remarks?|message|description|purpose)\s*[:：-]\s*(.+?)\s*$"""),
        Regex("""(?im)^\s*for\s*[:：-]\s*(.+?)\s*$""")
    )
    private val payeePatterns = listOf(
        Regex("""(?im)^\s*(?:paid\s+to|sent\s+to|transferred\s+to|recipient|payee|merchant)\s*[:：-]?\s*(.+?)\s*$"""),
        Regex("""(?im)^\s*to\s*[:：-]\s*(.+?)\s*$"""),
        Regex("""(?im)^[ \t]*.+?[ \t]+paid[ \t]*\r?\n[ \t]*([^\r\n]+)[ \t]*$"""),
        Regex("""(?im)^\s*.+?\s+paid\s+(.+?)\s*$""")
    )
    private val upiIdPattern = Regex("""(?i)\b[a-z0-9][a-z0-9._-]{1,}@[a-z][a-z0-9.-]{1,}\b""")
    private val phonePattern = Regex("""(?<!\d)(?:\+91[- ]?)?[6-9]\d{9}(?!\d)""")
    private val namedPayeePattern = Regex("""(?im)^\s*(?:name|paid\s+to|sent\s+to|recipient|payee)\s*[:：-]?\s*([^\n]+?)\s*$""")
    private val referencePattern = Regex("""(?i)\b(?:txn(?:\s*id)?|transaction\s*id|upi\s*ref(?:erence)?(?:\s*(?:no|number))?|rrn|utr)\s*[:：#-]?\s*([A-Z0-9]{8,})\b""")
    private val isoDatePattern = Regex("""(?i)\b(?:date|on)\s*[:：-]?\s*(20\d{2}-\d{2}-\d{2})\b""")
    private val receiptDatePattern = Regex("""(?i)\b(\d{1,2}\s+[A-Za-z]{3,9}\s+20\d{2})(?:,\s*\d{1,2}:\d{2}\s*[AP]M)?\b""")

    private data class NoteRule(val category: String, val pattern: Regex)

    private val noteRules = listOf(
        NoteRule("Household", Regex("""(?i)\b(?:plywood|furniture|carpenter|woodwork|home\s+improvement|bedroom|kitchen\s+work|renovation|interior|paint|plumbing|hardware)\b""")),
        NoteRule(SmsCategories.FOOD, Regex("""(?i)\b(?:grocer(?:y|ies)|vegetables|fruits|milk|provisions|supermarket)\b""")),
        NoteRule(SmsCategories.FOOD_DINING_OUT, Regex("""(?i)\b(?:restaurant|dinner|lunch|breakfast|cafe|eating\s+out)\b""")),
        NoteRule(SmsCategories.FOOD_TAKEOUT, Regex("""(?i)\b(?:swiggy|zomato|food\s+delivery|takeaway|takeout)\b""")),
        NoteRule(SmsCategories.ELECTRICITY, Regex("""(?i)\b(?:electricity|power\s+bill|bescom)\b""")),
        NoteRule(SmsCategories.WATER, Regex("""(?i)\bwater\s+bill\b""")),
        NoteRule(SmsCategories.GAS, Regex("""(?i)\b(?:gas\s+bill|cylinder)\b""")),
        NoteRule(SmsCategories.INTERNET, Regex("""(?i)\b(?:internet|broadband|wifi)\b""")),
        NoteRule(SmsCategories.PHONE, Regex("""(?i)\b(?:mobile\s+recharge|phone\s+bill)\b""")),
        NoteRule(SmsCategories.FUEL, Regex("""(?i)\b(?:petrol|diesel|fuel)\b""")),
        NoteRule(SmsCategories.TAXI, Regex("""(?i)\b(?:taxi|cab|ola|uber|rapido)\b""")),
        NoteRule(SmsCategories.PUBLIC_TRANSIT, Regex("""(?i)\b(?:metro|bus\s+ticket|train\s+ticket)\b""")),
        NoteRule(SmsCategories.HEALTHCARE, Regex("""(?i)\b(?:medicine|medical|pharmacy|hospital|doctor)\b""")),
        NoteRule(SmsCategories.EDUCATION, Regex("""(?i)\b(?:school|college|tuition|course\s+fee|education)\b""")),
        NoteRule(SmsCategories.INSURANCE, Regex("""(?i)\b(?:insurance|premium)\b""")),
        NoteRule(SmsCategories.CREDIT_CARD_BILL, Regex("""(?i)\b(?:credit\s+card\s+bill|card\s+payment)\b""")),
        NoteRule(SmsCategories.SHOPPING, Regex("""(?i)\b(?:shopping|clothes|clothing|electronics|purchase|online\s+order)\b""")),
        NoteRule(SmsCategories.TRAVEL, Regex("""(?i)\b(?:hotel|flight|travel|trip|booking)\b""")),
        NoteRule("Household", Regex("""(?i)\b(?:rent|house\s+rent)\b"""))
    )

    /** Returns a reviewable transaction candidate, never saves it automatically. */
    fun parse(sharedText: String): Transaction? {
        val text = sharedText.trim()
        if (text.isBlank()) return null

        val amountValue = amountPattern.findAll(text).firstOrNull()?.groupValues?.getOrNull(1)
            ?.replace(",", "")?.toBigDecimalOrNull() ?: return null
        if (amountValue <= BigDecimal.ZERO) return null
        val amount = runCatching { amountValue.setScale(0, RoundingMode.HALF_UP).longValueExact() }.getOrNull()
            ?: return null

        val labelledNote = notePatterns.firstNotNullOfOrNull { pattern ->
            pattern.find(text)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
        }
        // Some receipts (including CRED's UPI receipt) show the note as plain text beside
        // a pencil icon, without a "Note:" label. Preserve the line before the transaction footer.
        val unlabelledReceiptNote = run {
            val afterAmount = text.substring(amountPattern.find(text)?.range?.last?.plus(1) ?: text.length)
            afterAmount.lineSequence()
                .map { it.trim().trimStart('✎', '✏', '•').trim() }
                .firstOrNull { line ->
                    line.isNotBlank() &&
                        !Regex("""(?i)^(?:txn(?:\s*id)?|transaction\s*id|upi\s*ref(?:erence)?|date|time|paid\s+using|powered\s+by)\b""").containsMatchIn(line) &&
                        !upiIdPattern.containsMatchIn(line) &&
                        !phonePattern.containsMatchIn(line) &&
                        !amountPattern.containsMatchIn(line) &&
                        !Regex("""(?i)^(?:cred|google\s*pay|phonepe|paytm|bhim|upi)$""").matches(line)
                }
        }
        val note = (labelledNote ?: unlabelledReceiptNote).orEmpty().take(240)
        val payee = payeePatterns.firstNotNullOfOrNull { pattern ->
            pattern.find(text)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
        }.orEmpty().take(100)
        val upiId = upiIdPattern.find(text)?.value.orEmpty()
        val payeeContact = phonePattern.find(text)?.value.orEmpty()
        val payeeName = (namedPayeePattern.find(text)?.groupValues?.getOrNull(1) ?: payee)
            .orEmpty()
            .replace(upiId, "")
            .replace(phonePattern, "")
            .trim(' ', '-', ':', '(', ')')
            .take(100)

        val category = if (note.isNotBlank()) {
            TransactionNoteCategorizer.categorize(note) ?: SmsCategories.OTHER
        } else {
            SmsCategorizer.categorize(
                SmsCategoryInput(
                    payee = payee,
                    body = text,
                    income = false
                )
            ).category
        }

        val date = isoDatePattern.find(text)?.groupValues?.getOrNull(1)?.let {
            runCatching { LocalDate.parse(it).toString() }.getOrNull()
        } ?: receiptDatePattern.find(text)?.groupValues?.getOrNull(1)?.let { value ->
            listOf("d MMM yyyy", "d MMMM yyyy").firstNotNullOfOrNull { pattern ->
                runCatching { LocalDate.parse(value, DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH)).toString() }.getOrNull()
            }
        } ?: "Today"
        val title = payee.takeIf { it.isNotBlank() }?.let { "UPI payment · $it" } ?: "UPI payment"
        val reference = referencePattern.find(text)?.groupValues?.getOrNull(1).orEmpty()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

        return Transaction(
            title = title,
            category = category,
            date = date,
            amount = amount,
            income = false,
            source = "Payment app share",
            notificationKey = "upi-share:$digest" + reference.takeIf { it.isNotBlank() }?.let { ":ref:$it" }.orEmpty(),
            captureStatus = "shared",
            paymentMethod = "UPI",
            notes = note.ifBlank { "Shared payment receipt; add a purpose note if needed." },
            categoryOrigin = CategoryOrigin.AUTO,
            payeeName = payeeName,
            payeeContact = payeeContact,
            payeeUpiId = upiId
        )
    }
}
