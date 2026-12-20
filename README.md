# TP Intégration SonarQube – Adam Asaas

**EMSI Tanger · 5DDSIT · Élément de module DevOps · Pr. Kouissi Mohamed**

Ce dépôt contient une petite application Java (Maven), **VulnApp**, qui contient des **vulnérabilités volontaires** : injections SQL, XSS, secrets écrits en dur, cryptographie faible, injection de commande et mauvaises pratiques. Un pipeline Jenkins compile et teste le projet, lance une **analyse SAST avec SonarQube** (exécuté dans Docker), puis attend le verdict du **Quality Gate**. Si le Quality Gate échoue, le build passe en **UNSTABLE**.

- Branche du TP : **`SonarQubePipeLine-AsaasAdam`**
- Rapport : [`Rapport-SonarQubePipeLine-AsaasAdam.pdf`](Rapport-SonarQubePipeLine-AsaasAdam.pdf)

## Contenu du dépôt

```
SonarQubePipeLine-AsaasAdam/
├── Jenkinsfile                      # Build & Tests -> Analyse SonarQube -> Quality Gate -> Archive
├── app/
│   ├── pom.xml                      # Java 17, H2, JUnit 4, JaCoCo (couverture envoyée à SonarQube)
│   └── src/
│       ├── main/java/ma/emsi/devops/vulnapp/
│       │   ├── App.java             # démonstration des failles
│       │   ├── UserRepository.java  # injections SQL, identifiants en dur, ressources non fermées
│       │   ├── HtmlRenderer.java    # XSS réfléchi / stocké, lien non validé
│       │   └── SecurityUtils.java   # MD5, Random, clé secrète en dur, injection de commande, == sur String
│       └── test/java/.../VulnAppTest.java   # 6 tests (prouvent aussi que les failles sont exploitables)
├── captures/
└── Rapport-SonarQubePipeLine-AsaasAdam.pdf
```

## Vulnérabilités volontaires

| Fichier | Faille | Exemple |
|---|---|---|
| `UserRepository` | **Injection SQL** (login, insert, recherche) | `"... WHERE username = '" + username + "' AND password = '" + password + "'"` → `' OR '1'='1` contourne le login |
| `UserRepository` | Identifiants de base de données en dur | `DB_PASSWORD = "Admin@2026!"` |
| `UserRepository` | Ressources non fermées, `printStackTrace()` | `Statement` jamais fermé |
| `HtmlRenderer` | **XSS** réfléchi et stocké, lien non validé | `"<h1>Bienvenue " + name + "</h1>"` |
| `SecurityUtils` | Cryptographie faible | `MessageDigest.getInstance("MD5")`, `new Random()` pour les jetons |
| `SecurityUtils` | **Injection de commande** | `sh -c "ping -c 1 " + host` |
| `SecurityUtils` | Secret en dur, `==` sur des `String` | `API_SECRET_KEY = "..."`, `role == "admin"` |

## Environnement

| Élément | Version / valeur |
|---|---|
| SonarQube | **9.9.8 LTS Community**, conteneur Docker `sonarqube:lts-community` (port 9000) |
| Jenkins | 2.528.2 (conteneur Docker), plugin **SonarQube Scanner** |
| Agent du pipeline | image `my-maven-git` (Maven 3.9.9, Java 17, Git) |
| Scanner | `sonar-maven-plugin` 3.11.0.3922 ; couverture JaCoCo 0.8.12 |

## Mise en place

### 1. SonarQube dans Docker
```bash
docker run -d --name sonarqube -p 9000:9000 sonarqube:lts-community
```
- Première connexion `admin` / `admin`, puis changement du mot de passe.
- **My Account → Security** : génération d'un token `jenkins` (User Token).
- **Administration → Webhooks** : webhook `Jenkins` → `http://host.docker.internal:8080/sonarqube-webhook/`. SonarQube prévient ainsi Jenkins à la fin de l'analyse, ce qui permet au pipeline d'attendre le Quality Gate.
- **Quality Gate `TP-SAST-AsaasAdam`**, associé au projet et appliqué à **tout le code** (Overall Code) :

  | Condition | Seuil d'échec |
  |---|---|
  | Vulnerabilities | > 0 |
  | Security Rating | pire que A |
  | Reliability Rating | pire que A |
  | Security Hotspots Reviewed | < 100 % |

  La gate par défaut « Sonar way » ne contrôle que le *nouveau code*. Sur la première analyse d'un projet, elle passe donc même si le code contient des failles : c'est ce qui s'est passé au build #2.

### 2. Jenkins
1. Plugin **SonarQube Scanner**.
2. Credential **Secret text** `sonar-token` (le token SonarQube).
3. **Administrer Jenkins → System → SonarQube servers** : nom `SonarQube`, URL `http://host.docker.internal:9000`, token `sonar-token`.
4. Job **SonarQubePipeLine-AsaasAdam** (Pipeline from SCM, branche `*/SonarQubePipeLine-AsaasAdam`).

`host.docker.internal` permet au conteneur Jenkins, et aux conteneurs agents lancés par le pipeline, de joindre SonarQube, qui tourne dans un autre conteneur sur la même machine.

## Le Jenkinsfile

