package tests;


import commun.model.UserStore;
import serveur.util.LoggerUtil;
import service.AuthService;
import util.LoggerUtil;

public class AuthTest {

    public static void main(String[] args) {

        LoggerUtil LoggerUtil = null;
        serveur.util.LoggerUtil.log("TEST AUTH START");

        // 🔐 test inscription
        UserStore AuthService = null;
        boolean register = UserStore.register("alice", "1234");

        System.out.println("Register result: " + register);

        // 🔓 test login correct
        boolean login1 = UserStore.login("alice", "1234");
        System.out.println("Login correct: " + login1);

        // ❌ test login incorrect
        boolean login2 = UserStore.login("alice", "wrong");
        System.out.println("Login incorrect: " + login2);

        serveur.util.LoggerUtil.log("TEST AUTH END");
    }
}
