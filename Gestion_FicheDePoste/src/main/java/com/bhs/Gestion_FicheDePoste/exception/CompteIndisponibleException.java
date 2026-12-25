package com.bhs.Gestion_FicheDePoste.exception;

/** Connexion refusée : compte désactivé ou temporairement bloqué après trop d'échecs. */
public class CompteIndisponibleException extends RuntimeException {
    public CompteIndisponibleException(String message) { super(message); }
}
