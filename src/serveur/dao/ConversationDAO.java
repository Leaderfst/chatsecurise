package serveur.dao;

/**
 * SUPPRIMÉ — Ce DAO ne correspond à aucune table du schéma SQL.
 *
 * Le schéma SQL ne contient PAS de table 'conversations'.
 * Les conversations sont représentées par la vue vw_conversations
 * construite à partir de la table MESSAGE.
 *
 * REMPLACEMENT :
 *  - Pour lister les conversations : MessageDAO.getConversation(userId1, userId2)
 *  - La vue vw_conversations en PostgreSQL fait ce travail côté base
 *
 * Cette classe est conservée vide pour éviter des erreurs de compilation.
 * Elle peut être supprimée du projet.
 */
@Deprecated
public class ConversationDAO {
    // Voir MessageDAO pour les opérations sur les conversations
}