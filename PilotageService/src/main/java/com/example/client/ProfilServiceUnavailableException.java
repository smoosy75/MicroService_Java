package com.example.client;

/**
 * Levée par {@link ProfilServiceClient} quand ProfilService répond en erreur (hors 404)
 * ou est injoignable, pour distinguer ce cas de l'absence légitime de profil.
 */
public class ProfilServiceUnavailableException extends RuntimeException {

    public ProfilServiceUnavailableException(Long playerId, Throwable cause) {
        super("Service Profil injoignable pour le joueur " + playerId, cause);
    }
}
