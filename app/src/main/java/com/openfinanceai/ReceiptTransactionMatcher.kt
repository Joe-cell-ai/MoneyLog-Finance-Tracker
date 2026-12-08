package com.openfinanceai

import java.text.Normalizer
import java.time.LocalDate
import java.util.Locale

/** Conservative matching and enrichment for a receipt arriving after its bank SMS. */
internal object ReceiptTransactionMatcher {
    fun findSmsMatch(candidate: Transaction, transactions: List<Transaction>): List<Int> {
        if (candidate.amount <= 0L || candidate.date == "Today") return emptyList()
        val receiptDate = normalizeDate(candidate.date) ?: return emptyList()
        val reference = Regex("""(?i):ref:([A-Z0-9]{8,})\b""").find(candidate.notificationKey)?.groupValues?.getOrNull(1).orEmpty()
        val recipient = normalize(candidate.payeeName)
        val upi = normalize(candidate.payeeUpiId)
        return transactions.mapIndexedNotNull { index, row ->
            if (!row.source.equals("SMS auto import", ignoreCase = true)) return@mapIndexedNotNull null
            if (row.income || row.amount != candidate.amount) return@mapIndexedNotNull null
            if (normalizeDate(row.date) != receiptDate) return@mapIndexedNotNull null
            if (reference.isNotBlank() && row.notes.contains(reference, ignoreCase = true)) return@mapIndexedNotNull index
            val existingPayee = normalize(row.title.removePrefix("To ").removePrefix("to "))
            val payeeAgrees = recipient.isBlank() || existingPayee.isBlank() ||
                existingPayee.contains(recipient) || recipient.contains(existingPayee)
            val upiAgrees = upi.isBlank() || row.payeeUpiId.isBlank() ||
                normalize(row.payeeUpiId) == upi
            if (payeeAgrees && upiAgrees) index else null
        }
    }

    fun enrich(existing: Transaction, receipt: Transaction): Transaction {
        val note = receipt.notes.takeIf {
            it.isNotBlank() && !it.startsWith("Shared payment receipt;", ignoreCase = true)
        } ?: existing.notes
        val suggestedCategory = receipt.category.takeIf {
            it.isNotBlank() && !it.equals(SmsCategories.OTHER, ignoreCase = true)
        }
        val category = if (existing.categoryOrigin == CategoryOrigin.MANUAL) existing.category
            else suggestedCategory ?: existing.category
        val recipient = receipt.payeeName.ifBlank { existing.payeeName }
        val title = if (recipient.isNotBlank()) "To $recipient" else existing.title
        return existing.copy(
            title = title,
            category = category,
            notes = note,
            paymentMethod = receipt.paymentMethod.ifBlank { existing.paymentMethod },
            captureStatus = "receipt-enriched",
            payeeName = recipient,
            payeeContact = receipt.payeeContact.ifBlank { existing.payeeContact },
            payeeUpiId = receipt.payeeUpiId.ifBlank { existing.payeeUpiId }
        )
    }

    private fun normalizeDate(value: String): LocalDate? =
        runCatching { LocalDate.parse(value.trim()) }.getOrNull()

    private fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFKC).trim()
            .replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)
}
