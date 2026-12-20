package ma.emsi.devops.vulnapp;

/**
 * Generation de pages HTML.
 * ATTENTION : classe volontairement vulnerable (TP SonarQube).
 */
public class HtmlRenderer {

    /** VULN (XSS reflechi) : le nom saisi est insere tel quel dans la page. */
    public String welcomePage(String name) {
        return "<html><body><h1>Bienvenue " + name + " !</h1></body></html>";
    }

    /** VULN (XSS stocke) : un commentaire contenant <script> sera execute par le navigateur. */
    public String commentBlock(String author, String comment) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div class='comment'>");
        sb.append("<b>").append(author).append("</b> : ");
        sb.append(comment);
        sb.append("</div>");
        return sb.toString();
    }

    /** VULN (redirection ouverte / injection de lien) : l'URL n'est pas validee. */
    public String backLink(String url) {
        return "<a href=\"" + url + "\">Retour</a>";
    }
}
