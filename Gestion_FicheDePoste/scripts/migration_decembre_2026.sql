-- Migration de la base gestion_fichedeposte (décembre 2026)
-- 1) Désactivation des comptes : un compte n'est plus supprimé, il est désactivé.
ALTER TABLE `utilisateur` ADD COLUMN `actif` BOOLEAN NOT NULL DEFAULT TRUE;

-- 2) Statut « Soumise » : aucune modification de structure.
--    Le statut est stocké en texte dans ficheposte.statut (varchar(20)) ;
--    la nouvelle valeur « Soumise » y tient sans changement.
--    Les nouveaux types d'audit (SUBMIT_FICHE, USER_DISABLED, USER_ENABLED)
--    tiennent dans audit.action (varchar(50)).
