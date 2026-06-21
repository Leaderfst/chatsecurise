package commun.model;

import java.util.HashMap;

public class UserStore {
    public static HashMap<String, String> users = new HashMap<>();
    public static HashMap<String, String> profiles = new HashMap<>();

    static {
        users.put("admin", "admin");
        profiles.put("admin", "Je suis admin");
    }

    public static boolean register(String username, String password) {
        if (users.containsKey(username)) return false;
        users.put(username, password);
        profiles.put(username, "Aucune bio");
        return true;
    }

    public static boolean login(String username, String password) {
        return users.containsKey(username) && users.get(username).equals(password);
    }

    public static String getProfile(String username) {
        return profiles.get(username);
    }

    public static void updateProfile(String username, String bio) {
        profiles.put(username, bio);
    }

    public static boolean userExists(String username) {
        return users.containsKey(username);
    }
}
