package serveur.security;

import at.favre.lib.crypto.bcrypt.BCrypt;

/**
 * Hashage sécurisé des mots de passe.
 * CORRECTIONS :
 *  - SHA-256 simple (vulnérable aux rainbow tables) → BCrypt
 *  - BCrypt est le standard recommandé, utilisé dans le schéma SQL (commentaire bcrypt)
 *  - Le coût (cost=12) correspond aux hash de test dans le SQL :
 *    '$2a$12$R9h/cIPz0gi...' (préfixe $2a$12$)
 */
public class PasswordHasher {

    private static final int BCRYPT_COST = 12;

    // ─── Hasher un mot de passe ───────────────────────────────────
    public static String hash(String password) {
        return BCrypt.withDefaults().hashToString(BCRYPT_COST, password.toCharArray());
    }

    // ─── Vérifier un mot de passe contre son hash ─────────────────
    public static boolean verify(String password, String hash) {
        BCrypt.Result result = BCrypt.verifyer().verify(password.toCharArray(), hash);
        return result.verified;
    }
}