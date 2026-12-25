
-- ============================================================
-- TYPES ENUMERES
-- ============================================================
CREATE TYPE decision_validation AS ENUM (
    'EN_ATTENTE_VALIDATION',
    'VALIDEE',
    'REJETEE',
    'RETOUR_MODIFICATION'
);
CREATE TYPE portee_permission AS ENUM (
    'UTILISATEUR',
    'SERVICE',
    'DEPARTEMENT',
    'TOUS'
);
-- ============================================================
-- ORGANISATION
-- ============================================================
CREATE TABLE departement (
    id_departement SERIAL PRIMARY KEY,
    code VARCHAR(20) NOT NULL,
    nom VARCHAR(100) NOT NULL,
    description TEXT,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_modification TIMESTAMP,
    date_desactivation TIMESTAMP,
    CONSTRAINT uq_departement_code UNIQUE (code),
    CONSTRAINT chk_departement_code_non_vide CHECK (length(btrim(code)) > 0),
    CONSTRAINT chk_departement_nom_non_vide CHECK (length(btrim(nom)) > 0),
    CONSTRAINT chk_departement_desactivation CHECK (
        date_desactivation IS NULL
        OR actif = FALSE
    )
);
CREATE TABLE service (
    id_service SERIAL PRIMARY KEY,
    nom VARCHAR(250) NOT NULL,
    description TEXT,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_modification TIMESTAMP,
    date_desactivation TIMESTAMP,
    id_departement INTEGER NOT NULL,
    CONSTRAINT fk_service_departement FOREIGN KEY (id_departement) REFERENCES departement(id_departement),
    CONSTRAINT uq_service_id_departement UNIQUE (id_service, id_departement),
    CONSTRAINT chk_service_nom_non_vide CHECK (length(btrim(nom)) > 0),
    CONSTRAINT chk_service_desactivation CHECK (
        date_desactivation IS NULL
        OR actif = FALSE
    )
);
CREATE INDEX ix_service_departement ON service (id_departement, nom);
CREATE TABLE poste (
    id_poste SERIAL PRIMARY KEY,
    nom VARCHAR(150) NOT NULL,
    effectif_prevu INTEGER NOT NULL DEFAULT 0,
    effectif_reel INTEGER,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_modification TIMESTAMP,
    date_desactivation TIMESTAMP,
    is_metier BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_poste_effectif_prevu CHECK (effectif_prevu >= 0),
    CONSTRAINT chk_poste_effectif_reel CHECK (
        effectif_reel IS NULL
        OR effectif_reel >= 0
    ),
    CONSTRAINT chk_poste_nom_non_vide CHECK (length(btrim(nom)) > 0),
    CONSTRAINT chk_poste_desactivation CHECK (
        date_desactivation IS NULL
        OR actif = FALSE
    )
);
-- ============================================================
-- REFERENTIELS
-- ============================================================
CREATE TABLE objectif_specifique (
    id_objectif_specifique SERIAL PRIMARY KEY,
    id_departement INTEGER NOT NULL,
    code VARCHAR(20) NOT NULL,
    designation TEXT NOT NULL,
    annee INTEGER NOT NULL,
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_objectif_specifique_departement FOREIGN KEY (id_departement) REFERENCES departement(id_departement),
    CONSTRAINT chk_objectif_specifique_annee CHECK (
        annee BETWEEN 1900 AND 2100
    ),
    CONSTRAINT chk_objectif_specifique_code CHECK (length(btrim(code)) > 0),
    CONSTRAINT chk_objectif_specifique_designation CHECK (length(btrim(designation)) > 0),
    CONSTRAINT uq_objectif_specifique_departement_annee_code UNIQUE (id_departement, annee, code)
);
CREATE INDEX ix_objectif_specifique_annee ON objectif_specifique (annee DESC, code);
CREATE TABLE site (
    id_site SERIAL PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_modification TIMESTAMP,
    date_desactivation TIMESTAMP,
    CONSTRAINT chk_site_nom_non_vide CHECK (length(btrim(nom)) > 0),
    CONSTRAINT chk_site_desactivation CHECK (
        date_desactivation IS NULL
        OR actif = FALSE
    )
);
CREATE TABLE type_activite (
    id_type_activite SERIAL PRIMARY KEY,
    designation VARCHAR(100) NOT NULL,
    description TEXT,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_modification TIMESTAMP,
    date_desactivation TIMESTAMP,
    CONSTRAINT chk_type_activite_designation CHECK (length(btrim(designation)) > 0),
    CONSTRAINT chk_type_activite_desactivation CHECK (
        date_desactivation IS NULL
        OR actif = FALSE
    )
);
CREATE TABLE statut (
    id_statut SERIAL PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    libelle VARCHAR(100) NOT NULL,
    description TEXT,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_modification TIMESTAMP,
    date_desactivation TIMESTAMP,
    CONSTRAINT chk_statut_code CHECK (length(btrim(code)) > 0),
    CONSTRAINT chk_statut_libelle CHECK (length(btrim(libelle)) > 0),
    CONSTRAINT chk_statut_desactivation CHECK (
        date_desactivation IS NULL
        OR actif = FALSE
    )
);
CREATE TABLE priorite (
    id_priorite SERIAL PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    description TEXT,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_desactivation TIMESTAMP,
    libelle VARCHAR(100) NOT NULL,
    CONSTRAINT chk_priorite_code CHECK (length(btrim(code)) > 0),
    CONSTRAINT chk_priorite_libelle CHECK (length(btrim(libelle)) > 0),
    CONSTRAINT chk_priorite_desactivation CHECK (
        date_desactivation IS NULL
        OR actif = FALSE
    )
);
CREATE TABLE "procedure" (
    id_procedure SERIAL PRIMARY KEY,
    designation VARCHAR(255) NOT NULL,
    description TEXT,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_modification TIMESTAMP,
    date_desactivation TIMESTAMP,
    CONSTRAINT chk_procedure_designation CHECK (length(btrim(designation)) > 0),
    CONSTRAINT chk_procedure_desactivation CHECK (
        date_desactivation IS NULL
        OR actif = FALSE
    )
);
-- ============================================================
-- UTILISATEURS ET AUTHENTIFICATION
-- ============================================================
CREATE TABLE utilisateur (
    id_utilisateur SERIAL PRIMARY KEY,
    matricule VARCHAR(50) NOT NULL UNIQUE,
    nom VARCHAR(250) NOT NULL,
    prenom VARCHAR(250) NOT NULL,
    email VARCHAR(100) NOT NULL,
    telephone VARCHAR(20),
    mot_de_passe VARCHAR(255),
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_desactivation TIMESTAMP,
    date_modification TIMESTAMP,
    date_derniere_connexion TIMESTAMP,
    nombre_tentatives_connexion INTEGER NOT NULL DEFAULT 0,
    date_fin_blocage TIMESTAMP,
    id_departement INTEGER,
    id_service INTEGER,
    id_poste INTEGER NOT NULL,
    CONSTRAINT fk_utilisateur_departement FOREIGN KEY (id_departement) REFERENCES departement(id_departement),
    CONSTRAINT fk_utilisateur_poste FOREIGN KEY (id_poste) REFERENCES poste(id_poste),
    CONSTRAINT fk_utilisateur_service_departement FOREIGN KEY (id_service, id_departement) REFERENCES service(id_service, id_departement),
    CONSTRAINT chk_utilisateur_service_departement CHECK (
        id_service IS NULL
        OR id_departement IS NOT NULL
    ),
    CONSTRAINT chk_utilisateur_nom CHECK (length(btrim(nom)) > 0),
    CONSTRAINT chk_utilisateur_prenom CHECK (length(btrim(prenom)) > 0),
    CONSTRAINT chk_utilisateur_email CHECK (length(btrim(email)) > 0),
    CONSTRAINT chk_utilisateur_tentatives_connexion CHECK (nombre_tentatives_connexion >= 0),
    CONSTRAINT chk_utilisateur_desactivation CHECK (
        date_desactivation IS NULL
        OR actif = FALSE
    )
);
CREATE UNIQUE INDEX uq_utilisateur_email_ci ON utilisateur (lower(btrim(email)));
CREATE INDEX ix_utilisateur_departement ON utilisateur (id_departement);
CREATE INDEX ix_utilisateur_service ON utilisateur (id_service);
CREATE INDEX ix_utilisateur_poste_actif ON utilisateur (id_poste)
WHERE actif = TRUE;
CREATE TABLE type_token (
    id_type_token SERIAL PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    libelle VARCHAR(150) NOT NULL,
    description TEXT,
    CONSTRAINT chk_type_token_code CHECK (length(btrim(code)) > 0)
);
CREATE TABLE token_auth (
    id_token_auth SERIAL PRIMARY KEY,
    token VARCHAR(255) NOT NULL UNIQUE,
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_expiration TIMESTAMP,
    date_utilisation TIMESTAMP,
    id_type_token INTEGER NOT NULL REFERENCES type_token(id_type_token),
    id_utilisateur INTEGER NOT NULL REFERENCES utilisateur(id_utilisateur),
    CONSTRAINT chk_token_auth_dates CHECK (
        date_expiration IS NULL
        OR date_expiration > date_creation
    )
);
CREATE INDEX ix_token_auth_utilisateur ON token_auth (id_utilisateur, date_expiration DESC);
-- ============================================================
-- ROLES ET PERMISSIONS
-- ============================================================
CREATE TABLE role (
    id_role SERIAL PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    designation VARCHAR(150) NOT NULL,
    description TEXT,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_modification TIMESTAMP,
    date_desactivation TIMESTAMP,
    CONSTRAINT chk_role_code CHECK (length(btrim(code)) > 0),
    CONSTRAINT chk_role_desactivation CHECK (
        date_desactivation IS NULL
        OR actif = FALSE
    )
);
CREATE TABLE permission (
    id_permission SERIAL PRIMARY KEY,
    designation VARCHAR(255) NOT NULL,
    description TEXT,
    ressource VARCHAR(100) NOT NULL,
    action VARCHAR(50) NOT NULL,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_desactivation TIMESTAMP,
    CONSTRAINT uq_permission_ressource_action UNIQUE (ressource, action),
    CONSTRAINT chk_permission_ressource CHECK (length(btrim(ressource)) > 0),
    CONSTRAINT chk_permission_action CHECK (length(btrim(action)) > 0),
    CONSTRAINT chk_permission_desactivation CHECK (
        date_desactivation IS NULL
        OR actif = FALSE
    )
);
CREATE TABLE poste_permission (
    id_poste INTEGER NOT NULL REFERENCES poste(id_poste),
    id_permission INTEGER NOT NULL REFERENCES permission(id_permission),
    portee portee_permission NOT NULL,
    PRIMARY KEY (id_poste, id_permission)
);
CREATE INDEX ix_poste_permission_permission ON poste_permission (id_permission);
-- ============================================================
-- ACTIVITES
-- ============================================================
CREATE TABLE activite (
    id_activite SERIAL PRIMARY KEY,
    id_activite_parent INTEGER,
    code VARCHAR(20) NOT NULL,
    reference VARCHAR(20),
    designation VARCHAR(255) NOT NULL,
    date_debut_prevue DATE,
    date_fin_prevue DATE,
    date_debut_reelle DATE,
    date_fin_reelle DATE,
    id_objectif_specifique INTEGER REFERENCES objectif_specifique(id_objectif_specifique),
    id_type_activite INTEGER REFERENCES type_activite(id_type_activite),
    id_site INTEGER REFERENCES site(id_site),
    id_priorite INTEGER REFERENCES priorite(id_priorite),
    id_service INTEGER NOT NULL REFERENCES service(id_service),
    id_procedure INTEGER REFERENCES "procedure"(id_procedure),
    CONSTRAINT fk_activite_parent FOREIGN KEY (id_activite_parent) REFERENCES activite(id_activite),
    CONSTRAINT chk_activite_no_self_parent CHECK (
        id_activite_parent IS NULL
        OR id_activite_parent <> id_activite
    ),
    CONSTRAINT chk_activite_dates_prevues CHECK (
        date_debut_prevue IS NULL
        OR date_fin_prevue IS NULL
        OR date_fin_prevue >= date_debut_prevue
    ),
    CONSTRAINT chk_activite_dates_reelles CHECK (
        date_debut_reelle IS NULL
        OR date_fin_reelle IS NULL
        OR date_fin_reelle >= date_debut_reelle
    ),
    CONSTRAINT chk_activite_fin_reelle CHECK (
        date_fin_reelle IS NULL
        OR date_debut_reelle IS NOT NULL
    ),
    CONSTRAINT chk_sous_activite_dates_prevues CHECK (
        id_activite_parent IS NULL
        OR (
            date_debut_prevue IS NOT NULL
            AND date_fin_prevue IS NOT NULL
        )
    ),
    CONSTRAINT chk_activite_designation CHECK (length(btrim(designation)) > 0),
    CONSTRAINT chk_activite_code CHECK (length(btrim(code)) > 0)
);
CREATE UNIQUE INDEX uq_activite_principale_service_code_ci ON activite (id_service, lower(btrim(code)))
WHERE id_activite_parent IS NULL;
CREATE UNIQUE INDEX uq_activite_sous_parent_code_ci ON activite (id_activite_parent, lower(btrim(code)))
WHERE id_activite_parent IS NOT NULL;
CREATE INDEX ix_activite_parent ON activite (id_activite_parent);
CREATE INDEX ix_activite_service ON activite (id_service);
CREATE INDEX ix_activite_objectif ON activite (id_objectif_specifique);
CREATE INDEX ix_activite_type ON activite (id_type_activite);
CREATE INDEX ix_activite_site ON activite (id_site);
CREATE INDEX ix_activite_priorite ON activite (id_priorite);
CREATE OR REPLACE FUNCTION fn_activite_verifier_hierarchie() RETURNS TRIGGER LANGUAGE plpgsql AS $$
DECLARE v_parent_parent INTEGER;
v_parent_service INTEGER;
v_enfants INTEGER;
BEGIN IF NEW.id_activite_parent IS NULL THEN IF TG_OP = 'UPDATE'
AND OLD.id_activite_parent IS NULL THEN
SELECT count(*) INTO v_enfants
FROM activite
WHERE id_activite_parent = OLD.id_activite;
IF v_enfants > 0 THEN RAISE EXCEPTION 'Une activité ayant des sous-activités ne peut pas devenir une sous-activité';
END IF;
END IF;
RETURN NEW;
END IF;
IF NEW.id_activite_parent = NEW.id_activite THEN RAISE EXCEPTION 'Une activité ne peut pas être son propre parent';
END IF;
SELECT id_activite_parent,
    id_service INTO v_parent_parent,
    v_parent_service
