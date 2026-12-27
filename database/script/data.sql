-- ============================================================
-- DONNEES DE REFERENCE : AUTHENTIFICATION
-- ============================================================
INSERT INTO parametre (code, designation, valeur, type_valeur, description, categorie)
VALUES (
        'AUTH_MAX_TENTATIVES',
        'Nombre maximal de tentatives de connexion',
        '3',
        'INTEGER',
        'Nombre d''échecs consécutifs avant le blocage temporaire du compte.',
        'AUTHENTIFICATION'
    ),
    (
        'AUTH_DUREE_BLOCAGE_MINUTES',
        'Durée du blocage temporaire (minutes)',
        '15',
        'INTEGER',
        'Durée pendant laquelle un compte bloqué ne peut plus se connecter.',
        'AUTHENTIFICATION'
    ),
    (
        'AUTH_VALIDITE_MOT_DE_PASSE_MINUTES',
        'Validité du mot de passe envoyé par email (minutes)',
        '30',
        'INTEGER',
        'Durée pendant laquelle le mot de passe reçu par email peut être activé.',
        'AUTHENTIFICATION'
    ),
    (
        'AUTH_DELAI_MOT_DE_PASSE_MINUTES',
        'Délai entre deux emails de mot de passe oublié (minutes)',
        '2',
        'INTEGER',
        'Durée minimale entre deux envois pour un même compte.',
        'AUTHENTIFICATION'
    ) ON CONFLICT (code) DO NOTHING;
INSERT INTO type_token (code, libelle, description)
VALUES (
        'REFRESH',
        'Jeton de renouvellement',
        'Permet de renouveler le JWT d''accès sans ressaisir le mot de passe.'
    ),
    (
        'REFRESH_ADMIN',
        'Jeton de renouvellement (espace administratif)',
        'Session de l''espace administratif, distincte de l''espace professionnel.'
    ),
    (
        'MOT_DE_PASSE_TEMPORAIRE',
        'Mot de passe envoyé par email',
        'Hash du nouveau mot de passe, activé à la première connexion.'
    ) ON CONFLICT (code) DO NOTHING;
-- ============================================================
-- DONNEES DE REFERENCE : ACTIVITES
-- ============================================================
INSERT INTO statut (code, libelle)
VALUES ('BROUILLON', 'Brouillon'),
    ('EN_ATTENTE_VALIDATION', 'En attente de validation'),
    ('VALIDEE', 'Validée'),
    ('REJETEE', 'Rejetée'),
    ('NON_COMMENCEE', 'Non commencée'),
    ('EN_COURS', 'En cours'),
    ('TERMINEE', 'Terminée'),
    ('ANNULEE', 'Annulée'),
    ('SUSPENDUE', 'Suspendue'),
    ('REPORTEE', 'Reportée') ON CONFLICT (code) DO NOTHING;
INSERT INTO departement (code, nom)
VALUES ('TSS', 'Département Etude de Sécurité et Sureté') ON CONFLICT (code) DO NOTHING;
INSERT INTO service (nom, id_departement)
SELECT valeur.nom,
    departement.id_departement
FROM (
        VALUES ('Gestion des procédures'),
            ('Gestion des systèmes de sécurité')
    ) AS valeur (nom)
    JOIN departement ON departement.code = 'TSS'
WHERE NOT EXISTS (
        SELECT 1
        FROM service
        WHERE service.nom = valeur.nom
            AND service.id_departement = departement.id_departement
    );
INSERT INTO priorite (code, libelle, ordre)
VALUES ('CRITIQUE', 'Critique', 1),
    ('HAUTE', 'Haute', 2),
    ('NORMALE', 'Normale', 3),
    ('FAIBLE', 'Faible', 4) ON CONFLICT (code) DO NOTHING;
INSERT INTO role (code, designation)
VALUES ('RESPONSABLE', 'Responsable'),
    ('SUPPLEANT', 'Suppléant'),
    ('PARTICIPANT', 'Participant') ON CONFLICT (code) DO NOTHING;
