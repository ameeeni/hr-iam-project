pipeline {
    agent any

    environment {
        DOCKER_REGISTRY = 'ichahbani'
        IMAGE_NAME      = "${DOCKER_REGISTRY}/hr-iam"
    }

    options {
        timestamps()
        timeout(time: 30, unit: 'MINUTES')
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    parameters {
        booleanParam(name: 'PUSH_TO_REGISTRY', defaultValue: false, description: 'Publier sur Docker Hub')
        booleanParam(name: 'DEPLOY',           defaultValue: false, description: 'Déployer')
    }

    stages {

        stage('Checkout') {
            steps {
                script {
                    def commit = env.GIT_COMMIT ?: 'nogit'
                    env.SHORT_COMMIT = commit.length() > 7 ? commit.substring(0, 7) : commit
                    env.IMAGE_TAG    = "${env.BUILD_NUMBER}-${env.SHORT_COMMIT}"
                    env.BRANCH       = (env.GIT_BRANCH ?: 'main').replaceAll('origin/', '')
                }
                echo "Build #${env.BUILD_NUMBER} | Branch: ${env.BRANCH} | Tag: ${env.IMAGE_TAG}"
            }
        }

        stage('Docker Build') {
            steps {
                sh """
                    docker build \
                        -t ${IMAGE_NAME}:${env.IMAGE_TAG} \
                        -t ${IMAGE_NAME}:latest \
                        .
                """
            }
        }

        stage('Docker Push') {
            when {
                allOf {
                    expression { return params.PUSH_TO_REGISTRY }
                    expression { return env.BRANCH == 'main' }
                }
            }
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'dockerhub-credentials',
                    usernameVariable: 'DOCKER_USER',
                    passwordVariable: 'DOCKER_PASS'
                )]) {
                    sh """
                        echo "\$DOCKER_PASS" | docker login -u "\$DOCKER_USER" --password-stdin
                        docker push ${IMAGE_NAME}:${env.IMAGE_TAG}
                        docker push ${IMAGE_NAME}:latest
                        docker logout
                    """
                }
            }
        }

        stage('Deploy') {
            when {
                allOf {
                    expression { return params.PUSH_TO_REGISTRY }
                    expression { return params.DEPLOY }
                    expression { return env.BRANCH == 'main' }
                }
            }
            steps {
                sh """
                    docker compose -f docker-compose.yml pull
                    docker compose -f docker-compose.yml up -d --remove-orphans
                    docker image prune -f
                """
                echo "IAM déployé — tag: ${env.IMAGE_TAG}"
            }
        }
    }

    post {
        always {
            script {
                try { cleanWs() } catch (ignored) { echo "cleanWs ignoré" }
            }
        }
        success  { echo "Pipeline réussie — tag: ${env.IMAGE_TAG ?: 'N/A'}" }
        failure  { echo "Pipeline échouée" }
    }
}