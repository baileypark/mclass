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
        SECRET_FILE_ID = "d17b44f0-8a47-4e21-aadf-359d1a9ff62e"
        IMAGE_TAG      = "${BUILD_NUMBER}"         // 이미지 태그 = Jenkins 빌드 번호
    }

    stages {
        stage('Git Checkout') {
            steps {
                // Jenkins가 연결된 Git 저장소에서 최신 코드 체크아웃
                checkout scm
            }
        }

        stage('Maven Build & Test') {
            steps {
                // 테스트를 실행하고 빌드. 테스트가 하나라도 실패하면 여기서 파이프라인이 중단됨
                sh 'mvn clean package'
            }
            post {
                always {
                    // 테스트 결과를 Jenkins 화면(Tests)에 표시
                    junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml'
                }
            }
        }

        stage('Perpare Jar') {
            steps {
                sh 'cp target/demo-0.0.1-SNAPSHOT.jar ${JAR_FILE_NAME}'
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

        stage('Copy to Remote Server') {
            steps {
                sshagent(credentials: [env.SSH_CREDENTIALS_ID]) {
                    sh "ssh -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null ${REMOTE_USER}@${REMOTE_HOST} \"mkdir -p ${REMOTE_DIR} && rm -f ${REMOTE_DIR}/application-prod.properties\""
                    sh "scp -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null ${JAR_FILE_NAME} application-prod.properties Dockerfile ${REMOTE_USER}@${REMOTE_HOST}:${REMOTE_DIR}/"
                }
            }
        }

        stage('Remote Docker Build & Deploy') {
            steps {
                sshagent (credentials: [env.SSH_CREDENTIALS_ID]) {
                    sh """
ssh -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null ${REMOTE_USER}@${REMOTE_HOST} << ENDSSH
    cd ${REMOTE_DIR} || exit 1
    docker build -t ${DOCKER_IMAGE}:${IMAGE_TAG} . || exit 1
    docker rm -f ${CONTAINER_NAME} || true
    docker run -d --name ${CONTAINER_NAME} -p ${PORT}:${PORT} ${DOCKER_IMAGE}:${IMAGE_TAG}
    docker images ${DOCKER_IMAGE} --format '{{.Repository}}:{{.Tag}}' | tail -n +6 | xargs -r docker rmi || true
ENDSSH
"""
                }
            }
        }

        stage('Health Check') {
            steps {
                // /members 응답을 3초 간격으로 최대 40회 확인
                sh """
for i in \$(seq 1 40); do
    if curl -sf --max-time 5 -o /dev/null http://${REMOTE_HOST}:${PORT}/members; then
        echo "[OK] 애플리케이션 응답 확인 (\$i회차)"
        exit 0
    fi
    echo "[WAIT] 응답 대기 중 (\$i/40)"
    sleep 3
done
echo "[FAIL] 40회 확인하는 동안 정상 응답이 없습니다"
exit 1
"""
            }
        }
    }

    post {
        failure {
            // 실패 시 운영 서버의 컨테이너 상태와 최근 로그를 Jenkins 콘솔에 출력
            sshagent (credentials: [env.SSH_CREDENTIALS_ID]) {
                sh "ssh -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null ${REMOTE_USER}@${REMOTE_HOST} \"docker ps -a --filter name=${CONTAINER_NAME}; docker logs --tail 50 ${CONTAINER_NAME}\" || true"
            }
        }
        always {
            // Jenkins 워크스페이스에 남은 설정 파일 삭제
            sh 'rm -f application-prod.properties'
        }
    }
}