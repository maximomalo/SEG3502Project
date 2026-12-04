package domain.trails

data class PointDepart(
    val nom: String,
    val latitude: Double,
    val longitude: Double
) {
    init {
        require(nom.isNotBlank()) {
            "Le nom du point de départ est obligatoire."
        }
        require(latitude.isFinite() && latitude in -90.0..90.0) {
            "Latitude invalide."
        }
        require(longitude.isFinite() && longitude in -180.0..180.0) {
            "Longitude invalide."
        }
    }
}
