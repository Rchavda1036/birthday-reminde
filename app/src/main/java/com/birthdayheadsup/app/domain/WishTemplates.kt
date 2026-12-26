package com.birthdayheadsup.app.domain

import com.birthdayheadsup.app.data.model.EventType

object WishTemplates {
    fun birthdayTemplates(name: String, turningAge: Int?): List<String> {
        val firstName = name.trim().substringBefore(" ").ifEmpty { name }
        val ageLine = if (turningAge != null) " Happy ${DateCalculator.ordinal(turningAge)} birthday!" else ""
        return listOf(
            "Happy Birthday, $firstName! 🎉 Wishing you a joyful year ahead filled with good health, laughter, and everything you love.$ageLine",
            "Warmest birthday wishes to you, $firstName! 🎂 May today be as wonderful as you are and the coming year bring endless happiness.",
            "Hey $firstName, happy birthday! 🥳 Hope you celebrate big today — cheers to another amazing year!",
            "Thinking of you on your special day, $firstName! Wishing you peace, success, and unforgettable memories this year. ✨"
        )
    }

    fun anniversaryTemplates(name: String, years: Int?): List<String> {
        val label = if (years != null) " ${DateCalculator.ordinal(years)}" else ""
        return listOf(
            "Happy$label Anniversary, $name! 💐 Wishing you both continued love, laughter, and many more wonderful years together.",
            "Cheers to another year of love and togetherness, $name! 🥂 Happy$label Anniversary!",
            "Wishing $name a truly special$label anniversary filled with sweet memories and joy ahead. ✨"
        )
    }

    fun defaultWish(name: String, eventType: EventType, customMessage: String, years: Int? = null): String {
        val custom = customMessage.trim()
        if (custom.isNotEmpty()) return custom
        return when (eventType) {
            EventType.BIRTHDAY -> birthdayTemplates(name, years).first()
            EventType.ANNIVERSARY -> anniversaryTemplates(name, years).first()
        }
    }

    fun templatesFor(name: String, eventType: EventType, years: Int?): List<String> = when (eventType) {
        EventType.BIRTHDAY -> birthdayTemplates(name, years)
        EventType.ANNIVERSARY -> anniversaryTemplates(name, years)
    }
}
