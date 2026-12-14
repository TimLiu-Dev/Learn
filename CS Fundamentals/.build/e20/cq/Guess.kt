fun main() {
    // 10,000 members; city = id % 100, and each city lies in ONE country: country = city % 10
    val members = (0 until 10_000).map { id -> val city = id % 100; city to city % 10 }
    val vCity = members.map { it.first }.distinct().size        // 100
    val vCountry = members.map { it.second }.distinct().size    // 10
    val estimate = members.size / vCity / vCountry              // independence: multiply selectivities
    val actual = members.count { (city, country) -> city == 7 && country == 7 }
    println("estimate $estimate, actual $actual")
}