FROM activite
WHERE id_activite = NEW.id_activite_parent FOR
UPDATE;
IF NOT FOUND THEN RAISE EXCEPTION 'L''activité parente % est introuvable',
NEW.id_activite_parent;
END IF;
IF v_parent_parent IS NOT NULL THEN RAISE EXCEPTION 'La hiérarchie est limitée à deux niveaux : une sous-activité ne peut pas avoir de sous-activités';
END IF;
IF NEW.id_service <> v_parent_service THEN RAISE EXCEPTION 'Une activité et ses sous-activités doivent appartenir au même service';
END IF;
IF TG_OP = 'UPDATE' THEN
SELECT count(*) INTO v_enfants
FROM activite
WHERE id_activite_parent = OLD.id_activite;
IF v_enfants > 0 THEN RAISE EXCEPTION 'Impossible de rattacher comme sous-activité une activité qui possède déjà des sous-activités';
END IF;
END IF;
RETURN NEW;
END;
$$;
CREATE TRIGGER trg_activite_verifier_hierarchie BEFORE
INSERT
    OR
UPDATE OF id_activite_parent,
    id_service ON activite FOR EACH ROW EXECUTE FUNCTION fn_activite_verifier_hierarchie();
CREATE OR REPLACE FUNCTION fn_activite_interdire_changement_service_parent() RETURNS TRIGGER LANGUAGE plpgsql AS $$ BEGIN IF NEW.id_service <> OLD.id_service
    AND EXISTS (
        SELECT 1
        FROM activite
        WHERE id_activite_parent = OLD.id_activite
            AND id_service <> NEW.id_service
    ) THEN RAISE EXCEPTION 'Le service ne peut pas etre modifie : les sous-activites doivent rester dans le meme service';
