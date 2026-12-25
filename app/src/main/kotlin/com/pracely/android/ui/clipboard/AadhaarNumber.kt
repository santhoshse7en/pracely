package com.pracely.android.ui.clipboard

/**
 * Spots a government ID number (Aadhaar), which has the same 12 digits as some tracking numbers.
 * Its last digit is a Verhoeff checksum, which one in ten other 12-digit numbers passes by chance.
 */
internal object AadhaarNumber {

    private val SHAPE = Regex("^[2-9]\\d{11}$")

    private val MULTIPLICATION = table(
        "0123456789",
        "1234067895",
        "2340178956",
        "3401289567",
        "4012395678",
        "5987604321",
        "6598710432",
        "7659821043",
        "8765932104",
        "9876543210",
    )

    private val PERMUTATION = table(
        "0123456789",
        "1576283094",
        "5803796142",
        "8916043527",
        "9453126870",
        "4286573901",
        "2793806415",
        "7046913258",
    )

    fun matches(value: String): Boolean = value.matches(SHAPE) && hasValidChecksum(value)

    private fun hasValidChecksum(digits: String): Boolean =
        digits.reversed().foldIndexed(0) { index, checksum, digit ->
            MULTIPLICATION[checksum][PERMUTATION[index % PERMUTATION.size][digit.digitToInt()]]
        } == 0

    private fun table(vararg rows: String): List<List<Int>> = rows.map { row -> row.map(Char::digitToInt) }
}
