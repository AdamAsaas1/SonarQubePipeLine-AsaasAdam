package ma.emsi.devops.vulnapp;

/**
 * Point d'entree : petite demonstration des failles du projet.
 */
public class App {

    public static void main(String[] args) throws Exception {
        UserRepository repo = new UserRepository();
        repo.addUser("adam", SecurityUtils.hashPassword("secret"), "admin");
        repo.addUser("sara", SecurityUtils.hashPassword("azerty"), "user");

        System.out.println("VulnApp - TP SonarQube - Adam Asaas");
        System.out.println("Utilisateurs en base : " + repo.count());

        // Demonstration de l'injection SQL : connexion sans connaitre le mot de passe
        boolean bypass = repo.login("adam' --", "nimporte");
        System.out.println("Connexion avec l'injection \"adam' --\" : " + (bypass ? "REUSSIE (faille !)" : "refusee"));

        // Demonstration du XSS
        HtmlRenderer html = new HtmlRenderer();
        System.out.println(html.welcomePage("<script>alert('XSS')</script>"));

        System.out.println("Jeton de session (previsible) : " + SecurityUtils.generateSessionToken());
    }
}
