package ma.emsi.devops.vulnapp;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Acces aux utilisateurs dans une base H2 en memoire.
 * ATTENTION : classe volontairement vulnerable (TP SonarQube).
 */
public class UserRepository {

    // VULN (S2068) : identifiants de base de donnees codes en dur
    private static final String DB_URL = "jdbc:h2:mem:vulnapp;DB_CLOSE_DELAY=-1";
    private static final String DB_USER = "admin";
    private static final String DB_PASSWORD = "Admin@2026!";

    private Connection connection;

    public UserRepository() {
        try {
            connection = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
            Statement st = connection.createStatement(); // VULN : Statement jamais ferme (fuite de ressource)
            st.execute("CREATE TABLE IF NOT EXISTS users(id INT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(50), password VARCHAR(100), role VARCHAR(20))");
        } catch (SQLException e) {
            e.printStackTrace(); // VULN : mauvaise pratique, trace affichee au lieu d'etre journalisee
        }
    }

    /** VULN (Injection SQL) : la requete est construite par concatenation de l'entree utilisateur. */
    public void addUser(String username, String password, String role) throws SQLException {
        Statement st = connection.createStatement();
        st.executeUpdate("INSERT INTO users(username, password, role) VALUES ('" + username + "', '" + password + "', '" + role + "')");
    }

    /** VULN (Injection SQL) : ' OR '1'='1 permet de contourner l'authentification. */
    public boolean login(String username, String password) throws SQLException {
        Statement st = connection.createStatement();
        String sql = "SELECT * FROM users WHERE username = '" + username + "' AND password = '" + password + "'";
        ResultSet rs = st.executeQuery(sql);
        return rs.next();
    }

    /** VULN (Injection SQL) : recherche avec LIKE construite par concatenation. */
    public List<String> search(String keyword) throws SQLException {
        List<String> result = new ArrayList<>();
        Statement st = connection.createStatement();
        ResultSet rs = st.executeQuery("SELECT username FROM users WHERE username LIKE '%" + keyword + "%'");
        while (rs.next()) {
            result.add(rs.getString("username"));
        }
        return result;
    }

    public int count() throws SQLException {
        Statement st = connection.createStatement();
        ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users");
        rs.next();
        return rs.getInt(1);
    }
}
