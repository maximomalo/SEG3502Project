package domain.hikes

import application.services.EventPublisher
import java.time.Clock
import java.time.Instant
import java.util.UUID

class RandonneeFacade(
    private val repository: RandonneeRepository,
    private val eventPublisher: EventPublisher,
    private val clock: Clock = Clock.systemUTC(),
    private val factory: RandonneeFactory? = null,
    private val randonneurs: domain.hikers.RandonneurFacade? = null,
    private val sentiers: domain.trails.SentierFacade? = null,
    private val auth: domain.authentication.AuthFacade? = null,
    private val annulerInscriptions: ((UUID) -> List<domain.registrations.Inscription>)? = null,
    private val notifications: domain.notifications.NotificationFacade? = null,
    private val inscriptionsLecture: domain.registrations.InscriptionRepository? = null
) {
    fun creer(donnees: DonneesRandonnee): UUID {
        val fabrique = checkNotNull(factory) {
            "La fabrique de randonnées doit être configurée."
        }
        val facadeRandonneurs = checkNotNull(randonneurs) {
            "La façade des randonneurs doit être configurée."
        }
        val facadeSentiers = checkNotNull(sentiers) {
            "La façade des sentiers doit être configurée."
        }

        val maintenant = java.time.ZonedDateTime.now(clock)
        val debut = donnees.dateDebut.withZoneSameInstant(
            java.time.ZoneId.of("America/Toronto")
        )

        require(donnees.titre.isNotBlank()) {
            "Le titre est obligatoire."
        }
        require(donnees.description.isNotBlank()) {
            "La description est obligatoire."
        }
        require(donnees.capacite > 0) {
            "La capacité doit être positive."
        }
        require(donnees.duree > 0) {
            "La durée doit être positive."
        }
        require(debut.isAfter(maintenant)) {
            "La randonnée doit commencer dans le futur."
        }
        require(!donnees.dateLimite.isBefore(maintenant)) {
            "La date limite ne peut pas être passée."
        }
        require(!donnees.dateLimite.isAfter(debut)) {
            "La date limite ne peut pas dépasser le début."
        }
        require(!donnees.dateLimite.isBefore(debut.minusDays(14))) {
            "La date limite ne peut pas précéder le début de plus de 14 jours."
        }

        require(
            facadeSentiers.verifierOuverture(
                donnees.sentierId,
                debut.toLocalDate()
            )
        ) {
            "Le sentier est indisponible ou interdit à la randonnée."
        }

        val sentier = requireNotNull(
            facadeSentiers.obtenirSentier(donnees.sentierId)
        ) {
            "Informations du sentier introuvables."
        }

        require(
            facadeRandonneurs.verifierCertification(
                donnees.organisateurId,
                debut.toLocalDate(),
                sentier.difficulte.rang
            )
        ) {
            "Organisateur non approuvé ou certification insuffisante ou invalide."
        }

        val randonnee = fabrique.create(donnees)
        randonnee.enregistrerCreation()
        repository.save(randonnee)

        eventPublisher.publish(
            RandonneeCreee(randonnee.id, randonnee.organisateurId)
        )
        publierChangement(randonnee)

        return randonnee.id
    }

    fun annuler(
        randonneeId: UUID,
        motif: String,
        auteurId: UUID
    ) {
        val autorisation = checkNotNull(auth) {
            "La façade d'authentification doit être configurée."
        }

        val annulerParticipants = checkNotNull(annulerInscriptions) {
            "L'annulation des inscriptions doit être configurée."
        }

        val facadeNotifications = checkNotNull(notifications) {
            "La façade des notifications doit être configurée."
        }

        val randonnee = obtenir(randonneeId)

        autorisation.verifierAnnulationRandonnee(
            actorId = auteurId,
            organisateurId = randonnee.organisateurId
        )

        require(motif.isNotBlank()) {
            "Le motif d'annulation est obligatoire."
        }

        require(randonnee.statut != StatutRandonnee.ANNULEE) {
            "La randonnée est déjà annulée."
        }

        require(
            Instant.now(clock).isBefore(randonnee.dateDebut.toInstant())
        ) {
            "La randonnée a déjà commencé."
        }

        val motifNettoye = motif.trim()

        randonnee.annuler(motifNettoye, auteurId)
        repository.save(randonnee)

        eventPublisher.publish(
            RandonneeAnnulee(
                randonneeId = randonnee.id,
                auteurId = auteurId,
                motif = motifNettoye
            )
        )

        publierChangement(randonnee)

        val participants = annulerParticipants(randonneeId)

        facadeNotifications.notifierAnnulation(
            participants,
            motifNettoye
        )
    }

    fun obtenir(id: UUID): Randonnee {
        return requireNotNull(repository.findById(id)) {
            "Randonnée introuvable : $id"
        }
    }

    fun fermer(id: UUID) {
        val randonnee = obtenir(id)

        if (Instant.now(clock).isBefore(randonnee.dateLimite.toInstant())) {
            return
        }

        if (randonnee.statut != StatutRandonnee.OUVERTE &&
            randonnee.statut != StatutRandonnee.COMPLETE
        ) {
            return
        }

        randonnee.fermer()
        repository.save(randonnee)

        eventPublisher.publish(RandonneeFermee(randonnee.id))
        publierChangement(randonnee)
    }

    fun verifierAvantDateLimite(id: UUID) {
        val randonnee = obtenir(id)

        require(
            randonnee.statut == StatutRandonnee.OUVERTE ||
                randonnee.statut == StatutRandonnee.COMPLETE
        ) {
            "La randonnée n'autorise plus cette opération."
        }

        require(
            Instant.now(clock).isBefore(randonnee.dateLimite.toInstant())
        ) {
            "La date limite est atteinte."
        }
    }

    fun marquerOuverte(id: UUID) {
        val randonnee = obtenir(id)

        verifierAvantDateLimite(id)

        if (randonnee.statut == StatutRandonnee.OUVERTE) {
            return
        }

        randonnee.marquerOuverte()
        repository.save(randonnee)
        publierChangement(randonnee)
    }

    fun marquerComplete(id: UUID) {
        val randonnee = obtenir(id)

        if (randonnee.statut == StatutRandonnee.COMPLETE) {
            return
        }

        randonnee.marquerComplete()
        repository.save(randonnee)
        publierChangement(randonnee)
    }

    private fun publierChangement(randonnee: Randonnee) {
        eventPublisher.publish(
            StatutRandonneeChange(
                changement = randonnee.changementsStatut.last(),
                randonneeId = randonnee.id
            )
        )
    }

    fun rechercher(criteres: CriteresRecherche): List<FicheRandonnee> {
        val niveauRecherche = if (criteres.correspondreAuNiveau) {
            val membreId = requireNotNull(criteres.randonneurId) {
                "Un randonneur doit être identifié pour filtrer par niveau."
            }

            val facade = checkNotNull(randonneurs) {
                "La façade des randonneurs doit être configurée."
            }

            val niveau = requireNotNull(facade.niveauDe(membreId)) {
                "Randonneur introuvable."
            }

            niveau.ordinal + 1
        } else {
            null
        }

        return repository.findVisibles(criteres)
            .map { construireFiche(it) }
            .filter { fiche ->
                (criteres.difficulte == null ||
                    fiche.difficulte == criteres.difficulte) &&
                    (niveauRecherche == null ||
                        fiche.difficulte.rang == niveauRecherche)
            }
            .sortedBy { it.dateDebut.toInstant() }
    }

    fun consulter(id: UUID): FicheRandonnee {
        val randonnee = obtenir(id)

        require(
            randonnee.statut == StatutRandonnee.OUVERTE ||
                randonnee.statut == StatutRandonnee.COMPLETE
        ) {
            "Cette randonnée n'est pas disponible dans la liste publique."
        }

        return construireFiche(randonnee)
    }

    private fun construireFiche(randonnee: Randonnee): FicheRandonnee {
        val facadeSentiers = checkNotNull(sentiers) {
            "La façade des sentiers doit être configurée."
        }

        val depotInscriptions = checkNotNull(inscriptionsLecture) {
            "Le dépôt des inscriptions doit être configuré."
        }

        val facadeRandonneurs = checkNotNull(randonneurs) {
            "La façade des randonneurs doit être configurée."
        }

        val sentier = requireNotNull(
            facadeSentiers.obtenirSentier(randonnee.sentierId)
        ) {
            "Sentier introuvable."
        }

        return FicheRandonnee(
            id = randonnee.id,
            titre = randonnee.titre,
            description = randonnee.description,
            dateDebut = randonnee.dateDebut,
            dateLimite = randonnee.dateLimite,
            duree = randonnee.duree,
            capacite = randonnee.capacite,
            statut = randonnee.statut,
            sentierId = sentier.id,
            nomSentier = sentier.nom,
            difficulte = sentier.difficulte,
            organisateurId = randonnee.organisateurId,
            nomOrganisateur = facadeRandonneurs.nomDe(
                randonnee.organisateurId
            ),
            placesDisponibles = (
                randonnee.capacite -
                    depotInscriptions.countConfirmed(randonnee.id)
                ).coerceAtLeast(0),
            pointDepart = sentier.pointDepart
        )
    }

    fun trouverRandonneesDemain(
        dateExecution: java.time.LocalDate
    ): List<Randonnee> {
        return repository.findForTomorrow(dateExecution).filter {
            it.statut != StatutRandonnee.ANNULEE
        }
    }
}