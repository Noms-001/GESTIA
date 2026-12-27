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

-- Exemples pour le formulaire de création d'une activité
INSERT INTO type_activite (designation)
SELECT valeur.designation
FROM (
        VALUES ('Audit'),
            ('Étude'),
            ('Formation'),
            ('Inspection')
    ) AS valeur (designation)
WHERE NOT EXISTS (
        SELECT 1
        FROM type_activite
        WHERE type_activite.designation = valeur.designation
    );
INSERT INTO site (nom)
SELECT valeur.nom
FROM (
        VALUES ('Site A'),
            ('Site B')
    ) AS valeur (nom)
WHERE NOT EXISTS (
        SELECT 1
        FROM site
        WHERE site.nom = valeur.nom
    );
-- Indicateurs fictifs
INSERT INTO indicateur (code, designation, type_indicateur)
VALUES (
        'IND-001',
        'Taux de réalisation des activités planifiées',
        'PERFORMANCE'
    ),
    (
        'IND-002',
        'Taux de conformité des procédures',
        'PERFORMANCE'
    ),
    (
        'IND-003',
        'Taux de disponibilité des équipements de sécurité',
        'PERFORMANCE'
    ),
    (
        'IND-004',
        'Nombre d''agents formés',
        'PERFORMANCE'
    ),
    (
        'IND-005',
        'Nombre d''incidents de sécurité',
        'RISQUE'
    ),
    (
        'IND-006',
        'Nombre d''accès non autorisés',
        'RISQUE'
    ),
    (
        'IND-007',
        'Nombre de pannes des systèmes de sécurité',
        'RISQUE'
    ),
    (
        'IND-008',
        'Nombre de non-conformités non corrigées',
        'RISQUE'
    ) ON CONFLICT (code) DO NOTHING;
-- TEST001 a un service, TEST003 n'a que son département : il choisit le service de l'activité
UPDATE utilisateur
SET id_departement = departement.id_departement,
    id_service = (
        SELECT service.id_service
        FROM service
        WHERE service.nom = 'Gestion des procédures'
            AND service.id_departement = departement.id_departement
    )
FROM departement
WHERE departement.code = 'TSS'
    AND utilisateur.matricule = 'TEST001'
    AND utilisateur.id_departement IS NULL;
UPDATE utilisateur
SET id_departement = departement.id_departement
FROM departement
WHERE departement.code = 'TSS'
    AND utilisateur.matricule = 'TEST003'
    AND utilisateur.id_departement IS NULL;
-- Activités fictives, dans tous les statuts de suivi, numérotées comme le fait l'application
DO $$
DECLARE v_annee INTEGER := extract(year FROM CURRENT_DATE);
v_service RECORD;
v_objectif INTEGER;
v_createur INTEGER;
v_activite INTEGER;
v_numero INTEGER;
v_pta BOOLEAN;
v_code VARCHAR(20);
v_debut DATE;
v_statuts TEXT [] := ARRAY ['NON_COMMENCEE', 'EN_COURS', 'TERMINEE', 'ANNULEE', 'SUSPENDUE', 'REPORTEE'];
v_priorites TEXT [] := ARRAY ['NORMALE', 'HAUTE', 'FAIBLE', 'CRITIQUE', 'NORMALE'];
BEGIN IF EXISTS (
    SELECT 1
    FROM activite
    WHERE designation LIKE 'Exemple %'
) THEN RETURN;
END IF;
SELECT id_utilisateur INTO v_createur
FROM utilisateur
WHERE matricule = 'TEST001';
FOR v_service IN
SELECT s.id_service,
    d.id_departement,
    d.code
FROM service s
    JOIN departement d USING (id_departement)
WHERE (d.code, s.nom) IN (('TSS', 'Gestion des procédures'), ('DSI', 'Développement')) LOOP
INSERT INTO code_sequence (cle, dernier_numero)
VALUES (format('OBJECTIF-%s-%s', v_service.id_departement, v_annee), 1) ON CONFLICT (cle) DO
UPDATE
SET dernier_numero = code_sequence.dernier_numero + 1
RETURNING dernier_numero INTO v_numero;
INSERT INTO objectif_specifique (id_departement, code, designation, annee)
VALUES (
        v_service.id_departement,
        format('DTS%s/%s', v_service.code, v_numero),
        'Exemple d''objectif spécifique',
        v_annee
    )
RETURNING id_objectif_specifique INTO v_objectif;
FOREACH v_pta IN ARRAY ARRAY [TRUE, FALSE] LOOP FOR i IN 1..24 LOOP
INSERT INTO code_sequence (cle, dernier_numero)
VALUES (
        CASE
            WHEN v_pta THEN format('ACTIVITE-PTA-%s-%s', v_service.id_service, v_objectif)
            ELSE format('ACTIVITE-%s-%s', v_service.id_service, v_annee)
        END,
        1
    ) ON CONFLICT (cle) DO
UPDATE
SET dernier_numero = code_sequence.dernier_numero + 1
RETURNING dernier_numero INTO v_numero;
v_code := 'A-' || v_annee || CASE
    WHEN v_pta THEN (
        SELECT '-' || lpad(split_part(code, '/', 2), 3, '0')
        FROM objectif_specifique
        WHERE id_objectif_specifique = v_objectif
    )
    ELSE ''
