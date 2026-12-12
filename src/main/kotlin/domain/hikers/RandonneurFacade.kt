package domain.hikers

import application.services.EventPublisher
import domain.authentication.AuthFacade
import java.util.UUID

class RandonneurFacade(
    private val repository: RandonneurRepository,
    private val invitations: InvitationRepository,
    private val factory: RandonneurFactory,
    private val authFacade: AuthFacade,
    private val eventPublisher: EventPublisher,
    private val clock: java.time.Clock = java.time.Clock.system(java.time.ZoneId.of("America/Toronto"))
) {
    fun enregistrer(
        donnees: InscriptionCompte,
        motDePasse: String
    ): UUID {
        val invitation = requireNotNull(
            invitations.findByCode(donnees.codeInvitation)
        ) {
            "Code d'invitation invalide."
        }

        require(!invitation.utilise) {
            "Code d'invitation déjà utilisé."
        }

        require(repository.findByCourriel(donnees.courriel) == null) {
            "Un randonneur utilise déjà ce courriel."
        }

        require(motDePasse.isNotBlank()) {
            "Le mot de passe est obligatoire."
        }

        val randonneur = factory.create(donnees)

        check(randonneur.adhesion == StatutAdhesion.ACTIVE) {
            "Le nouveau randonneur doit avoir une adhésion active."
        }

        authFacade.creerCompte(
            randonneurId = randonneur.id,
            courriel = randonneur.courriel.valeur,
            motDePasse = motDePasse
        )

        repository.save(randonneur)

        invitation.marquerUtilise()
        invitations.save(invitation)

        eventPublisher.publish(RandonneurCree(randonneur.id))
        eventPublisher.publish(
            CodeInvitationUtilise(
                code = invitation.code,
                randonneurId = randonneur.id
            )
        )

        return randonneur.id
    }

    fun obtenirPourModification(
        actorId: UUID,
        id: UUID
    ): Randonneur {
        authFacade.verifierModificationProfil(actorId, id)

        return requireNotNull(repository.findById(id)) {
            "Randonneur introuvable."
        }
    }

    fun modifier(
        actorId: UUID,
        id: UUID,
        changements: ProfilModifie
    ) {
        authFacade.verifierModificationProfil(actorId, id)

        val randonneur = requireNotNull(repository.findById(id)) {
            "Randonneur introuvable."
        }

        require(changements.nom.isNotBlank()) {
            "Le nom est obligatoire."
        }

        val autreRandonneur = repository.findByCourriel(
            changements.courriel
        )

        require(
            autreRandonneur == null || autreRandonneur.id == id
        ) {
            "Un randonneur utilise déjà ce courriel."
        }

        authFacade.mettreAJourCourriel(
            actorId,
            id,
            changements.courriel.valeur
        )

        randonneur.mettreAJourProfil(changements)
        repository.save(randonneur)
        eventPublisher.publish(ProfilRandonneurModifie(id))
    }

    fun changerAdhesion(
        actorId: UUID,
        id: UUID,
        statut: StatutAdhesion
    ) {
        authFacade.verifierAdministrateur(actorId)

        val randonneur = requireNotNull(repository.findById(id)) {
            "Randonneur introuvable."
        }

        val ancienStatut = randonneur.adhesion

        if (ancienStatut == statut) {
            return
        }

        randonneur.changerAdhesion(statut)
        repository.save(randonneur)

        eventPublisher.publish(
            AdhesionModifiee(id, ancienStatut, statut)
        )
    }

    fun ajouterCertification(
        actorId: UUID,
        id: UUID,
        certification: Certification
    ) {
        authFacade.verifierAdministrateur(actorId)

        val randonneur = requireNotNull(repository.findById(id)) {
            "Randonneur introuvable."
        }

        require(
            randonneur.certifications.none {
                it.id == certification.id ||
                    it.numero == certification.numero
            }
        ) {
            "Cette certification est déjà enregistrée."
        }

        if (certification.valideAu(java.time.LocalDate.now(clock))) {
            authFacade.attribuerRoleOrganisateur(actorId, id)
        }

        randonneur.ajouterCertification(certification)
        repository.save(randonneur)

        eventPublisher.publish(
            CertificationAjoutee(id, certification.id)
        )
    }

    fun verifierCertification(
        organisateurId: UUID,
        date: java.time.LocalDate,
        difficulte: Int
    ): Boolean {
        require(difficulte in 1..4) {
            "La difficulté doit être comprise entre 1 et 4."
        }

        if (!authFacade.estOrganisateur(organisateurId)) {
            return false
        }

        val organisateur = repository.findById(organisateurId)
            ?: return false

        if (organisateur.adhesion != StatutAdhesion.ACTIVE) return false

        return organisateur.certifications.any { certification ->
            val niveau = when (certification.niveauOrganisateur) {
                NiveauHabilete.DEBUTANT -> 1
                NiveauHabilete.INTERMEDIAIRE -> 2
                NiveauHabilete.AVANCE -> 3
                NiveauHabilete.EXPERT -> 4
            }

            certification.valideAu(date) && niveau >= difficulte
        }
    }

    fun estAdmissible(id: UUID, difficulte: Int): Boolean {
        require(difficulte in 1..4) {
            "La difficulté doit être comprise entre 1 et 4."
        }

        val randonneur = repository.findById(id) ?: return false

        if (randonneur.adhesion != StatutAdhesion.ACTIVE) {
            return false
        }

        val rangNiveau = when (randonneur.niveau) {
            NiveauHabilete.DEBUTANT -> 1
            NiveauHabilete.INTERMEDIAIRE -> 2
            NiveauHabilete.AVANCE -> 3
            NiveauHabilete.EXPERT -> 4
        }

        return difficulte <= rangNiveau + 1
    }

    fun niveauDe(id: UUID): NiveauHabilete? {
        return repository.findById(id)?.niveau
    }

    fun nomDe(id: UUID): String? {
        return repository.findById(id)?.nom
    }
}