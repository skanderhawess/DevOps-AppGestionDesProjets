pipeline {
    agent any

    // Noms à créer dans : Administrer Jenkins > Tools
    tools {
        jdk   'JDK21'
        maven 'M3'
    }

    // Bonus : build déclenché par le webhook GitHub
    triggers {
        githubPush()
    }

    environment {
        // Fork de skanderhawess
        REPO_URL       = 'https://github.com/skanderhawess/DevOps-AppGestionDesProjets.git'

        // Docker
        IMAGE_NAME     = 'app-gestion-projets'
        CONTAINER_NAME = 'app-gestion-projets'
        DOCKER_NETWORK = 'app-net'
        DB_CONTAINER   = 'mysql-db'
        APP_PORT       = '8081'   // port sur la VM (8080 est déjà pris par Jenkins)

        // Docker Hub : remplacer par VOTRE nom d'utilisateur Docker Hub
        DOCKERHUB_USER = 'skanderhawess'

        // SonarQube (conteneur lancé avec : docker run -d --name sonarqube -p 9000:9000 sonarqube:community)
        SONAR_URL      = 'http://localhost:9000'
        SONAR_PROJECT  = 'AppGestionDesProjets'
    }

    stages {
        stage('Checkout GIT') {
            steps {
                echo 'Récupération du code depuis GitHub...'
                git branch: 'main',
                    url: "${REPO_URL}",
                    credentialsId: 'github-credentials'
            }
        }

        stage('Build Maven') {
            steps {
                // Le pom.xml du projet Spring se trouve dans le dossier backend/
                dir('backend') {
                    sh 'mvn -v'
                    sh 'mvn clean package -DskipTests'
                }
            }
        }

        stage('Analyse qualité SonarQube') {
            steps {
                dir('backend') {
                    // Le token SonarQube est stocké dans Jenkins : credential 'sonar-token' (type Secret text)
                    withCredentials([string(credentialsId: 'sonar-token', variable: 'SONAR_TOKEN')]) {
                        sh '''
                            mvn sonar:sonar \
                                -Dsonar.projectKey=${SONAR_PROJECT} \
                                -Dsonar.projectName=${SONAR_PROJECT} \
                                -Dsonar.host.url=${SONAR_URL} \
                                -Dsonar.token=${SONAR_TOKEN}
                        '''
                    }
                }
            }
        }

        stage('Build image Docker') {
            steps {
                // Le Dockerfile est dans backend/, à côté du pom.xml
                dir('backend') {
                    sh 'docker build -t ${IMAGE_NAME}:${BUILD_NUMBER} -t ${IMAGE_NAME}:latest .'
                    sh 'docker images ${IMAGE_NAME}'
                }
            }
        }

        stage('Push Docker Hub') {
            steps {
                // Le credential 'dockerhub-credentials' est créé dans Administrer Jenkins > Credentials
                withCredentials([usernamePassword(credentialsId: 'dockerhub-credentials',
                                                  usernameVariable: 'DOCKER_USER',
                                                  passwordVariable: 'DOCKER_PASS')]) {
                    sh 'echo "$DOCKER_PASS" | docker login -u "$DOCKER_USER" --password-stdin'
                    sh 'docker tag ${IMAGE_NAME}:${BUILD_NUMBER} ${DOCKERHUB_USER}/${IMAGE_NAME}:${BUILD_NUMBER}'
                    sh 'docker tag ${IMAGE_NAME}:${BUILD_NUMBER} ${DOCKERHUB_USER}/${IMAGE_NAME}:latest'
                    sh 'docker push ${DOCKERHUB_USER}/${IMAGE_NAME}:${BUILD_NUMBER}'
                    sh 'docker push ${DOCKERHUB_USER}/${IMAGE_NAME}:latest'
                }
                sh 'docker logout'
            }
        }

        stage('Lancer le conteneur') {
            steps {
                // Réseau Docker commun à l'application et à MySQL
                sh 'docker network inspect ${DOCKER_NETWORK} > /dev/null 2>&1 || docker network create ${DOCKER_NETWORK}'

                // MySQL (l'application en a besoin) : créé seulement s'il n'existe pas encore
                sh '''
                    if [ -z "$(docker ps -aq -f name=^${DB_CONTAINER}$)" ]; then
                        docker run -d --name ${DB_CONTAINER} --network ${DOCKER_NETWORK} \
                            -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=test_db \
                            mysql:8.0
                    else
                        docker start ${DB_CONTAINER}
                    fi
                '''

                // Attendre que MySQL soit prêt (jusqu'à 2 minutes au premier lancement)
                sh '''
                    for i in $(seq 1 60); do
                        docker exec ${DB_CONTAINER} mysqladmin ping -h 127.0.0.1 -uroot -proot --silent && exit 0
                        sleep 2
                    done
                    echo "MySQL ne répond pas" && exit 1
                '''

                // Supprimer l'ancien conteneur de l'application puis lancer le nouveau
                sh 'docker rm -f ${CONTAINER_NAME} || true'
                sh '''
                    docker run -d --name ${CONTAINER_NAME} --network ${DOCKER_NETWORK} \
                        --restart unless-stopped \
                        -p ${APP_PORT}:8080 \
                        -e SPRING_DATASOURCE_URL="jdbc:mysql://${DB_CONTAINER}:3306/test_db?createDatabaseIfNotExist=true" \
                        ${IMAGE_NAME}:${BUILD_NUMBER}
                '''
            }
        }

        stage('Vérifier le conteneur') {
            steps {
                sh 'docker ps'
                // On attend que Spring Boot réponde (jusqu'à 1 minute)
                sh '''
                    for i in $(seq 1 30); do
                        if curl -sf http://localhost:${APP_PORT}/entreprise/all; then
                            echo ""; echo "Application OK sur le port ${APP_PORT}"; exit 0
                        fi
                        sleep 2
                    done
                    docker logs --tail 50 ${CONTAINER_NAME}
                    exit 1
                '''
            }
        }
                stage('Déploiement Kubernetes') {
            steps {
                // Jenkins arrive-t-il à joindre le cluster ?
                sh 'kubectl get nodes'

                // MySQL d'abord, car Spring Boot en a besoin
                sh 'kubectl apply -f k8s/mysql-deployment.yaml'
                sh 'kubectl rollout status deployment/mysql -n devops --timeout=300s'

                // Backend : on utilise l'image que ce build vient de pousser sur Docker Hub
                sh '''
                    sed "s|image: .*|image: ${DOCKERHUB_USER}/${IMAGE_NAME}:${BUILD_NUMBER}|" k8s/spring-deployment.yaml > spring-build.yaml
                    kubectl apply -f spring-build.yaml
                '''
                sh 'kubectl apply -f k8s/frontend-deployment.yaml'

                // Attendre que les nouveaux pods soient prêts
                sh 'kubectl rollout status deployment/spring -n devops --timeout=300s'
                sh 'kubectl rollout status deployment/frontend -n devops --timeout=300s'

                // Vérification : pods, services, puis appel de l'API
                sh 'kubectl get pods,svc -n devops -o wide'
                sh '''
                    NODE_IP=$(kubectl get nodes -o jsonpath='{.items[0].status.addresses[?(@.type=="InternalIP")].address}')
                    curl -sf --retry 20 --retry-delay 3 --retry-all-errors http://${NODE_IP}:30081/entreprise/all
                    echo " -> Backend OK sur Kubernetes"
                '''
            }
        }
    }

    post {
        success {
            archiveArtifacts artifacts: 'backend/target/*.jar', fingerprint: true
            echo "Build réussi : image ${IMAGE_NAME}:${BUILD_NUMBER} créée, conteneur ${CONTAINER_NAME} lancé sur http://<IP-VM>:${APP_PORT}"
        }
        failure {
            echo 'Le build a échoué, voir la Console Output.'
        }
    }
}
