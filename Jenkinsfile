// TP Integration SonarQube - Adam Asaas (EMSI Tanger, 5DDSIT)
// Pipeline CI : build + tests (JaCoCo) + analyse SAST SonarQube + Quality Gate.
// Prerequis Jenkins :
//   - plugin "SonarQube Scanner" ; serveur declare sous le nom "SonarQube"
//     (Administrer Jenkins > System > SonarQube servers) avec l'URL http://host.docker.internal:9000
//     et le credential "sonar-token" (Secret text).
//   - SonarQube lance via Docker :  docker run -d --name sonarqube -p 9000:9000 sonarqube:lts-community
//   - webhook SonarQube -> http://host.docker.internal:8080/sonarqube-webhook/ (pour le Quality Gate)

pipeline {
    agent {
        docker {
            image 'my-maven-git:latest'
            args '-v maven-repo:/root/.m2'
        }
    }

    stages {
        stage('Checkout') {
            steps {
                deleteDir()
                checkout scm
            }
        }

        stage('Build & Tests') {
            steps {
                dir('app') {
                    sh 'mvn -B clean verify'
                }
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'app/target/surefire-reports/*.xml'
                }
            }
        }

        stage('Analyse SonarQube (SAST)') {
            steps {
                dir('app') {
                    withSonarQubeEnv('SonarQube') {
                        sh 'mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:3.11.0.3922:sonar -Dsonar.projectKey=SonarQubePipeLine-AsaasAdam'
                    }
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    // Le projet contient des failles volontaires : on affiche le resultat
                    // du Quality Gate sans bloquer le pipeline (abortPipeline: false).
                    script {
                        def qg = waitForQualityGate abortPipeline: false
                        echo "Resultat du Quality Gate SonarQube : ${qg.status}"
                        if (qg.status != 'OK') {
                            unstable("Quality Gate en echec (${qg.status}) : vulnerabilites detectees par SonarQube")
                        }
                    }
                }
            }
        }

        stage('Archive') {
            steps {
                archiveArtifacts artifacts: 'app/target/*.jar', fingerprint: true
            }
        }
    }

    post {
        always {
            echo "Rapport SonarQube : http://localhost:9000/dashboard?id=SonarQubePipeLine-AsaasAdam"
        }
    }
}
