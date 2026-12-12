CREATE TABLE sentiers (
    id UUID PRIMARY KEY,
    identifiant_ccn VARCHAR(100) NOT NULL UNIQUE,
    nom VARCHAR(250) NOT NULL,
    difficulte VARCHAR(30) NOT NULL
        CHECK (difficulte IN (
            'FACILE', 'MODERE', 'DIFFICILE', 'TRES_DIFFICILE'
        )),
    randonnee_permise BOOLEAN NOT NULL,
    derniere_actualisation TIMESTAMPTZ NOT NULL,
    point_nom VARCHAR(250) NOT NULL,
    point_latitude DOUBLE PRECISION NOT NULL
        CHECK (point_latitude BETWEEN -90 AND 90),
    point_longitude DOUBLE PRECISION NOT NULL
        CHECK (point_longitude BETWEEN -180 AND 180)
);

CREATE TABLE sentier_saisons (
    sentier_id UUID NOT NULL REFERENCES sentiers(id),
    saison VARCHAR(20) NOT NULL
        CHECK (saison IN ('PRINTEMPS', 'ETE', 'AUTOMNE', 'HIVER')),
    PRIMARY KEY (sentier_id, saison)
);

CREATE TABLE sentier_periodes (
    sentier_id UUID NOT NULL REFERENCES sentiers(id),
    debut DATE NOT NULL,
    fin DATE NOT NULL,
    CHECK (fin >= debut),
    PRIMARY KEY (sentier_id, debut, fin)
);

CREATE TABLE randonnees (
    id UUID PRIMARY KEY,
    titre VARCHAR(250) NOT NULL,
    description TEXT NOT NULL,
    sentier_id UUID NOT NULL REFERENCES sentiers(id),
    organisateur_id UUID NOT NULL REFERENCES randonneurs(id),
    date_debut TIMESTAMPTZ NOT NULL,
    duree INTEGER NOT NULL CHECK (duree > 0),
    capacite INTEGER NOT NULL CHECK (capacite > 0),
    date_limite TIMESTAMPTZ NOT NULL,
    statut VARCHAR(20) NOT NULL
        CHECK (statut IN ('OUVERTE', 'COMPLETE', 'FERMEE', 'ANNULEE')),
    CHECK (date_limite <= date_debut)
);

CREATE INDEX idx_randonnees_date_debut
    ON randonnees(date_debut);

CREATE INDEX idx_randonnees_sentier
    ON randonnees(sentier_id);

CREATE TABLE randonnee_changements (
    id UUID PRIMARY KEY,
    randonnee_id UUID NOT NULL REFERENCES randonnees(id),
    ancien_statut VARCHAR(20)
        CHECK (ancien_statut IN (
            'OUVERTE', 'COMPLETE', 'FERMEE', 'ANNULEE'
        )),
    nouveau_statut VARCHAR(20) NOT NULL
        CHECK (nouveau_statut IN (
            'OUVERTE', 'COMPLETE', 'FERMEE', 'ANNULEE'
        )),
    date_heure TIMESTAMPTZ NOT NULL,
    auteur_id UUID,
    motif TEXT
);

CREATE INDEX idx_randonnee_changements
    ON randonnee_changements(randonnee_id, date_heure);

CREATE TABLE inscriptions (
    id UUID PRIMARY KEY,
    randonnee_id UUID NOT NULL REFERENCES randonnees(id),
    randonneur_id UUID NOT NULL REFERENCES randonneurs(id),
    date_demande TIMESTAMPTZ NOT NULL,
    statut VARCHAR(20) NOT NULL
        CHECK (statut IN ('CONFIRMEE', 'EN_ATTENTE', 'ANNULEE')),
    position_attente INTEGER,
    CHECK (
        (
            statut = 'EN_ATTENTE'
            AND position_attente IS NOT NULL
            AND position_attente > 0
        )
        OR (
            statut <> 'EN_ATTENTE'
            AND position_attente IS NULL
        )
    )
);

CREATE UNIQUE INDEX uq_inscription_active
    ON inscriptions(randonnee_id, randonneur_id)
    WHERE statut IN ('CONFIRMEE', 'EN_ATTENTE');

CREATE INDEX idx_inscriptions_randonnee_statut
    ON inscriptions(randonnee_id, statut, date_demande);

CREATE TABLE inscription_changements (
    id UUID PRIMARY KEY,
    inscription_id UUID NOT NULL REFERENCES inscriptions(id),
    statut_avant VARCHAR(20) NOT NULL
        CHECK (statut_avant IN (
            'CONFIRMEE', 'EN_ATTENTE', 'ANNULEE'
        )),
    statut_apres VARCHAR(20) NOT NULL
        CHECK (statut_apres IN (
            'CONFIRMEE', 'EN_ATTENTE', 'ANNULEE'
        )),
    date_heure TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_inscription_changements
    ON inscription_changements(inscription_id, date_heure);

CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    destinataire_id UUID NOT NULL REFERENCES randonneurs(id),
    randonnee_id UUID NOT NULL REFERENCES randonnees(id),
    type VARCHAR(20) NOT NULL
        CHECK (type IN (
            'INSCRIPTION', 'ATTENTE', 'ANNULATION', 'RAPPEL'
        )),
    objet VARCHAR(250) NOT NULL,
    corps TEXT NOT NULL,
    statut VARCHAR(20) NOT NULL
        CHECK (statut IN ('EN_ATTENTE', 'ENVOYE', 'ECHEC')),
    date_creation TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_notifications_statut
    ON notifications(statut, date_creation);

CREATE TABLE notification_tentatives (
    id UUID PRIMARY KEY,
    notification_id UUID NOT NULL REFERENCES notifications(id),
    date_heure TIMESTAMPTZ NOT NULL,
    succes BOOLEAN NOT NULL,
    details_erreur TEXT
);

CREATE INDEX idx_notification_tentatives
    ON notification_tentatives(notification_id, date_heure);
