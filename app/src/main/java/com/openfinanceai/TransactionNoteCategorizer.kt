package com.openfinanceai

/**
 * Maps the user's payment-purpose note to a MoneyLog category.
 * Specific phrases are checked before broad phrases to avoid "food delivery" being
 * mistaken for generic dining or "travel fuel" being mistaken for a trip.
 */
internal object TransactionNoteCategorizer {
    private data class Rule(val category: String, val pattern: Regex)
    private fun rule(category: String, pattern: String) = Rule(category, Regex(pattern, RegexOption.IGNORE_CASE))

    private val rules = listOf(
        rule("Household", """\b(?:plywood|furniture|carpenter|woodwork|home\s+improvement|renovation|interior|paint|plumbing|hardware|house\s+repair)\b"""),
        rule(SmsCategories.FOOD_TAKEOUT, """\b(?:swiggy|zomato|food\s+delivery|takeaway|takeout|ordered\s+food)\b"""),
        rule(SmsCategories.FOOD_COFFEE, """\b(?:coffee|cafe|tea|starbucks)\b"""),
        rule(SmsCategories.FOOD_DINING_OUT, """\b(?:restaurant|dinner|lunch|breakfast|brunch|dining|eating\s+out)\b"""),
        rule(SmsCategories.FOOD, """\b(?:food|grocer(?:y|ies)|vegetables|fruits|milk|provisions|supermarket)\b"""),
        rule(SmsCategories.TRAVEL, """\b(?:travel|trip|hotel|flight|train\s+booking|bus\s+booking|vacation|tour)\b"""),
        rule(SmsCategories.TAXI, """\b(?:taxi|cab|ola|uber|rapido|auto\s+ride)\b"""),
        rule(SmsCategories.PUBLIC_TRANSIT, """\b(?:metro|bus\s+ticket|train\s+ticket|irctc)\b"""),
        rule(SmsCategories.FUEL, """\b(?:petrol|diesel|fuel|fuel\s+fill)\b"""),
        rule(SmsCategories.ELECTRICITY, """\b(?:electricity|power\s+bill|bescom)\b"""),
        rule(SmsCategories.WATER, """\b(?:water\s+bill|water\s+charge)\b"""),
        rule(SmsCategories.GAS, """\b(?:gas\s+bill|cylinder|lpg)\b"""),
        rule(SmsCategories.INTERNET, """\b(?:internet|broadband|wifi)\b"""),
        rule(SmsCategories.PHONE, """\b(?:mobile\s+recharge|phone\s+bill|mobile\s+bill)\b"""),
        rule(SmsCategories.HEALTHCARE, """\b(?:medicine|medical|pharmacy|hospital|doctor|clinic|health)\b"""),
        rule(SmsCategories.EDUCATION, """\b(?:school|college|tuition|course\s+fee|education|books)\b"""),
        rule(SmsCategories.INSURANCE, """\b(?:insurance|premium)\b"""),
        rule(SmsCategories.CREDIT_CARD_BILL, """\b(?:credit\s*card\s+bill|card\s+payment|card\s+dues)\b"""),
        rule(SmsCategories.SHOPPING, """\b(?:shopping|clothes|clothing|electronics|purchase|online\s+order)\b"""),
        rule(SmsCategories.LEISURE, """\b(?:movie|cinema|entertainment|game|concert|bookmyshow)\b"""),
        rule(SmsCategories.PERSON_TO_PERSON, """\b(?:sent\s+to\s+(?:my\s+)?(?:friend|family|brother|sister|anna|mama)|given\s+to\s+(?:my\s+)?(?:friend|family|brother|sister|anna|mama)|personal\s+transfer|(?:anna|mama|brother|sister|friend|family).{0,24}\bsent\b|\bsent\b.{0,24}(?:anna|mama|brother|sister|friend|family))\b"""),
        rule("Household", """\b(?:rent|house\s+rent|maintenance)\b""")
    )

    fun categorize(note: String): String? {
        val normalized = note.trim()
        if (normalized.isBlank()) return null
        return rules.firstOrNull { it.pattern.containsMatchIn(normalized) }?.category
    }
}
