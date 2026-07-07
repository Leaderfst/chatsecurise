package commun.model;

import java.time.LocalDateTime;

/**
 * Modèle Message aligné sur la table MESSAGE (PostgreSQL).
 * CORRECTIONS :
 *  - sender/receiver sont des int (ID FK) et non des String
 *  - Ajout : messageId, receiverId, iv, signature, isRead
 *  - Ajout : deletedBySender, deletedByReceiver (suppression logique)
 *  - encryptedContent remplace content (le contenu est toujours chiffré)
 *  - Suppression du champ boolean encrypted (redondant : toujours true)
 */
public class Message {

    private int           messageId;
    private int           senderId;
    private int           receiverId;
    private String        encryptedContent;  // Chiffré AES-256-GCM, tag inclus (Base64)
    private String        iv;                // Nonce GCM 12 octets (hex)
    private String        signature;         // Signature RSA-SHA256 (Base64)
    private LocalDateTime createdAt;
    private boolean       isRead;
    private boolean       deletedBySender;
    private boolean       deletedByReceiver;

    // Constructeur pour envoi d'un nouveau message
    public Message(int senderId, int receiverId,
                   String encryptedContent, String iv, String signature) {
        this.senderId         = senderId;
        this.receiverId       = receiverId;
        this.encryptedContent = encryptedContent;
        this.iv               = iv;
        this.signature        = signature;
        this.createdAt        = LocalDateTime.now();
        this.isRead           = false;
        this.deletedBySender  = false;
        this.deletedByReceiver= false;
    }

    // Constructeur complet (lecture depuis DB)
    public Message(int messageId, int senderId, int receiverId,
                   String encryptedContent, String iv, String signature,
                   LocalDateTime createdAt, boolean isRead,
                   boolean deletedBySender, boolean deletedByReceiver) {
        this.messageId        = messageId;
        this.senderId         = senderId;
        this.receiverId       = receiverId;
        this.encryptedContent = encryptedContent;
        this.iv               = iv;
        this.signature        = signature;
        this.createdAt        = createdAt;
        this.isRead           = isRead;
        this.deletedBySender  = deletedBySender;
        this.deletedByReceiver= deletedByReceiver;
    }

    // ─── Getters / Setters ───────────────────────────────────────
    public int    getMessageId()               { return messageId; }
    public void   setMessageId(int id)         { this.messageId = id; }

    public int    getSenderId()                { return senderId; }
    public int    getReceiverId()              { return receiverId; }

    public String getEncryptedContent()        { return encryptedContent; }
    public String getIv()                      { return iv; }
    public String getSignature()               { return signature; }

    public LocalDateTime getCreatedAt()        { return createdAt; }

    public boolean isRead()                    { return isRead; }
    public void    setRead(boolean r)          { this.isRead = r; }

    public boolean isDeletedBySender()         { return deletedBySender; }
    public void    setDeletedBySender(boolean d){ this.deletedBySender = d; }

    public boolean isDeletedByReceiver()       { return deletedByReceiver; }
    public void    setDeletedByReceiver(boolean d){ this.deletedByReceiver = d; }

    @Override
    public String toString() {
        return "Message{id=" + messageId + ", from=" + senderId
                + ", to=" + receiverId + ", at=" + createdAt + "}";
    }
}