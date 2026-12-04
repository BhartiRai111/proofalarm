package com.proofalarm.domain.model

object ProofMediaTypeResolver {
    const val PHOTO = "PHOTO"
    const val VIDEO = "VIDEO"
    const val CHECK_IN = "CHECK_IN"

    fun resolve(category: String, validationConfig: String): String = when {
        validationConfig.contains("\"media\":\"video\"") -> VIDEO
        validationConfig.contains("\"media\":\"photo\"") -> PHOTO
        category in setOf("Wake Up", "Drink Water", "Exercise") -> VIDEO
        category in setOf("Breakfast", "Lunch", "Dinner", "Gym", "Study") -> PHOTO
        else -> CHECK_IN
    }
}
