CREATE TABLE randonneurs (
    id UUID PRIMARY KEY,
    courriel VARCHAR(320) NOT NULL,
    nom VARCHAR(200) NOT NULL,
    date_naissance DATE NOT NULL,
    niveau VARCHAR(30) NOT NULL
        CHECK (niveau IN ('DEBUTANT', 'INTERMEDIAIRE', 'AVANCE', 'EXPERT')),
    adhesion VARCHAR(30) NOT NULL
        CHECK (adhesion IN ('ACTIVE', 'EXPIREE', 'SUSPENDUE')),
    contact_nom VARCHAR(200) NOT NULL,
    contact_telephone VARCHAR(50) NOT NULL,
    contact_lien VARCHAR(100) NOT NULL,
    decharge_date TIMESTAMPTZ NOT NULL,
    decharge_tuteur VARCHAR(200)
);

CREATE UNIQUE INDEX uq_randonneurs_courriel
    ON randonneurs (LOWER(courriel));

CREATE TABLE certifications (
    id UUID PRIMARY KEY,
    randonneur_id UUID NOT NULL REFERENCES randonneurs(id),
    numero VARCHAR(100) NOT NULL,
    date_delivrance DATE NOT NULL,
    date_expiration DATE NOT NULL,
    niveau_organisateur VARCHAR(30) NOT NULL
        CHECK (
            niveau_organisateur IN (
                'DEBUTANT', 'INTERMEDIAIRE', 'AVANCE', 'EXPERT'
            )
        ),
    CHECK (date_expiration >= date_delivrance),
    UNIQUE (randonneur_id, numero)
);

CREATE INDEX idx_certifications_randonneur
    ON certifications (randonneur_id);

CREATE TABLE invitations (
    code VARCHAR(100) PRIMARY KEY,
    utilise BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE comptes (
    id UUID PRIMARY KEY,
    randonneur_id UUID NOT NULL UNIQUE,
    courriel VARCHAR(320) NOT NULL,
    mot_de_passe_hash VARCHAR(255) NOT NULL,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_compte_randonneur
        FOREIGN KEY (randonneur_id)
        REFERENCES randonneurs(id)
        DEFERRABLE INITIALLY DEFERRED
);

CREATE UNIQUE INDEX uq_comptes_courriel
    ON comptes (LOWER(courriel));

CREATE TABLE compte_roles (
    compte_id UUID NOT NULL REFERENCES comptes(id),
    role VARCHAR(30) NOT NULL
        CHECK (role IN ('RANDONNEUR', 'ORGANISATEUR', 'ADMINISTRATEUR')),
    PRIMARY KEY (compte_id, role)
);
