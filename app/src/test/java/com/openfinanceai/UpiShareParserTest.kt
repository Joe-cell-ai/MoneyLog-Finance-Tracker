package com.openfinanceai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class UpiShareParserTest {
    @Test
    fun readsAmountRecipientAndNoteFromSharedUpiReceipt() {
        val transaction = UpiShareParser.parse(
            """
            Google Pay
            Paid to Venkatarami Reddy
            ₹5,000.00
            Note: Bedroom plywood
            """.trimIndent()
        )
        assertNotNull(transaction)
        assertEquals(5000L, transaction!!.amount)
        assertEquals("UPI payment · Venkatarami Reddy", transaction.title)
        assertEquals("Bedroom plywood", transaction.notes)
        assertEquals("Household", transaction.category)
        assertEquals("UPI", transaction.paymentMethod)
    }

    @Test
    fun capturesPayeeNamePhoneAndUpiIdWhenSharedReceiptContainsThem() {
        val transaction = UpiShareParser.parse(
            """
            Google Pay
            Paid to: Venkatarami Reddy
            UPI ID: kvrr78-2@oksbi
            Mobile: 9876543210
            ₹5,000.00
            Note: Bedroom plywood
            """.trimIndent()
        )
        assertNotNull(transaction)
        assertEquals("Venkatarami Reddy", transaction!!.payeeName)
        assertEquals("9876543210", transaction.payeeContact)
        assertEquals("kvrr78-2@oksbi", transaction.payeeUpiId)
    }

    @Test
    fun notePurposeWinsOverPersonToPersonRecipient() {
        val transaction = UpiShareParser.parse(
            "Paid to Ravi Kumar\n₹1,500\nAdd note: Electricity bill"
        )
        assertNotNull(transaction)
        assertEquals(SmsCategories.ELECTRICITY, transaction!!.category)
    }

    @Test
    fun unclearNoteDoesNotFallBackToPersonToPerson() {
        val transaction = UpiShareParser.parse(
            "Paid to Ravi Kumar\n₹250\nNote: Thanks"
        )
        assertNotNull(transaction)
        assertEquals(SmsCategories.OTHER, transaction!!.category)
    }

    @Test
    fun withoutNoteExistingPayeeCategorizerCanStillSuggestPersonToPerson() {
        val transaction = UpiShareParser.parse("UPI payment\nPaid to Ravi Kumar\n₹250")
        assertNotNull(transaction)
        assertEquals(SmsCategories.PERSON_TO_PERSON, transaction!!.category)
    }

    @Test
    fun rejectsTextWithoutPositiveCurrencyAmount() {
        assertNull(UpiShareParser.parse("Paid to Ravi Kumar\nNote: Birthday gift"))
        assertNull(UpiShareParser.parse("Paid ₹0\nNote: Test"))
    }
}
