package seg3102.carhms.domain.member.valueobjects

import seg3102.carhms.domain.common.DomainException

data class Address(
    val street: String,
    val city: String = "Ottawa",
    val province: String = "ON",
    val postalCode: String = ""
) {
    init {
        if (street.isBlank()) {
            throw DomainException("L'adresse (rue) est obligatoire.")
        }
    }

    fun formatted(): String =
        listOf(street, city, province, postalCode).filter { it.isNotBlank() }.joinToString(", ")

    companion object {
        fun parse(raw: String): Address {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) {
                throw DomainException("L'adresse est obligatoire.")
            }
            val parts = trimmed.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            return when (parts.size) {
                1 -> Address(street = parts[0])
                2 -> Address(street = parts[0], city = parts[1])
                3 -> Address(street = parts[0], city = parts[1], province = parts[2])
                else -> Address(street = parts[0], city = parts[1], province = parts[2], postalCode = parts[3])
            }
        }
    }
}
