pipeline {
    agent any

    environment {
        APP_NAME     = 'medistock'
        REGISTRY     = 'docker.io/library' // Replace with your Docker Registry / DockerHub username if publishing
        IMAGE_NAME   = "${APP_NAME}:${BUILD_NUMBER}"
        LATEST_IMAGE = "${APP_NAME}:latest"
        K8S_NS       = 'medistock'
    }

    options {
        timeout(time: 30, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    stages {
        stage('Checkout') {
            steps {
                echo 'Checking out source code...'
                checkout scm
            }
        }

        stage('Test & Verify') {
            steps {
                echo 'Running unit and integration tests with JUnit and Spring Boot Test...'
                sh './mvnw clean test'
            }
            post {
                always {
                    junit 'target/surefire-reports/*.xml'
                }
            }
        }

        stage('Package Application') {
            steps {
                echo 'Packaging executable Spring Boot JAR artifact...'
                sh './mvnw package -DskipTests'
            }
        }

        stage('Build Docker Image') {
            steps {
                echo "Building Docker container image: ${IMAGE_NAME}..."
                sh "docker build -t ${IMAGE_NAME} -t ${LATEST_IMAGE} ."
            }
        }

        stage('Container Health Check') {
            steps {
                echo 'Verifying container startup and Spring Boot Actuator /health endpoint...'
                sh '''
                    # Start temporary container in background
                    CONTAINER_ID=$(docker run -d -p 8081:8080 -e "SPRING_PROFILES_ACTIVE=prod" ${IMAGE_NAME})
                    
                    # Wait up to 30 seconds for application readiness probe
                    echo "Waiting for MediStock container to become healthy..."
                    sleep 15
                    
                    # Verify health status code 200
                    HTTP_STATUS=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8081/actuator/health || echo "failed")
                    echo "Actuator health response: ${HTTP_STATUS}"
                    
                    # Clean up test container
                    docker stop ${CONTAINER_ID} || true
                    docker rm ${CONTAINER_ID} || true
                    
                    if [ "${HTTP_STATUS}" != "200" ]; then
                        echo "Health check verification failed!"
                        exit 1
                    fi
                '''
            }
        }

        stage('Deploy to Kubernetes') {
            steps {
                echo 'Deploying MediStock to Kubernetes cluster...'
                sh '''
                    # Ensure namespace and persistent volume claim exist
                    kubectl apply -f k8s/namespace.yaml
                    kubectl apply -f k8s/pvc.yaml -n ${K8S_NS}

                    # Deploy application manifests
                    kubectl apply -f k8s/deployment.yaml -n ${K8S_NS}
                    kubectl apply -f k8s/service.yaml -n ${K8S_NS}

                    # Update deployment image with the newly built version tag
                    kubectl set image deployment/medistock-deployment medistock-app=${IMAGE_NAME} -n ${K8S_NS} || true

                    # Rollout verification
                    kubectl rollout status deployment/medistock-deployment -n ${K8S_NS} --timeout=120s
                '''
            }
        }
    }

    post {
        success {
            echo "CI/CD Pipeline executed successfully for build ${BUILD_NUMBER}!"
        }
        failure {
            echo "CI/CD Pipeline failed during build ${BUILD_NUMBER}. Please inspect logs."
        }
        always {
            cleanWs()
        }
    }
}