END || '-' || lpad(v_numero::TEXT, 3, '0');
v_debut := make_date(v_annee, 1 + i % 12, 1);
INSERT INTO activite (
        code,
        reference,
        designation,
        pta,
        date_debut_prevue,
        date_fin_prevue,
        id_objectif_specifique,
        id_type_activite,
        id_priorite,
        id_service
    )
VALUES (
        v_code,
        CASE
            WHEN v_pta THEN (
                SELECT code || '_' || v_numero
                FROM objectif_specifique
                WHERE id_objectif_specifique = v_objectif
            )
        END,
        format('Exemple d''activité %s %s', CASE WHEN v_pta THEN 'PTA' ELSE 'hors PTA' END, i),
        v_pta,
        v_debut,
        v_debut + 6 + CASE WHEN i = 24 THEN 77 ELSE 0 END,
        CASE WHEN v_pta THEN v_objectif END,
        (
            SELECT id_type_activite
            FROM type_activite
            ORDER BY id_type_activite
            LIMIT 1 OFFSET i % 4
        ), (
            SELECT id_priorite
            FROM priorite
            WHERE code = v_priorites [1 + i % 5]
        ),
        v_service.id_service
    )
RETURNING id_activite INTO v_activite;
-- La dernière a 12 sous-activités, pour voir leur pagination
FOR j IN 1..CASE WHEN i = 24 THEN 12 ELSE 1 END LOOP
INSERT INTO activite (
        id_activite_parent,
        code,
        designation,
        pta,
        date_debut_prevue,
        date_fin_prevue,
        id_service
    )
VALUES (
        v_activite,
        'S' || v_code || '-' || lpad(j::TEXT, 3, '0'),
        'Exemple de sous-activité ' || j,
        v_pta,
        v_debut + 7 * (j - 1),
        v_debut + 7 * (j - 1) + 6,
        v_service.id_service
    );
END LOOP;
INSERT INTO code_sequence (cle, dernier_numero)
VALUES ('SOUS-ACTIVITE-' || v_activite, CASE WHEN i = 24 THEN 12 ELSE 1 END);
INSERT INTO historique_activite (id_activite, id_utilisateur, id_statut)
SELECT v_activite,
    v_createur,
    statut.id_statut
FROM unnest(ARRAY ['BROUILLON', v_statuts [1 + i % 6]]) WITH ORDINALITY AS etape (code, rang)
    JOIN statut ON statut.code = etape.code
ORDER BY etape.rang;
END LOOP;
END LOOP;
END LOOP;
END;
$$;
-- ============================================================
-- CIRCUIT DE VALIDATION FICTIF
-- TEST001 crée ; TEST004, TEST005 puis TEST006 valident.
-- ============================================================
INSERT INTO poste (nom)
SELECT valeur.nom
FROM (
        VALUES ('Chef de département'),
            ('Directeur')
    ) AS valeur (nom)
WHERE NOT EXISTS (
        SELECT 1
        FROM poste
        WHERE poste.nom = valeur.nom
    );
INSERT INTO utilisateur (
        matricule,
        nom,
        prenom,
        email,
        mot_de_passe,
        id_poste,
        id_departement,
        id_service
    )
SELECT compte.matricule,
    'Test',
    compte.prenom,
    compte.email,
    '$2a$10$QLjQ73rrt8u/PsFNNXZOv.E2Df//wI3l5E/5Tnz3xbZXmZ6avYAwW',
    (
        SELECT min(id_poste)
        FROM poste
        WHERE nom = compte.poste
    ),
    departement.id_departement,
    service.id_service
FROM (
        VALUES (
                'TEST004',
                'Responsable',
                'test.responsable@example.com',
                'Responsable de service',
                'TSS',
                'Gestion des procédures'
            ),
            (
                'TEST005',
                'Chef',
                'test.chef@example.com',
                'Chef de département',
                'TSS',
                NULL
            ),
            (
                'TEST006',
                'Directeur',
                'test.directeur@example.com',
                'Directeur',
                NULL,
                NULL
            )
    ) AS compte (matricule, prenom, email, poste, departement, service)
    LEFT JOIN departement ON departement.code = compte.departement
    LEFT JOIN service ON service.nom = compte.service
    AND service.id_departement = departement.id_departement ON CONFLICT (matricule) DO NOTHING;
INSERT INTO "procedure" (designation)
SELECT 'Validation d''une activité'
WHERE NOT EXISTS (
        SELECT 1
        FROM "procedure"
    );
INSERT INTO etape_validation (designation, niveau, retour, id_procedure)
SELECT etape.designation,
    etape.niveau,
    etape.retour,
    "procedure".id_procedure
FROM (
        VALUES ('Responsable de service', 1, TRUE),
            ('Chef de département', 2, TRUE),
            ('Directeur', 3, FALSE)
    ) AS etape (designation, niveau, retour)
    JOIN "procedure" ON "procedure".designation = 'Validation d''une activité' ON CONFLICT (id_procedure, niveau) DO NOTHING;
INSERT INTO etape_validation_decideur (id_etape_validation, id_poste)
SELECT etape_validation.id_etape_validation,
    min(poste.id_poste)
FROM etape_validation
    JOIN "procedure" USING (id_procedure)
    JOIN poste ON poste.nom = etape_validation.designation
WHERE "procedure".designation = 'Validation d''une activité'
GROUP BY etape_validation.id_etape_validation ON CONFLICT DO NOTHING;
