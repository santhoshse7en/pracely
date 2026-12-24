package com.pracely.domain.journey

/**
 * On-device catalog of Indian logistics facilities. Resolves scan location
 * strings ("Delhi Hub", "Chennai Airport", "Nagari") to approximate city
 * coordinates — facility centroids, not live courier GPS.
 *
 * Coordinates are public city/airport centroids; nothing personal leaves the device.
 */
object FacilityCatalog {

    data class Facility(
        val aliases: List<String>,
        val label: String,
        val point: GeoPoint,
    )

    private val facilities: List<Facility> = listOf(
        facility("Delhi Hub", 28.6139, 77.2090, "new delhi", "delhi hub", "delhi", "ncr"),
        facility("Mumbai", 19.0760, 72.8777, "mumbai", "mumbai hub", "bombay", "bom"),
        facility("Bengaluru", 12.9716, 77.5946, "bengaluru", "bangalore", "blr", "bengaluru hub"),
        facility("Chennai Airport", 12.9941, 80.1709, "chennai airport", "maa"),
        facility("Chennai", 13.0827, 80.2707, "chennai", "chennai hub", "madras"),
        facility("Hyderabad", 17.3850, 78.4867, "hyderabad", "hyderabad hub", "secunderabad"),
        facility("Kolkata", 22.5726, 88.3639, "kolkata", "kolkata hub", "calcutta"),
        facility("Pune", 18.5204, 73.8567, "pune", "pune hub"),
        facility("Ahmedabad", 23.0225, 72.5714, "ahmedabad", "amd"),
        facility("Jaipur", 26.9124, 75.7873, "jaipur"),
        facility("Lucknow", 26.8467, 80.9462, "lucknow"),
        facility("Chandigarh", 30.7333, 76.7794, "chandigarh"),
        facility("Kochi", 9.9312, 76.2673, "kochi", "cochin"),
        facility("Coimbatore", 11.0168, 76.9558, "coimbatore"),
        facility("Indore", 22.7196, 75.8577, "indore"),
        facility("Nagpur", 21.1458, 79.0882, "nagpur"),
        facility("Surat", 21.1702, 72.8311, "surat"),
        facility("Patna", 25.5941, 85.1376, "patna"),
        facility("Bhopal", 23.2599, 77.4126, "bhopal"),
        facility("Guwahati", 26.1445, 91.7362, "guwahati"),
        facility("Goa", 15.2993, 74.1240, "goa", "vasco"),
        facility("Tirupati", 13.6288, 79.4192, "tirupati", "tirupathi"),
        facility("Renigunta", 13.6513, 79.5122, "renigunta"),
        facility("Nagari", 13.3214, 79.5856, "nagari"),
        facility("Gurap", 23.0333, 88.1167, "gurap"),
        facility("Memari", 23.1760, 88.1060, "memari"),
        facility("Burdwan", 23.2324, 87.8615, "burdwan", "bardhaman", "burdwan transit hub"),
        facility("Gurgaon", 28.4595, 77.0266, "gurgaon", "gurugram"),
        facility("Noida", 28.5355, 77.3910, "noida"),
        facility("Ghaziabad", 28.6692, 77.4538, "ghaziabad"),
        facility("Faridabad", 28.4089, 77.3178, "faridabad"),
        facility("Thane", 19.2183, 72.9781, "thane"),
        facility("Nashik", 19.9975, 73.7898, "nashik", "nasik"),
        facility("Mysuru", 12.2958, 76.6394, "mysuru", "mysore"),
        facility("Madurai", 9.9252, 78.1198, "madurai"),
        facility("Visakhapatnam", 17.6868, 83.2185, "visakhapatnam", "vizag"),
        facility("Vijayawada", 16.5062, 80.6480, "vijayawada"),
        facility("Ranchi", 23.3441, 85.3096, "ranchi"),
        facility("Raipur", 21.2514, 81.6296, "raipur"),
        facility("Dehradun", 30.3165, 78.0322, "dehradun"),
        facility("Amritsar", 31.6340, 74.8723, "amritsar"),
        facility("Ludhiana", 30.9010, 75.8573, "ludhiana"),
        facility("Kanpur", 26.4499, 80.3319, "kanpur"),
        facility("Varanasi", 25.3176, 82.9739, "varanasi"),
        facility("Agra", 27.1767, 78.0081, "agra"),
        facility("Vadodara", 22.3072, 73.1812, "vadodara", "baroda"),
        facility("Rajkot", 22.3039, 70.8022, "rajkot"),
        facility("Hubli", 15.3647, 75.1240, "hubli", "hubballi"),
        facility("Mangaluru", 12.9141, 74.8560, "mangaluru", "mangalore"),
        facility("Trivandrum", 8.5241, 76.9366, "trivandrum", "thiruvananthapuram"),
        facility("Calicut", 11.2588, 75.7804, "calicut", "kozhikode"),
        facility("Aurangabad", 19.8762, 75.3433, "aurangabad", "chhatrapati sambhajinagar"),
        facility("Jodhpur", 26.2389, 73.0243, "jodhpur"),
        facility("Udaipur", 24.5854, 73.7125, "udaipur"),
        facility("Shimla", 31.1048, 77.1734, "shimla"),
        facility("Srinagar", 34.0837, 74.7973, "srinagar"),
        facility("Jammu", 32.7266, 74.8570, "jammu"),
        facility("Kona", 22.5600, 88.2200, "kona", "kona warehouse"),
        facility("Laxman Nagar", 22.5800, 88.3500, "laxman nagar", "laxman nagar hub"),
        facility("Vista", 19.1200, 72.8500, "vista", "vista s/c"),
    )

    fun resolve(rawLocation: String): GeoPoint? {
        val key = normalize(rawLocation)
        if (key.isEmpty()) return null
        // Longest alias match wins ("chennai airport" before "chennai").
        return facilities
            .flatMap { facility -> facility.aliases.map { alias -> alias to facility } }
            .filter { (alias, _) -> key == alias || key.contains(alias) || alias.contains(key) }
            .maxByOrNull { (alias, _) -> alias.length }
            ?.second
            ?.point
    }

    fun displayLabel(rawLocation: String): String {
        val key = normalize(rawLocation)
        val match = facilities
            .flatMap { facility -> facility.aliases.map { alias -> alias to facility } }
            .filter { (alias, _) -> key == alias || key.contains(alias) }
            .maxByOrNull { (alias, _) -> alias.length }
            ?.second
        return match?.label ?: tidy(rawLocation)
    }

    private fun tidy(raw: String): String =
        raw.replace(Regex("""\s+(hub|s/c|sc|warehouse|transit|airport)$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { raw.trim() }

    private fun normalize(raw: String): String =
        raw.lowercase()
            .replace(Regex("""[^a-z0-9\s/]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

    private fun facility(
        label: String,
        lat: Double,
        lng: Double,
        vararg aliases: String,
    ): Facility = Facility(
        aliases = (listOf(label.lowercase()) + aliases).distinct(),
        label = label,
        point = GeoPoint(lat, lng),
    )
}
