// CI/CD pipeline for Member 05 (Client Registration).
// Needs on the Jenkins machine: Java 21, Chrome, a running MySQL, and
// qa-training-app.jar + application.yml in APP_SOURCE.
pipeline {
    agent any

    triggers {
        // Check GitHub for new commits about every 5 minutes.
        pollSCM('H/5 * * * *')
    }

    options {
        disableConcurrentBuilds()
        timeout(time: 20, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '20'))
    }

    environment {
        APP_SOURCE = 'C:\\qa-training-app'
        APP_DEPLOY = 'C:\\qa-training-app-deployed'
        APP_PORT = '8090'
    }

    stages {
        stage('Build tests') {
            steps {
                bat 'call .\\mvnw.cmd -B clean test-compile'
            }
        }

        stage('Deploy app') {
            steps {
                bat 'powershell -NoProfile -ExecutionPolicy Bypass -File ci\\deploy-app.ps1 -SourceDir "%APP_SOURCE%" -DeployDir "%APP_DEPLOY%" -Port %APP_PORT%'
            }
        }

        // Failed tests mark the build UNSTABLE (yellow); a broken pipeline is FAILED (red).
        stage('API tests') {
            steps {
                bat 'call .\\mvnw.cmd -B test "-Dtest=M5ApiTest" "-Dbase.url=http://localhost:%APP_PORT%" "-Dmaven.test.failure.ignore=true" "-Dcucumber.plugin=html:target/cucumber-reports/m5-api.html"'
            }
            post {
                always {
                    junit 'target/surefire-reports/TEST-*M5ApiTest.xml'
                }
            }
        }

        stage('UI tests') {
            steps {
                bat 'call .\\mvnw.cmd -B test "-Dtest=M5UiTest" "-Dbase.url=http://localhost:%APP_PORT%" "-Dheadless=true" "-Dmaven.test.failure.ignore=true" "-Dcucumber.plugin=html:target/cucumber-reports/m5-ui.html"'
            }
            post {
                always {
                    junit 'target/surefire-reports/TEST-*M5UiTest.xml'
                }
            }
        }
    }

    post {
        always {
            archiveArtifacts artifacts: 'target/cucumber-reports/*.html', allowEmptyArchive: true
        }
    }
}