```groovy
pipeline {
    agent { docker { image 'my-maven-git:latest'; args '-v maven-repo:/root/.m2' } }

    stages {
        stage('Checkout') { steps { deleteDir(); checkout scm } }

        stage('Build & Tests') {
            steps { dir('app') { sh 'mvn -B clean verify' } }        // compile + 6 tests + rapport JaCoCo
            post  { always { junit allowEmptyResults: true, testResults: 'app/target/surefire-reports/*.xml' } }
        }

        stage('Analyse SonarQube (SAST)') {
            steps {
                dir('app') {
                    withSonarQubeEnv('SonarQube') {                    // URL + token injectés par Jenkins
                        sh 'mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:3.11.0.3922:sonar -Dsonar.projectKey=SonarQubePipeLine-AsaasAdam'
                    }
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    script {
                        def qg = waitForQualityGate abortPipeline: false // attend le webhook de SonarQube
                        echo "Resultat du Quality Gate SonarQube : ${qg.status}"
                        if (qg.status != 'OK') {
                            unstable("Quality Gate en echec (${qg.status}) : vulnerabilites detectees par SonarQube")
                        }
                    }
                }
            }
        }

        stage('Archive') { steps { archiveArtifacts artifacts: 'app/target/*.jar', fingerprint: true } }
    }
}
```

## Résultats de l'analyse (build #3)

| Indicateur | Valeur |
|---|---|
| **Quality Gate** | **Failed** : 4 conditions en échec |
| Vulnérabilités | **1 BLOCKER** : mot de passe compromis (`java:S6437`, OWASP A2) |
| Bugs | 6 : 5 × `Statement` non fermé (BLOCKER), 1 × comparaison de `String` avec `==` |
| Security Hotspots | **8**, dont 3 **injections SQL** (HIGH), 1 mot de passe en dur (HIGH), 1 générateur aléatoire faible (MEDIUM), MD5, PATH de commande, mode debug (LOW) |
| Notes | Sécurité **E**, Fiabilité **E**, Maintenabilité A |
| Couverture (JaCoCo) | 57,1 % · 191 lignes de code |

## Captures d'exécution

### 1. Le job : #1 échec, #2 succès, #3 instable (Quality Gate « Failed »)
![Job](captures/01-job-builds.jpg)

### 2. Les stages du build #3 : l'analyse passe, le Quality Gate est orange
![Stages](captures/02-pipeline-stages.jpg)

### 3. Stage « Analyse SonarQube (SAST) » : exécution du scanner Maven
![Analyse](captures/03-stage-analyse-sonar.jpg)

### 4. Stage « Quality Gate » : statut ERROR, puis build UNSTABLE
![Quality Gate Jenkins](captures/04-stage-quality-gate.jpg)

### 5. Tableau de bord SonarQube : Quality Gate Failed (4 conditions sur tout le code)
![Dashboard](captures/05-sonar-quality-gate-failed.jpg)

### 6. Vulnérabilité BLOCKER et bugs détectés
![Issues](captures/06-sonar-vulnerabilites-bugs.jpg)

### 7. Security Hotspot : mot de passe écrit en dur
![Hotspot mot de passe](captures/07-hotspot-mot-de-passe.jpg)

### 8. Security Hotspot : injection SQL (requête construite par concaténation)
![Hotspot SQL](captures/08-hotspot-injection-sql.jpg)

## Problèmes rencontrés

1. **Push refusé par GitHub (Push Protection)** : la fausse clé secrète du code vulnérable ressemblait à une vraie clé Stripe (`sk_live_…`), et GitHub a bloqué le push. Je l'ai remplacée par une valeur neutre, toujours écrite en dur. Cela montre que GitHub fait lui-même une première détection de secrets.
2. **Build #1 en échec** : mauvaise version du `sonar-maven-plugin` (introuvable sur Maven Central). Corrigé en `3.11.0.3922`.
3. **Build #2 vert alors que le code est vulnérable** : la gate par défaut « Sonar way » ne regarde que le nouveau code. J'ai créé la gate `TP-SAST-AsaasAdam`, qui porte sur tout le code. Le build #3 a alors été bloqué (UNSTABLE).
4. **Limite de l'édition Community** : l'analyse de flux (*taint analysis*), qui suit une entrée utilisateur jusqu'à une requête SQL ou une page HTML, n'existe que dans les éditions payantes. Les injections SQL ressortent donc comme **Security Hotspots** à revoir, et les XSS de `HtmlRenderer` ne sont pas signalées. Les tests unitaires prouvent pourtant que ces failles sont exploitables.

## Corrections à apporter (pistes)

- Requêtes paramétrées : `PreparedStatement` avec `?`, au lieu de la concaténation.
- Échapper le HTML (par exemple OWASP Java Encoder), valider les URL.
- Secrets dans des variables d'environnement ou un coffre (credentials Jenkins, Vault).
- `BCrypt` ou `Argon2` pour les mots de passe, `SecureRandom` pour les jetons.
- `try-with-resources` pour les `Statement`/`ResultSet`, `equals()` pour les chaînes.
- Pas de `sh -c` avec une entrée utilisateur : `ProcessBuilder` avec arguments séparés et une liste blanche.