END IF;
RETURN NEW;
END;
$$;
CREATE TRIGGER trg_activite_service_parent BEFORE
UPDATE OF id_service ON activite FOR EACH ROW EXECUTE FUNCTION fn_activite_interdire_changement_service_parent();
CREATE TABLE code_sequence (
    cle VARCHAR(120) PRIMARY KEY,
    dernier_numero INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT chk_code_sequence_numero CHECK (dernier_numero >= 0)
);
-- ============================================================
-- RESULTATS, LIVRABLES ET FICHIERS
-- ============================================================
CREATE TABLE resultat_intermediaire (
    id_resultat_intermediaire SERIAL PRIMARY KEY,
    designation VARCHAR(255) NOT NULL,
    id_activite INTEGER NOT NULL REFERENCES activite(id_activite),
    CONSTRAINT chk_resultat_designation CHECK (length(btrim(designation)) > 0)
);
CREATE INDEX ix_resultat_intermediaire_activite ON resultat_intermediaire (id_activite);
CREATE TABLE livrable (
    id_livrable SERIAL PRIMARY KEY,
    designation VARCHAR(250) NOT NULL,
    description TEXT,
    id_activite INTEGER NOT NULL REFERENCES activite(id_activite),
    CONSTRAINT chk_livrable_designation CHECK (length(btrim(designation)) > 0)
);
CREATE INDEX ix_livrable_activite ON livrable (id_activite, designation);
CREATE TABLE fichier_livrable (
    id_fichier_livrable SERIAL PRIMARY KEY,
    nom_fichier VARCHAR(255) NOT NULL,
    nom_original VARCHAR(255) NOT NULL,
    chemin_fichier VARCHAR(255) NOT NULL,
    version INTEGER NOT NULL,
    extension VARCHAR(20),
    type_mime VARCHAR(150),
    taille BIGINT,
    date_depot TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_utilisateur INTEGER NOT NULL REFERENCES utilisateur(id_utilisateur),
    id_livrable INTEGER NOT NULL REFERENCES livrable(id_livrable),
    CONSTRAINT uq_fichier_livrable_version UNIQUE (id_livrable, version),
    CONSTRAINT chk_fichier_livrable_version CHECK (version > 0),
    CONSTRAINT chk_fichier_livrable_taille CHECK (
        taille IS NULL
        OR taille >= 0
    ),
    CONSTRAINT chk_fichier_livrable_noms CHECK (
        length(btrim(nom_fichier)) > 0
        AND length(btrim(nom_original)) > 0
        AND length(btrim(chemin_fichier)) > 0
    )
);
CREATE INDEX ix_fichier_livrable_livrable ON fichier_livrable (id_livrable, version DESC);
-- ============================================================
-- TYPES D'ACTIVITE AUTORISES PAR SERVICE
-- ============================================================
CREATE TABLE type_activite_service (
    id_service INTEGER NOT NULL REFERENCES service(id_service),
    id_type_activite INTEGER NOT NULL REFERENCES type_activite(id_type_activite),
    PRIMARY KEY (id_service, id_type_activite)
);
CREATE INDEX ix_type_activite_service_type ON type_activite_service (id_type_activite);
-- ============================================================
-- VALIDATION CONFIGURABLE
-- ============================================================
CREATE TABLE etape_validation (
    id_etape_validation SERIAL PRIMARY KEY,
    designation VARCHAR(255) NOT NULL,
    description TEXT,
    niveau INTEGER NOT NULL,
    obligatoire BOOLEAN NOT NULL DEFAULT TRUE,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_desactivation TIMESTAMP,
    id_procedure INTEGER NOT NULL REFERENCES "procedure"(id_procedure),
    retour BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_etape_validation_niveau CHECK (niveau > 0),
    CONSTRAINT uq_etape_validation_procedure_niveau UNIQUE (id_procedure, niveau),
    CONSTRAINT chk_etape_validation_designation CHECK (length(btrim(designation)) > 0),
    CONSTRAINT chk_etape_validation_desactivation CHECK (
        date_desactivation IS NULL
        OR actif = FALSE
    )
);
CREATE INDEX ix_etape_validation_procedure ON etape_validation (id_procedure, niveau);
CREATE TABLE etape_validation_decideur (
    id_etape_validation INTEGER NOT NULL REFERENCES etape_validation(id_etape_validation),
    id_poste INTEGER NOT NULL REFERENCES poste(id_poste),
    PRIMARY KEY (id_etape_validation, id_poste)
);
CREATE INDEX ix_etape_validation_decideur_poste ON etape_validation_decideur (id_poste);
-- ============================================================
-- INDICATEURS
-- ============================================================
CREATE TABLE indicateur (
    id_indicateur SERIAL PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    unite_mesure VARCHAR(50),
    frequence_verification VARCHAR(50),
    frequence_aggregation VARCHAR(50),
    definition TEXT,
    methode_determination TEXT,
    objectif TEXT,
    valeur_cible NUMERIC(15, 2),
    seuil_min NUMERIC(15, 2),
    seuil_max NUMERIC(15, 2),
    designation TEXT NOT NULL,
    type_indicateur VARCHAR(20),
    CONSTRAINT chk_indicateur_code CHECK (length(btrim(code)) > 0),
    CONSTRAINT chk_indicateur_designation CHECK (length(btrim(designation)) > 0),
    CONSTRAINT chk_indicateur_seuils CHECK (
        seuil_min IS NULL
        OR seuil_max IS NULL
        OR seuil_max >= seuil_min
    )
);
CREATE TABLE activite_indicateur (
    id_activite INTEGER NOT NULL REFERENCES activite(id_activite),
    id_indicateur INTEGER NOT NULL REFERENCES indicateur(id_indicateur),
    PRIMARY KEY (id_activite, id_indicateur)
);
CREATE INDEX ix_activite_indicateur_indicateur ON activite_indicateur (id_indicateur);
CREATE TABLE valeur_indicateur (
    id_valeur_indicateur SERIAL PRIMARY KEY,
    valeur NUMERIC(15, 2) NOT NULL,
    periode_debut TIMESTAMP NOT NULL,
    periode_fin TIMESTAMP NOT NULL,
    commentaire TEXT,
    date_saisie TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_utilisateur INTEGER NOT NULL REFERENCES utilisateur(id_utilisateur),
    id_indicateur INTEGER NOT NULL REFERENCES indicateur(id_indicateur),
    CONSTRAINT chk_valeur_indicateur_periode CHECK (periode_fin > periode_debut)
);
CREATE INDEX ix_valeur_indicateur_indicateur ON valeur_indicateur (
    id_indicateur,
    periode_debut DESC,
    periode_fin DESC
);
CREATE INDEX ix_valeur_indicateur_utilisateur ON valeur_indicateur (id_utilisateur, date_saisie DESC);
-- ============================================================
-- PLANS D'ACTION
-- ============================================================
CREATE TABLE plan_action (
    id_plan_action SERIAL PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    designation VARCHAR(255) NOT NULL,
    date_debut_prevue DATE NOT NULL,
    date_fin_prevue DATE NOT NULL,
    date_debut_reelle DATE,
    date_fin_reelle DATE,
    CONSTRAINT chk_plan_action_dates_prevues CHECK (
        date_fin_prevue >= date_debut_prevue
    ),
    CONSTRAINT chk_plan_action_dates_reelles CHECK (
        date_debut_reelle IS NULL
        OR date_fin_reelle IS NULL
        OR date_fin_reelle >= date_debut_reelle
    ),
    CONSTRAINT chk_plan_action_fin_reelle CHECK (
        date_fin_reelle IS NULL
        OR date_debut_reelle IS NOT NULL
    ),
    CONSTRAINT chk_plan_action_code CHECK (length(btrim(code)) > 0),
    CONSTRAINT chk_plan_action_designation CHECK (length(btrim(designation)) > 0)
);
CREATE TABLE avancement_plan_action (
    id_avancement_plan_action SERIAL PRIMARY KEY,
    valeur_pourcentage NUMERIC(5, 2) NOT NULL,
    commentaire TEXT,
    date_changement TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_utilisateur INTEGER NOT NULL REFERENCES utilisateur(id_utilisateur),
    id_statut INTEGER NOT NULL REFERENCES statut(id_statut),
    id_plan_action INTEGER NOT NULL REFERENCES plan_action(id_plan_action),
    CONSTRAINT chk_avancement_plan_action_pourcentage CHECK (
        valeur_pourcentage BETWEEN 0 AND 100
    )
);
CREATE INDEX ix_avancement_plan_action_plan ON avancement_plan_action (
    id_plan_action,
    date_changement DESC,
    id_avancement_plan_action DESC
);
CREATE TABLE historique_plan_action (
    id_historique_plan_action SERIAL PRIMARY KEY,
    commentaire TEXT,
    date_changement TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_utilisateur INTEGER NOT NULL REFERENCES utilisateur(id_utilisateur),
    id_statut INTEGER NOT NULL REFERENCES statut(id_statut),
    id_plan_action INTEGER NOT NULL REFERENCES plan_action(id_plan_action)
);
CREATE INDEX ix_historique_plan_action_plan ON historique_plan_action (
    id_plan_action,
    date_changement DESC,
    id_historique_plan_action DESC
);
CREATE INDEX ix_historique_plan_action_utilisateur ON historique_plan_action (id_utilisateur, date_changement DESC);
-- ============================================================
-- ORIGINES ET LIENS AUX ACTIVITES / PLANS D'ACTION
-- ============================================================
CREATE TABLE origine (
    id_origine SERIAL PRIMARY KEY,
    code VARCHAR(50) NOT NULL,
    designation VARCHAR(255) NOT NULL,
    type_origine VARCHAR(50) NOT NULL,
    description TEXT,
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_utilisateur INTEGER NOT NULL REFERENCES utilisateur(id_utilisateur),
    CONSTRAINT chk_origine_code CHECK (length(btrim(code)) > 0),
    CONSTRAINT chk_origine_designation CHECK (length(btrim(designation)) > 0),
    CONSTRAINT chk_origine_type CHECK (length(btrim(type_origine)) > 0)
);
CREATE INDEX ix_origine_code ON origine (code);
CREATE TABLE activite_origine (
    id_activite INTEGER NOT NULL REFERENCES activite(id_activite),
    id_origine INTEGER NOT NULL REFERENCES origine(id_origine),
    PRIMARY KEY (id_activite, id_origine)
);
CREATE INDEX ix_activite_origine_origine ON activite_origine (id_origine);
CREATE TABLE plan_action_origine (
    id_plan_action INTEGER NOT NULL REFERENCES plan_action(id_plan_action),
    id_origine INTEGER NOT NULL REFERENCES origine(id_origine),
    est_principale BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id_plan_action, id_origine)
);
CREATE UNIQUE INDEX uq_plan_action_origine_principale ON plan_action_origine (id_plan_action)
WHERE est_principale = TRUE;
CREATE INDEX ix_plan_action_origine_origine ON plan_action_origine (id_origine);
-- ============================================================
-- HISTORIQUES ET AVANCEMENTS DES ACTIVITES
-- ============================================================
CREATE TABLE historique_activite (
    id_historique_activite SERIAL PRIMARY KEY,
    commentaire TEXT,
    date_changement TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_utilisateur INTEGER NOT NULL REFERENCES utilisateur(id_utilisateur),
    id_statut INTEGER NOT NULL REFERENCES statut(id_statut),
    id_activite INTEGER NOT NULL REFERENCES activite(id_activite)
);
CREATE INDEX ix_historique_activite_activite ON historique_activite (
    id_activite,
    date_changement DESC,
    id_historique_activite DESC
);
CREATE INDEX ix_historique_activite_utilisateur ON historique_activite (id_utilisateur, date_changement DESC);
CREATE TABLE avancement_activite (
    id_avancement_activite SERIAL PRIMARY KEY,
    valeur_pourcentage NUMERIC(5, 2) NOT NULL,
    commentaire TEXT,
    date_changement TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_utilisateur INTEGER NOT NULL REFERENCES utilisateur(id_utilisateur),
    id_activite INTEGER NOT NULL REFERENCES activite(id_activite),
    id_statut INTEGER NOT NULL REFERENCES statut(id_statut),
    CONSTRAINT chk_avancement_activite_pourcentage CHECK (
        valeur_pourcentage BETWEEN 0 AND 100
    )
);
CREATE INDEX ix_avancement_activite_activite ON avancement_activite (
    id_activite,
    date_changement DESC,
    id_avancement_activite DESC
);
CREATE INDEX ix_avancement_activite_utilisateur ON avancement_activite (id_utilisateur, date_changement DESC);
-- ============================================================
-- NOTIFICATIONS
-- ============================================================
CREATE TABLE notification (
    id_notification SERIAL PRIMARY KEY,
    titre VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    nombre_tentatives_email INTEGER NOT NULL DEFAULT 0,
    date_envoi_email TIMESTAMP,
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_lecture TIMESTAMP,
    id_priorite INTEGER REFERENCES priorite(id_priorite),
    id_utilisateur INTEGER NOT NULL REFERENCES utilisateur(id_utilisateur),
    id_reference INTEGER,
    resource VARCHAR(100),
    CONSTRAINT chk_notification_tentatives CHECK (nombre_tentatives_email >= 0),
    CONSTRAINT chk_notification_titre CHECK (length(btrim(titre)) > 0),
    CONSTRAINT chk_notification_resource_reference CHECK (
        id_reference IS NULL
        OR resource IS NOT NULL
    )
);
CREATE INDEX ix_notification_non_lues ON notification (id_utilisateur, date_creation DESC)
WHERE date_lecture IS NULL;
CREATE INDEX ix_notification_utilisateur_date ON notification (id_utilisateur, date_creation DESC);
-- ============================================================
-- PARAMETRES
-- ============================================================
CREATE TABLE parametre (
    id_parametre SERIAL PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    designation VARCHAR(255) NOT NULL,
    valeur TEXT NOT NULL,
    type_valeur VARCHAR(30) NOT NULL,
    description TEXT,
    categorie VARCHAR(100),
    modifiable BOOLEAN NOT NULL DEFAULT TRUE,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    date_creation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_modification TIMESTAMP,
    date_desactivation TIMESTAMP,
    id_utilisateur_modification INTEGER REFERENCES utilisateur(id_utilisateur),
    CONSTRAINT chk_parametre_type CHECK (
        type_valeur IN (
            'STRING',
            'INTEGER',
            'DECIMAL',
            'BOOLEAN',
            'DATE',
            'DATETIME'
        )
    ),
    CONSTRAINT chk_parametre_categorie CHECK (
        categorie IS NULL
        OR length(btrim(categorie)) > 0
    ),
    CONSTRAINT chk_parametre_code CHECK (length(btrim(code)) > 0),
    CONSTRAINT chk_parametre_desactivation CHECK (
        date_desactivation IS NULL
        OR actif = FALSE
    )
);
-- ============================================================
-- VALIDATIONS MUTUALISEES
-- ============================================================
CREATE TABLE validation (
    id_validation SERIAL PRIMARY KEY,
    decision decision_validation NOT NULL DEFAULT 'EN_ATTENTE_VALIDATION',
    commentaire TEXT,
    date_demande TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_decision TIMESTAMP,
    id_activite INTEGER REFERENCES activite(id_activite),
    id_plan_action INTEGER REFERENCES plan_action(id_plan_action),
    id_etape_validation INTEGER NOT NULL REFERENCES etape_validation(id_etape_validation),
    id_demandeur INTEGER NOT NULL REFERENCES utilisateur(id_utilisateur),
    id_decideur INTEGER REFERENCES utilisateur(id_utilisateur),
    CONSTRAINT chk_validation_ressource_unique CHECK (
        (
            id_activite IS NOT NULL
            AND id_plan_action IS NULL
        )
        OR (
            id_activite IS NULL
            AND id_plan_action IS NOT NULL
        )
    ),
    CONSTRAINT chk_validation_decision_date CHECK (
        (
            decision = 'EN_ATTENTE_VALIDATION'
            AND date_decision IS NULL
            AND id_decideur IS NULL
        )
        OR (
            decision IN ('VALIDEE', 'REJETEE', 'RETOUR_MODIFICATION')
            AND date_decision IS NOT NULL
            AND id_decideur IS NOT NULL
        )
    )
);
CREATE INDEX ix_validation_activite ON validation (id_activite, date_demande DESC)
WHERE id_activite IS NOT NULL;
CREATE INDEX ix_validation_plan_action ON validation (id_plan_action, date_demande DESC)
WHERE id_plan_action IS NOT NULL;
CREATE INDEX ix_validation_etape ON validation (id_etape_validation, date_demande DESC);
CREATE INDEX ix_validation_demandeur ON validation (id_demandeur, date_demande DESC);
CREATE INDEX ix_validation_decideur ON validation (id_decideur, date_decision DESC)
WHERE id_decideur IS NOT NULL;
CREATE UNIQUE INDEX uq_validation_attente_activite ON validation (id_activite, id_etape_validation)
WHERE decision = 'EN_ATTENTE_VALIDATION'
    AND id_activite IS NOT NULL;
