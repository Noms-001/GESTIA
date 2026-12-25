-- ============================================================
-- COMPTES DE TEST : DEVELOPPEMENT UNIQUEMENT
-- Ne jamais charger ce fichier en production.
-- Mot de passe des comptes : Gestia@2026
-- ============================================================
INSERT INTO poste (nom)
SELECT 'Poste de test'
WHERE NOT EXISTS (
        SELECT 1
        FROM poste
        WHERE nom = 'Poste de test'
    );
INSERT INTO utilisateur (matricule, nom, prenom, email, mot_de_passe, actif, id_poste)
SELECT compte.matricule,
    compte.nom,
    compte.prenom,
    compte.email,
    '$2a$10$QLjQ73rrt8u/PsFNNXZOv.E2Df//wI3l5E/5Tnz3xbZXmZ6avYAwW',
    compte.actif,
    (
        SELECT min(id_poste)
        FROM poste
        WHERE nom = 'Poste de test'
    )
FROM (
        VALUES ('TEST001', 'Test', 'Actif', 'test.actif@example.com', TRUE),
            ('TEST002', 'Test', 'Inactif', 'test.inactif@example.com', FALSE),
            ('TEST003', 'Test', 'Second', 'test.second@example.com', TRUE)
    ) AS compte (matricule, nom, prenom, email, actif) ON CONFLICT (matricule) DO NOTHING;
-- Listes de choix du formulaire de création d'un utilisateur
INSERT INTO poste (nom)
SELECT valeur.nom
FROM (
        VALUES ('Responsable de service'),
            ('Agent')
    ) AS valeur (nom)
WHERE NOT EXISTS (
        SELECT 1
        FROM poste
        WHERE poste.nom = valeur.nom
    );
INSERT INTO departement (code, nom)
VALUES ('DSI', 'Systèmes d''information'),
    ('DRH', 'Ressources humaines') ON CONFLICT (code) DO NOTHING;
INSERT INTO service (nom, id_departement)
SELECT valeur.nom,
    departement.id_departement
FROM (
        VALUES ('Développement', 'DSI'),
            ('Support', 'DSI'),
            ('Recrutement', 'DRH')
    ) AS valeur (nom, code)
    JOIN departement ON departement.code = valeur.code
WHERE NOT EXISTS (
        SELECT 1
        FROM service
        WHERE service.nom = valeur.nom
            AND service.id_departement = departement.id_departement
    );
