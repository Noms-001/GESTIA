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
    ) ON CONFLICT (code) DO NOTHING;
INSERT INTO type_token (code, libelle, description)
VALUES (
        'REFRESH',
        'Jeton de renouvellement',
        'Permet de renouveler le JWT d''accès sans ressaisir le mot de passe.'
    ) ON CONFLICT (code) DO NOTHING;
