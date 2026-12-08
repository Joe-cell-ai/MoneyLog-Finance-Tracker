package com.openfinanceai

import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionNoteCategorizerTest {
    @Test fun foodNotesAreCategorized() {
        assertEquals(SmsCategories.FOOD_DINING_OUT, TransactionNoteCategorizer.categorize("Had dinner at restaurant"))
        assertEquals(SmsCategories.FOOD_TAKEOUT, TransactionNoteCategorizer.categorize("food delivery"))
        assertEquals(SmsCategories.FOOD, TransactionNoteCategorizer.categorize("Bought vegetables and milk"))
    }

    @Test fun travelAndTransportNotesAreCategorized() {
        assertEquals(SmsCategories.TRAVEL, TransactionNoteCategorizer.categorize("family trip hotel booking"))
        assertEquals(SmsCategories.TAXI, TransactionNoteCategorizer.categorize("Uber cab"))
        assertEquals(SmsCategories.FUEL, TransactionNoteCategorizer.categorize("petrol"))
    }

    @Test fun personalTransferNoteIsCategorized() {
        assertEquals(SmsCategories.PERSON_TO_PERSON, TransactionNoteCategorizer.categorize("remaining 10k anna sent chesthunadu mama"))
    }

    @Test fun unrelatedNoteDoesNotGuess() {
        assertEquals(null, TransactionNoteCategorizer.categorize("please check this later"))
    }
}