CREATE UNIQUE INDEX uq_validation_attente_plan_action ON validation (id_plan_action, id_etape_validation)
WHERE decision = 'EN_ATTENTE_VALIDATION'
    AND id_plan_action IS NOT NULL;
-- ============================================================
-- AFFECTATIONS MUTUALISEES
-- ============================================================
CREATE TABLE affectation (
    id_affectation SERIAL PRIMARY KEY,
    date_affectation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_desaffectation TIMESTAMP,
    id_role INTEGER NOT NULL REFERENCES role(id_role),
    id_utilisateur INTEGER NOT NULL REFERENCES utilisateur(id_utilisateur),
    id_activite INTEGER REFERENCES activite(id_activite),
    id_plan_action INTEGER REFERENCES plan_action(id_plan_action),
    CONSTRAINT chk_affectation_ressource_unique CHECK (
        (
            id_activite IS NOT NULL
            AND id_plan_action IS NULL
        )
        OR (
            id_activite IS NULL
            AND id_plan_action IS NOT NULL
        )
    ),
    CONSTRAINT chk_affectation_dates CHECK (
        date_desaffectation IS NULL
        OR date_desaffectation >= date_affectation
    )
);
CREATE INDEX ix_affectation_activite ON affectation (id_activite, date_affectation DESC)
WHERE id_activite IS NOT NULL;
CREATE INDEX ix_affectation_plan_action ON affectation (id_plan_action, date_affectation DESC)
WHERE id_plan_action IS NOT NULL;
CREATE INDEX ix_affectation_utilisateur ON affectation (id_utilisateur, date_desaffectation);
CREATE INDEX ix_affectation_active_activite ON affectation (id_activite, id_role)
WHERE date_desaffectation IS NULL
    AND id_activite IS NOT NULL;
