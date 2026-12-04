package domain.hikers

import java.time.LocalDate
import java.util.UUID

class Randonneur(
    val id: UUID,
    courrielInitial: Courriel,
    nomInitial: String,
    val dateNaissance: LocalDate,
    niveauInitial: NiveauHabilete,
    adhesionInitiale: StatutAdhesion,
    contactUrgenceInitial: ContactUrgence,
    val decharge: Decharge
) {
    var courriel: Courriel = courrielInitial
        private set

    var nom: String = nomInitial
        private set

    var niveau: NiveauHabilete = niveauInitial
        private set

    var adhesion: StatutAdhesion = adhesionInitiale
        private set

    var contactUrgence: ContactUrgence = contactUrgenceInitial
        private set

    private val certificationsInternes = mutableListOf<Certification>()

    val certifications: List<Certification>
        get() = certificationsInternes.toList()

    init {
        require(nomInitial.isNotBlank()) {
            "Le nom du randonneur est obligatoire."
        }

        val dateAcceptation = decharge.dateAcceptation.toLocalDate()

        require(!dateNaissance.isAfter(dateAcceptation)) {
            "La naissance ne peut pas être postérieure à la décharge."
        }

        if (dateNaissance.plusYears(18).isAfter(dateAcceptation)) {
            require(!decharge.nomTuteur.isNullOrBlank()) {
                "Le nom du tuteur est obligatoire pour un mineur."
            }
        }
    }

    fun mettreAJourProfil(changements: ProfilModifie) {
        require(changements.nom.isNotBlank()) {
            "Le nom du randonneur est obligatoire."
        }

        nom = changements.nom
        courriel = changements.courriel
        niveau = changements.niveau
        contactUrgence = changements.contactUrgence
    }

    fun changerAdhesion(statut: StatutAdhesion) {
        adhesion = statut
    }

    fun ajouterCertification(certification: Certification) {
        require(
            certificationsInternes.none {
                it.id == certification.id ||
                    it.numero == certification.numero
            }
        ) {
            "Cette certification est déjà enregistrée."
        }

        certificationsInternes.add(certification)
    }
}
