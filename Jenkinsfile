/*
  Declarative Pipeline для проекта «Банк» (многомодульный Maven).
  Цепочка: checkout → build → test (+JaCoCo) → package → quality gates → deploy (только main).
  Работает на Windows (bat) и на Linux (sh) благодаря функции mvn().
*/

// Запуск команды Maven в зависимости от ОС агента
def mvn(String args) {
  if (isUnix()) {
    sh "mvn -B ${args}"
  } else {
    bat "mvn -B ${args}"
  }
}

pipeline {
   agent {
    docker {
      image 'maven:3.9-eclipse-temurin-17'
      args '-v /root/.m2:/root/.m2'
    }
   }

  options {
    timestamps()
    buildDiscarder(logRotator(numToKeepStr: '20'))
    disableConcurrentBuilds()
  }

  triggers {
    // Опрос репозитория каждые ~2 минуты (локально удобнее, чем webhook)
    pollSCM('H/2 * * * *')
  }

  stages {
    stage('Checkout') {
      steps {
        // Берёт код из репозитория и ветки, указанных в настройках job (Pipeline script from SCM)
        checkout scm
        script {
          // В обычном Pipeline job переменной BRANCH_NAME нет, поэтому определяем ветку сами
          env.CURRENT_BRANCH = (env.GIT_BRANCH ?: 'unknown').replaceFirst('^origin/', '')
          echo "Собирается ветка: ${env.CURRENT_BRANCH}"
        }
      }
    }

    stage('Build') {
      steps {
        script { mvn('-v') }
        script { mvn('-U clean compile') }
      }
    }

    stage('Test') {
      steps {
        // Тесты JUnit 5 + Mockito, покрытие JaCoCo
        script { mvn('test') }
      }
      post {
        always {
          junit allowEmptyResults: true, testResults: '**/target/surefire-reports/*.xml'
          // Нужен плагин HTML Publisher
          publishHTML(target: [
            allowMissing: true,
            alwaysLinkToLastBuild: true,
            keepAll: true,
            reportDir: 'bank-logic/target/site/jacoco',
            reportFiles: 'index.html',
            reportName: 'JaCoCo Coverage'
          ])
        }
      }
    }

    stage('Package') {
      steps {
        // -DskipTests: тесты уже выполнены на предыдущей стадии
        script { mvn('package -DskipTests') }
      }
      post {
        success {
          archiveArtifacts artifacts: '**/target/*.jar, **/target/*.war', fingerprint: true
        }
      }
    }

    stage('Quality gates') {
      // Только для develop и main
      when {
        expression { env.CURRENT_BRANCH in ['develop', 'main'] }
      }
      steps {
        // Checkstyle и PMD настроены в pom.xml (фаза verify), нарушения не ломают сборку
        script { mvn('verify -DskipTests') }
      }
    }

    stage('Deploy (local)') {
      // Условный «деплой» — только для main
      when {
        expression { env.CURRENT_BRANCH == 'main' }
      }
      steps {
        script {
          // Запуск консольной демонстрации банка из собранных классов; вывод - в app.log
          if (isUnix()) {
            sh 'java -cp bank-logic/target/classes:bank-data/target/classes andrey.dev.bank.logic.BankConsoleDemo > app.log 2>&1'
          } else {
            bat 'java -cp bank-logic\\target\\classes;bank-data\\target\\classes andrey.dev.bank.logic.BankConsoleDemo > app.log 2>&1'
          }
        }
        archiveArtifacts artifacts: 'app.log, logs/*', allowEmptyArchive: true
      }
    }
  }

  post {
    success { echo "Build successful for ${env.CURRENT_BRANCH}" }
    failure { echo "Build failed for ${env.CURRENT_BRANCH}" }
  }
}
