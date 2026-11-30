package com.openfinanceai

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class SmsPartyEnrichmentTest {
    private fun row(income: Boolean = false) = JSONObject()
        .put("title", "Bank SMS transaction")
        .put("category", if (income) "Other income" else "Other")
        .put("income", income)
        .put("categoryOrigin", CategoryOrigin.AUTO)

    @Test fun extractsGoogleBeneficiaryFromIciciDebitWithoutCallingItIncome() {
        val value = row()
        SmsPartyEnrichment.enrichNew(
            value,
            "ICICI Bank Acct XX450 debited for Rs 99.00 on 27-Nov-26; Google Asia Pac credited. UPI:669773068996. Call 18002662 for dispute."
        )
        assertEquals("Google", value.getString("title"))
        assertEquals(false, value.getBoolean("income"))
    }

    @Test fun extractsCredClubBeneficiaryFromIciciDebit() {
        val value = row()
        SmsPartyEnrichment.enrichNew(
            value,
            "ICICI Bank Acct XX450 debited for Rs 6991.48 on 30-Nov-26; CRED Club credited. UPI:670019305001."
        )
        assertEquals("CRED Club", value.getString("title"))
    }

    @Test fun extractsPersonBeneficiaryFromIciciDebit() {
        val value = row()
        SmsPartyEnrichment.enrichNew(
            value,
            "ICICI Bank Acct XX450 debited for Rs 10000.00 on 30-Nov-26; VENKATA NAGAMAL credited. UPI:633465440394."
        )
        assertEquals("VENKATA NAGAMAL", value.getString("title"))
    }

    @Test fun recognizesExplicitSalaryCreditAndIgnoresAvailableBalance() {
        val value = row(income = true)
        SmsPartyEnrichment.enrichNew(
            value,
            "ICICI Bank Acc XX450 is credited with salary of Rs. 61,707.00 on 30-Nov-26. Info: NEFT-HDFCH01433. The Avl Bal Rs. 61,727.04."
        )
        assertEquals("Salary", value.getString("title"))
        assertEquals("Salary", value.getString("category"))
        assertEquals(true, value.getBoolean("income"))
    }

    @Test fun canonicalizesSupportedMerchantAliases() {
        val cases = listOf(
            "To Kotak Bank A/c X6050 to MyJio" to "MyJio",
            "UPI payment to APSRTC" to "APSRTC",
            "UPI payment to TSRTC" to "TSRTC"
        )
        cases.forEach { (sms, expected) ->
            val value = row()
            SmsPartyEnrichment.enrichNew(value, sms)
            assertEquals(expected, value.getString("title"))
        }
    }
}
