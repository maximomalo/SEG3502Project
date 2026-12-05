package domain.hikes

interface RandonneeFactory {
    fun create(donnees: DonneesRandonnee): Randonnee
}
