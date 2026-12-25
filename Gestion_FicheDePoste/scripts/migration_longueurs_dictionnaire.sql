-- =====================================================================
-- Migration : alignement des longueurs de colonnes sur le dictionnaire
-- des données du mémoire (remarque de l'encadreur).
-- Base : gestion_fichedeposte (MySQL)
--
-- POURQUOI CE SCRIPT ?
-- Avec spring.jpa.hibernate.ddl-auto=update, Hibernate ajoute les
-- nouvelles colonnes mais ne réduit JAMAIS la taille d'une colonne
-- existante. Il faut donc appliquer ces changements à la main, UNE fois.
--
-- MODE D'EMPLOI (phpMyAdmin > base gestion_fichedeposte > onglet SQL)
--   1. Faire une sauvegarde : Exporter > SQL.
--   2. Exécuter la PARTIE 1 : chaque ligne doit afficher 0.
--      Si une ligne affiche plus que 0, des données dépassent la nouvelle
--      taille : les raccourcir avant de continuer.
--   3. Exécuter la PARTIE 2.
-- =====================================================================

-- ---------------------------------------------------------------------
-- PARTIE 1 : vérification (chaque résultat doit valoir 0)
-- ---------------------------------------------------------------------
SELECT 'utilisateur' AS table_verifiee, COUNT(*) AS lignes_trop_longues FROM utilisateur
 WHERE CHAR_LENGTH(username) > 30 OR CHAR_LENGTH(email) > 50 OR CHAR_LENGTH(password) > 60
UNION ALL
SELECT 'role', COUNT(*) FROM role WHERE CHAR_LENGTH(role_name) > 20
UNION ALL
SELECT 'ficheposte', COUNT(*) FROM ficheposte
 WHERE CHAR_LENGTH(mission_principale) > 500
    OR CHAR_LENGTH(activites_detaillees) > 1000 OR CHAR_LENGTH(responsabilites) > 1000
    OR CHAR_LENGTH(competences_techniques) > 1000 OR CHAR_LENGTH(competences_comportementales) > 1000
    OR CHAR_LENGTH(niveau_etudes) > 50 OR CHAR_LENGTH(experience_minimale) > 50
    OR CHAR_LENGTH(certifications) > 255 OR CHAR_LENGTH(kpis) > 255 OR CHAR_LENGTH(risques) > 255
    OR CHAR_LENGTH(motif_refus) > 255
UNION ALL
SELECT 'fiche_poste_version', COUNT(*) FROM fiche_poste_version
 WHERE CHAR_LENGTH(mission_principale) > 500
    OR CHAR_LENGTH(activites_detaillees) > 1000 OR CHAR_LENGTH(responsabilites) > 1000
    OR CHAR_LENGTH(competences_techniques) > 1000 OR CHAR_LENGTH(competences_comportementales) > 1000
    OR CHAR_LENGTH(niveau_etudes) > 50 OR CHAR_LENGTH(experience_minimale) > 50
    OR CHAR_LENGTH(certifications) > 255 OR CHAR_LENGTH(kpis) > 255 OR CHAR_LENGTH(risques) > 255
    OR CHAR_LENGTH(motif_modification) > 255
UNION ALL
SELECT 'audit', COUNT(*) FROM audit WHERE CHAR_LENGTH(details) > 255;

-- ---------------------------------------------------------------------
-- PARTIE 2 : modification des colonnes
-- ---------------------------------------------------------------------
ALTER TABLE utilisateur
  MODIFY username VARCHAR(30)  NOT NULL,
  MODIFY email    VARCHAR(50)  NOT NULL,
  MODIFY password VARCHAR(60)  NOT NULL;

ALTER TABLE role
  MODIFY role_name VARCHAR(20) NOT NULL;

ALTER TABLE ficheposte
  MODIFY mission_principale           VARCHAR(500),
  MODIFY activites_detaillees         VARCHAR(1000),
  MODIFY responsabilites              VARCHAR(1000),
  MODIFY competences_techniques       VARCHAR(1000),
  MODIFY competences_comportementales VARCHAR(1000),
  MODIFY niveau_etudes                VARCHAR(50),
  MODIFY experience_minimale          VARCHAR(50),
  MODIFY certifications               VARCHAR(255),
  MODIFY kpis                         VARCHAR(255),
  MODIFY risques                      VARCHAR(255),
  MODIFY motif_refus                  VARCHAR(255);

ALTER TABLE fiche_poste_version
  MODIFY mission_principale           VARCHAR(500),
  MODIFY activites_detaillees         VARCHAR(1000),
  MODIFY responsabilites              VARCHAR(1000),
  MODIFY competences_techniques       VARCHAR(1000),
  MODIFY competences_comportementales VARCHAR(1000),
  MODIFY niveau_etudes                VARCHAR(50),
  MODIFY experience_minimale          VARCHAR(50),
  MODIFY certifications               VARCHAR(255),
  MODIFY kpis                         VARCHAR(255),
  MODIFY risques                      VARCHAR(255),
  MODIFY motif_modification           VARCHAR(255);

ALTER TABLE audit
  MODIFY details VARCHAR(255);
