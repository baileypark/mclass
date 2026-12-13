pipeline {
    agent any // 어떤 서버에서든 실행 가능

    tools {
        maven 'maven 3.9.12' // Jenkins Tools에 등록한 이름
    }

    environment {
        DOCKER_IMAGE = "demo-app"
        CONTAINER_NAME = "springboot-container"
        JAR_FILE_NAME = "app.jar"
        PORT = "8081"

        REMOTE_USER = "ec2-user" // Spring 서버의 사용자 이름
        REMOTE_HOST = "16.176.67.247" // Spring 서버의 IP 주소(프라이빗 IP로도 가능)

        REMOTE_DIR = "/home/ec2-user/deploy" // Spring 서버 배포 경로
        SSH_CREDENTIALS_ID = "f06b0e9e-88df-4ac6-9256-79177b92e446"
        SECRET_FILE_ID = "96580081-3d90-44ed-8595-2879f285bebb"
    }

    stages {
        stage('Git Checkout') {
            steps {
                // Jenkins가 연결된 Git 저장소에서 최신 코드 체크아웃
                checkout scm
            }
        }

        stage('Maven Build') {
            steps {
                sh 'mvn clean package -DskipTests'
            }
        }

        stage('Inject Spring Config (Secret File)') {
            steps {
                withCredentials([
                    file(
                        credentialsId: env.SECRET_FILE_ID,
                        variable: 'SPRING_CONFIG_FILE'
                    )
                ]) {
                    sh """
                        echo "[INFO] Using secret file: \$SPRING_CONFIG_FILE"
                        install -m 600 \$SPRING_CONFIG_FILE ./application-prod.properties
                    """
                }
            }
        }

        stage('Perpare Jar') {
            steps {
                sh 'cp target/demo-0.0.1-SNAPSHOT.jar ${JAR_FILE_NAME}'
            }
        }

        stage('Copy to Remote Server') {
            steps {
                sshagent(credentials: [env.SSH_CREDENTIALS_ID]) {
                    sh "ssh -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null ${REMOTE_USER}@${REMOTE_HOST} \"mkdir -p ${REMOTE_DIR} && rm -f ${REMOTE_DIR}/application-prod.properties\""
                    sh "scp -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null ${JAR_FILE_NAME} application-prod.properties Dockerfile ${REMOTE_USER}@${REMOTE_HOST}:${REMOTE_DIR}/"
                }
                scp \
                    app.jar \
                    application-prod.properties \
                    Dockerfile \
                    ec2-user@SERVER:/home/ec2-user/deploy
            }
        }

        stage('Remote Decker Build & Deploy') {
            steps {
                sshagent (credentials: [env.SSH_CREDENTIALS_ID]) {
                    sh """
ssh -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null ${REMOTE_USER}@${REMOTE_HOST} << ENDSSH
    cd ${REMOTE_DIR} || exit 1
    docker rm -f ${CONTAINER_NAME} || true
    docker build -t ${DOCKER_IMAGE} .
    docker run -d --name ${CONTAINER_NAME} -p ${PORT}:${PORT} ${DOCKER_IMAGE}
ENDSSH
"""
                }
            }
        }
    }
}