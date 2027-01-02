// CI/CD pipeline for Group 20: deploys the QA Training App and runs every member's tests.
// Needs on the Jenkins machine: Java 21, Chrome, a running MySQL,
// qa-training-app.jar + application.yml in APP_SOURCE, and a MySQL user with all
// privileges on the APP_DATABASE database, which is emptied before each member's tests.

// Each member starts with a newly deployed app and an empty database, so one
// member's data cannot break another member's tests.
def deployAndTest(String member, String seedFile = '') {
    def seed = seedFile ? " -SeedFile ${seedFile}" : ''
    bat "powershell -NoProfile -ExecutionPolicy Bypass -File ci\\deploy-app.ps1 -SourceDir \"%APP_SOURCE%\" -DeployDir \"%APP_DEPLOY%\" -Port %APP_PORT% -Database %APP_DATABASE%${seed}"
    for (type in ['Api', 'Ui']) {
        def suite = "${member}${type}Test"
        bat "call .\\mvnw.cmd -B test \"-Dtest=${suite}\" \"-Dbase.url=http://localhost:%APP_PORT%\" \"-Dheadless=true\" \"-Dmaven.test.failure.ignore=true\" \"-Dcucumber.plugin=html:target/cucumber-reports/${suite}.html,io.qameta.allure.cucumber7jvm.AllureCucumber7Jvm\""
        // Failed tests mark the build UNSTABLE (yellow); a broken pipeline is FAILED (red).
        junit "target/surefire-reports/TEST-*${suite}.xml"
    }
}

pipeline {
    agent any

    triggers {
        // Check GitHub for new commits about every 5 minutes.
        pollSCM('H/5 * * * *')
    }

    options {
        disableConcurrentBuilds()
        timeout(time: 45, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '20'))
    }

    environment {
        APP_SOURCE = 'C:\\qa-training-app'
        APP_DEPLOY = 'C:\\qa-training-app-main'
        APP_PORT = '8091'
        APP_DATABASE = 'qa_training_app_ci'
    }

    stages {
        stage('Build tests') {
            steps {
                bat 'call .\\mvnw.cmd -B clean test-compile'
            }
        }
        stage('M1 tests') {
            steps { script { deployAndTest('M1') } }
        }
        stage('M2 tests') {
            steps { script { deployAndTest('M2') } }
        }
        stage('M3 tests') {
            steps { script { deployAndTest('M3') } }
        }
        stage('M4 tests') {
            steps { script { deployAndTest('M4', 'ci\\seed-m4.sql') } }
        }
        stage('M5 tests') {
            steps { script { deployAndTest('M5') } }
        }
        stage('M6 tests') {
            steps { script { deployAndTest('M6') } }
        }
    }

    post {
        always {
            // One HTML file with every member's results, to download from the build page.
            bat returnStatus: true, script: 'call .\\mvnw.cmd -B allure:report && copy /Y target\\allure-report\\index.html target\\Allure-Report.html'
            archiveArtifacts artifacts: 'target/Allure-Report.html, target/cucumber-reports/*.html', allowEmptyArchive: true
            script {
                // "Allure Report" link on the build page. Needs the Jenkins Allure plugin.
                try {
                    allure results: [[path: 'target/allure-results']]
                } catch (NoSuchMethodError e) {
                    echo 'The Jenkins Allure plugin is not installed: download Allure-Report.html from the build page.'
                }
            }
        }
    }
}
