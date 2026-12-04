package domain.hikers

interface RandonneurFactory {
    fun create(donnees: InscriptionCompte): Randonneur
}
