package ma.emsi.devops.vulnapp;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Tests unitaires : ils prouvent que le projet compile et fonctionne,
 * et que les failles sont bien exploitables (ce que SonarQube doit signaler).
 */
public class VulnAppTest {

    @Test
    public void loginNormalFonctionne() throws Exception {
        UserRepository repo = new UserRepository();
        repo.addUser("test1", "pwd1", "user");
        assertTrue(repo.login("test1", "pwd1"));
        assertFalse(repo.login("test1", "mauvais"));
    }

    @Test
    public void injectionSqlContourneLeLogin() throws Exception {
        UserRepository repo = new UserRepository();
        repo.addUser("victime", "motdepasse", "user");
        // ' OR '1'='1 : la faille est exploitable
        assertTrue(repo.login("x", "' OR '1'='1"));
    }

    @Test
    public void rechercheRetourneLesUtilisateurs() throws Exception {
        UserRepository repo = new UserRepository();
        repo.addUser("recherche_ok", "p", "user");
        assertTrue(repo.search("recherche").contains("recherche_ok"));
    }

    @Test
    public void xssNonEchappe() {
        HtmlRenderer html = new HtmlRenderer();
        String page = html.welcomePage("<script>alert(1)</script>");
        assertTrue(page.contains("<script>"));
        assertTrue(html.commentBlock("a", "<img src=x onerror=alert(1)>").contains("onerror"));
        assertTrue(html.backLink("javascript:alert(1)").contains("javascript:"));
    }

    @Test
    public void hashMd5() {
        assertEquals("5ebe2294ecd0e0f08eab7690d2a6ee69", SecurityUtils.hashPassword("secret"));
        assertFalse(SecurityUtils.generateSessionToken().isEmpty());
    }

    @Test
    public void roleAdmin() {
        assertTrue(SecurityUtils.isAdmin("admin"));
        assertFalse(SecurityUtils.isAdmin("user"));
    }
}