CREATE INDEX ix_affectation_active_plan_action ON affectation (id_plan_action, id_role)
WHERE date_desaffectation IS NULL
    AND id_plan_action IS NOT NULL;
CREATE UNIQUE INDEX uq_affectation_active_activite ON affectation (id_activite, id_utilisateur)
WHERE date_desaffectation IS NULL
    AND id_activite IS NOT NULL;
CREATE UNIQUE INDEX uq_affectation_active_plan_action ON affectation (id_plan_action, id_utilisateur)
WHERE date_desaffectation IS NULL
    AND id_plan_action IS NOT NULL;
CREATE OR REPLACE FUNCTION fn_affectation_roles_uniques() RETURNS TRIGGER LANGUAGE plpgsql AS $$
DECLARE v_code_role VARCHAR(100);
BEGIN IF NEW.date_desaffectation IS NOT NULL THEN RETURN NEW;
END IF;
SELECT code INTO v_code_role
FROM role
WHERE id_role = NEW.id_role;
IF v_code_role NOT IN ('RESPONSABLE', 'SUPPLEANT') THEN RETURN NEW;
END IF;
IF NEW.id_activite IS NOT NULL THEN IF EXISTS (
    SELECT 1
    FROM affectation a
        JOIN role r ON r.id_role = a.id_role
    WHERE a.id_activite = NEW.id_activite
        AND a.date_desaffectation IS NULL
        AND r.code = v_code_role
        AND a.id_affectation <> COALESCE(NEW.id_affectation, -1)
) THEN RAISE EXCEPTION 'Une seule affectation active de role % est autorisee par activite',
v_code_role;
END IF;
ELSIF NEW.id_plan_action IS NOT NULL THEN IF EXISTS (
    SELECT 1
    FROM affectation a
        JOIN role r ON r.id_role = a.id_role
    WHERE a.id_plan_action = NEW.id_plan_action
        AND a.date_desaffectation IS NULL
        AND r.code = v_code_role
        AND a.id_affectation <> COALESCE(NEW.id_affectation, -1)
) THEN RAISE EXCEPTION 'Une seule affectation active de role % est autorisee par plan d''action',
v_code_role;
END IF;
END IF;
RETURN NEW;
END;
$$;
CREATE TRIGGER trg_affectation_roles_uniques BEFORE
INSERT
    OR
