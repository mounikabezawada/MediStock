pipeline {
    agent any

    parameters {
        booleanParam(name: 'DEPLOY_TO_KUBERNETES', defaultValue: false, description: 'Deploy to Minikube/Kubernetes cluster after image build')
    }

    environment {
        APP_NAME     = 'medistock'
        IMAGE_TAG    = "${BUILD_NUMBER}"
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
                echo '=== Stage 1: Checkout source code from Git ==='
                script {
                    try {
                        checkout scm
                    } catch (Exception e) {
                        echo 'SCM not bound to job; falling back to direct Git checkout from GitHub...'
                        git branch: 'main', url: 'https://github.com/mounikabezawada/MediStock.git'
                    }
                }
            }
        }

        stage('Environment Validation') {
            steps {
                echo '=== Stage 2: Environment and Tool Validation ==='
                script {
                    if (isUnix()) {
                        sh '''
                            echo "[INFO] Operating System: $(uname -a)"
                            echo "[INFO] Java Version:"
                            java -version
                            echo "[INFO] Maven Wrapper Version:"
                            ./mvnw -version
                            test -f pom.xml && echo "[OK] pom.xml verified" || (echo "[FAIL] pom.xml not found" && exit 1)
                            test -f mvnw && echo "[OK] mvnw verified" || (echo "[FAIL] mvnw not found" && exit 1)
                        '''
                    } else {
                        bat '''
                            @echo off
                            echo [INFO] Operating System: Windows
                            echo [INFO] Java Version:
                            java -version
                            echo [INFO] Maven Wrapper Version:
                            call mvnw.cmd -version
                            if exist pom.xml (echo [OK] pom.xml verified) else (echo [FAIL] pom.xml not found && exit /b 1)
                            if exist mvnw.cmd (echo [OK] mvnw.cmd verified) else (echo [FAIL] mvnw.cmd not found && exit /b 1)
                        '''
                    }
                }
            }
        }

        stage('Build') {
            steps {
                echo '=== Stage 3: Compile Source Code ==='
                script {
                    if (isUnix()) {
                        sh './mvnw clean compile'
                    } else {
                        bat 'mvnw.cmd clean compile'
                    }
                }
            }
        }

        stage('Automated Testing') {
            steps {
                echo '=== Stage 4: Run Automated Tests ==='
                script {
                    if (isUnix()) {
                        sh './mvnw test'
                    } else {
                        bat 'mvnw.cmd test'
                    }
                }
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml'
                }
            }
        }

        stage('Package') {
            steps {
                echo '=== Stage 5: Package Spring Boot Production JAR ==='
                script {
                    if (isUnix()) {
                        sh './mvnw package -DskipTests'
                    } else {
                        bat 'mvnw.cmd package -DskipTests'
                    }
                }
            }
            post {
                success {
                    archiveArtifacts artifacts: 'target/*.jar', fingerprint: true, allowEmptyArchive: true
                }
            }
        }

        stage('Docker Validation and Build') {
            steps {
                echo '=== Stage 6: Docker Engine Check and Image Build ==='
                script {
                    if (isUnix()) {
                        sh '''
                            if docker info > /dev/null 2>&1; then
                                echo "[INFO] Docker daemon is running."
                                docker build -t ${IMAGE_NAME} -t ${LATEST_IMAGE} .
                                echo "[SUCCESS] Docker image built successfully: ${IMAGE_NAME} and ${LATEST_IMAGE}"
                            else
                                echo "[WARNING] Docker daemon is not active on this agent."
                                echo "[INFO] Skipping Docker container build gracefully without breaking pipeline."
                            fi
                        '''
                    } else {
                        bat '''
                            @echo off
                            docker info >nul 2>&1
                            if %ERRORLEVEL% equ 0 (
                                echo [INFO] Docker daemon is running.
                                docker build -t %IMAGE_NAME% -t %LATEST_IMAGE% .
                                echo [SUCCESS] Docker image built successfully: %IMAGE_NAME% and %LATEST_IMAGE%
                            ) else (
                                echo [WARNING] Docker engine is not currently running or accessible on this Windows agent.
                                echo [INFO] Skipping Docker image build gracefully without failing the pipeline.
                                echo [INFO] To enable Docker builds on Windows 11:
                                echo [INFO]   1. Enable Hardware Virtualization (VT-x / AMD-V) in BIOS/UEFI settings.
                                echo [INFO]   2. Install/update WSL2 kernel: wsl --update
                                echo [INFO]   3. Launch Docker Desktop and verify the daemon is ready with: docker ps
                            )
                        '''
                    }
                }
            }
        }

        stage('Deploy to Kubernetes') {
            when {
                expression { return params.DEPLOY_TO_KUBERNETES == true }
            }
            steps {
                echo '=== Deploying MediStock to Kubernetes Cluster ==='
                script {
                    if (isUnix()) {
                        sh '''
                            kubectl apply -f k8s/namespace.yaml
                            kubectl apply -f k8s/pvc.yaml -n ${K8S_NS}
                            kubectl apply -f k8s/deployment.yaml -n ${K8S_NS}
                            kubectl apply -f k8s/service.yaml -n ${K8S_NS}
                            kubectl set image deployment/medistock-deployment medistock-app=${IMAGE_NAME} -n ${K8S_NS} || true
                            kubectl rollout status deployment/medistock-deployment -n ${K8S_NS} --timeout=120s
                        '''
                    } else {
                        bat '''
                            kubectl apply -f k8s/namespace.yaml
                            kubectl apply -f k8s/pvc.yaml -n %K8S_NS%
                            kubectl apply -f k8s/deployment.yaml -n %K8S_NS%
                            kubectl apply -f k8s/service.yaml -n %K8S_NS%
                            kubectl set image deployment/medistock-deployment medistock-app=%IMAGE_NAME% -n %K8S_NS%
                            kubectl rollout status deployment/medistock-deployment -n %K8S_NS% --timeout=120s
                        '''
                    }
                }
            }
        }
    }

    post {
        always {
            echo '=== Pipeline Execution Completed ==='
        }
        success {
            echo '==================================================='
            echo " [SUCCESS] MediStock CI/CD Pipeline #${BUILD_NUMBER} completed successfully!"
            echo " Executable JAR: target/medistock-1.0.0.jar archived"
            echo ' JUnit Test Reports published'
            echo '==================================================='
        }
        failure {
            echo '==================================================='
            echo " [FAILURE] MediStock CI/CD Pipeline #${BUILD_NUMBER} encountered an error."
            echo ' Please inspect the console output above to identify the issue.'
            echo '==================================================='
        }
    }
}
