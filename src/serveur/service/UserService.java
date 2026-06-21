package serveur.service;


import commun.model.UserStore;

public class UserService {

    // 🔍 vérifier si user existe
    public static boolean exists(String username) {
        return UserStore.userExists(username);
    }

    // 👤 récupérer profil
    public static String getProfile(String username) {
        return UserStore.getProfile(username);
    }

    // ✏️ modifier profil
    public static void updateProfile(String username, String bio) {
        UserStore.updateProfile(username, bio);
    }
}
