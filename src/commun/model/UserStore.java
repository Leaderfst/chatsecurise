package commun.model;

/**
 * SUPPRIMÉ — Ce fichier ne doit plus être utilisé.
 *
 * UserStore stockait les utilisateurs dans une HashMap en mémoire
 * (données perdues à chaque redémarrage, pas de sécurité, pas de persistance).
 *
 * REMPLACEMENT :
 *  - Authentification  → serveur.service.AuthService
 *  - Accès utilisateurs → serveur.repository.UserRepository
 *  - Persistence       → table UTILISATEUR (PostgreSQL)
 *
 * Cette classe est conservée vide pour éviter des erreurs de compilation
 * si des imports résiduels existent. Retirez-la après avoir mis à jour
 * tous les fichiers qui l'importaient.
 */
@Deprecated
public class UserStore {
    private UserStore() {
        throw new UnsupportedOperationException(
                "UserStore est obsolète. Utilisez serveur.service.AuthService.");
    }
}