UPDATE OF id_activite,
    id_plan_action,
    id_role,
    date_desaffectation ON affectation FOR EACH ROW EXECUTE FUNCTION fn_affectation_roles_uniques();
-- ============================================================
-- DEMANDES DE REPRISE MUTUALISEES
-- ============================================================
CREATE TABLE demande_reprise (
    id_demande_reprise SERIAL PRIMARY KEY,
    date_demande TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_decision TIMESTAMP,
    statut VARCHAR(20) NOT NULL DEFAULT 'EN_ATTENTE',
    motif TEXT,
    commentaire_decision TEXT,
    id_activite INTEGER REFERENCES activite(id_activite),
    id_plan_action INTEGER REFERENCES plan_action(id_plan_action),
    id_demandeur INTEGER NOT NULL REFERENCES utilisateur(id_utilisateur),
    id_responsable_actuel INTEGER NOT NULL REFERENCES utilisateur(id_utilisateur),
    id_decideur INTEGER REFERENCES utilisateur(id_utilisateur),
    CONSTRAINT chk_demande_reprise_ressource_unique CHECK (
        (
            id_activite IS NOT NULL
            AND id_plan_action IS NULL
        )
        OR (
            id_activite IS NULL
            AND id_plan_action IS NOT NULL
        )
    ),
    CONSTRAINT chk_demande_reprise_statut CHECK (
        statut IN ('EN_ATTENTE', 'ACCEPTEE', 'REFUSEE', 'ANNULEE')
    ),
    CONSTRAINT chk_demande_reprise_decision CHECK (
        (
            statut = 'EN_ATTENTE'
            AND date_decision IS NULL
            AND id_decideur IS NULL
        )
        OR (
            statut <> 'EN_ATTENTE'
            AND date_decision IS NOT NULL
        )
    ),
    CONSTRAINT chk_demande_reprise_motif CHECK (
        statut <> 'EN_ATTENTE'
        OR (
            motif IS NOT NULL
            AND length(btrim(motif)) > 0
        )
    )
);
CREATE INDEX ix_demande_reprise_activite ON demande_reprise (id_activite, date_demande DESC)
WHERE id_activite IS NOT NULL;
CREATE INDEX ix_demande_reprise_plan_action ON demande_reprise (id_plan_action, date_demande DESC)
WHERE id_plan_action IS NOT NULL;
CREATE INDEX ix_demande_reprise_demandeur ON demande_reprise (id_demandeur, date_demande DESC);
CREATE INDEX ix_demande_reprise_statut ON demande_reprise (statut, date_demande DESC);
CREATE UNIQUE INDEX uq_demande_reprise_active_activite ON demande_reprise (id_activite)
WHERE statut = 'EN_ATTENTE'
    AND id_activite IS NOT NULL;
CREATE UNIQUE INDEX uq_demande_reprise_active_plan_action ON demande_reprise (id_plan_action)
WHERE statut = 'EN_ATTENTE'
    AND id_plan_action IS NOT NULL;
-- ============================================================
-- FIN DU SCHEMA
-- ============================================================
COMMIT;


