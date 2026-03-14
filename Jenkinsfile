pipeline {
    agent any // 或者使用 docker 代理

    environment {
        // 从 Jenkins 凭据中心读取数据库密码
        DB_PASSWORD = credentials('mysql-password')
    }

    stages {
        stage('Checkout') {
            steps {
                git branch: 'main', url: 'https://github.com/你的用户名/EnterpriseApiAuto.git'
            }
        }

        stage('Build & Test') {
            steps {
                // 执行 Maven 测试，并动态传入数据库地址
                sh "mvn test -Ddb.host=192.168.1.100 -Ddb.password=${DB_PASSWORD}"
            }
        }

        stage('Generate Report') {
            steps {
                // 使用 Allure 插件生成报告
                allure includeProperties: false, jdk: '', results: [[path: 'target/allure-results']]
            }
        }
    }

    post {
        always {
            // 清理测试数据或发送飞书通知
            echo '测试完成，正在清理环境...'
        }
    }
}