package com.openfinanceai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptTransactionMatcherTest {
    private fun sms(title: String = "To Vijay Kumar") = Transaction(
        title = title, category = SmsCategories.PERSON_TO_PERSON, date = "2026-12-07",
        amount = 10000L, income = false, source = "SMS auto import",
        notificationKey = "sms-import:test:123:456", notes = "Imported from SMS",
        categoryOrigin = CategoryOrigin.AUTO
    )

    private fun receipt() = Transaction(
        title = "UPI payment · Vijay Kumar", category = SmsCategories.TRAVEL, date = "2026-12-07",
        amount = 10000L, income = false, source = "Payment app share",
        notificationKey = "upi-share:test", paymentMethod = "UPI",
        notes = "travel hotel booking", payeeName = "Vijay Kumar", payeeUpiId = "vijay@oksbi"
    )

    @Test fun matchesSameAmountDateAndRecipient() {
        assertEquals(listOf(0), ReceiptTransactionMatcher.findSmsMatch(receipt(), listOf(sms())))
    }

    @Test fun exactUpiReferenceCanMatchEvenWhenRecipientTextDiffers() {
        val receiptWithReference = receipt().copy(notificationKey = "upi-share:digest:ref:670721619598")
        val smsWithReference = sms("Bank SMS transaction").copy(notes = "Imported from SMS. UPI reference: 670721619598.")
        assertEquals(listOf(0), ReceiptTransactionMatcher.findSmsMatch(receiptWithReference, listOf(smsWithReference)))
    }

    @Test fun doesNotMatchDifferentDateOrAmount() {
        assertTrue(ReceiptTransactionMatcher.findSmsMatch(receipt(), listOf(sms().copy(date = "2026-12-06"))).isEmpty())
        assertTrue(ReceiptTransactionMatcher.findSmsMatch(receipt(), listOf(sms().copy(amount = 9999L))).isEmpty())
    }

    @Test fun manualCategoryIsNotOverwritten() {
        val result = ReceiptTransactionMatcher.enrich(sms().copy(category = "Shopping", categoryOrigin = CategoryOrigin.MANUAL), receipt())
        assertEquals("Shopping", result.category)
        assertEquals("travel hotel booking", result.notes)
        assertEquals("receipt-enriched", result.captureStatus)
    }
}
