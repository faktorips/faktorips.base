library 'f10-jenkins-library@1.1_patches'
library 'fips-jenkins-library@main'

pipeline {
    agent none

    tools {
        jdk 'JDK21'
        maven 'maven 3.9'
    }

    stages {
        stage('Setup') {
            matrix {
                agent { label 'linux' }

                axes {
                    axis {
                        name 'TARGET_PLATFORM'
                        values '2026-03', '2026-06', '2026-09', '2026-12'
                    }
                }
                stages {
                    stage('Build and Test') {
                        steps {
                            echo "Building ${TARGET_PLATFORM} on ${env.NODE_NAME}"
                            script {
                                sh 'rm -rf $HOME/.m2/repository/.meta'
                                sh 'rm -rf $HOME/.m2/repository/.cache'
                                sh 'rm -rf $HOME/.m2/repository/p2'
                            }

                            withMaven(publisherStrategy: 'EXPLICIT') {
                                script {
                                    def jdkEnv = []
                                    if (TARGET_PLATFORM == '2026-12') {
                                        jdkEnv = ["JAVA_HOME=${tool name: 'JDK25', type: 'jdk'}", "PATH+JAVA=${tool name: 'JDK25', type: 'jdk'}/bin"]
                                    }
                                    withEnv(jdkEnv) {
                                        // The tutorial steps (SWTBot, module org.faktorips.doc.screenshots) run as UI regression test
                                        // on the baseline Eclipse. The tests generate projects with the archetype and Maven plugin
                                        // from the local repository, which is why this build has to use install.
                                        def docScreenshots = TARGET_PLATFORM == '2026-03'
                                        def goal = docScreenshots ? 'install' : 'verify'
                                        def profiles = docScreenshots ? '-P doc-screenshots' : ''
                                        withXvfb {
                                            sh "mvn -U -V -T 8 clean ${goal} ${profiles} -Dtarget-platform=eclipse-${TARGET_PLATFORM} -Drevapi.skip=true"
                                        }
                                    }
                                }
                            }
                        }
                        post {
                            always {
                                junit testResults: "**/target/surefire-reports/*.xml,**/target/*/surefire-reports/*.xml", allowEmptyResults: true
                                sh "mkdir -p eclipse-logs/${TARGET_PLATFORM} && find . -path ./eclipse-logs -prune -o \\( -path '*/target/work/data/.metadata/.log' -o -path '*/target/*/workspace/.metadata/.log' \\) -exec cp --parents {} eclipse-logs/${TARGET_PLATFORM}/ \\; || true"
                                archiveArtifacts artifacts: "eclipse-logs/${TARGET_PLATFORM}/**", allowEmptyArchive: true
                                archiveArtifacts artifacts: '**/target/doc-screenshots/**/*.png,**/target/error-screenshots-*/**', allowEmptyArchive: true
                                // a crash of the Eclipse JVM (SIGSEGV in GTK) leaves no test report, only the hs_err file in the module directory
                                archiveArtifacts artifacts: '**/hs_err_pid*.log,**/target/*/surefire-reports/**', allowEmptyArchive: true
                            }

                            unstable {
                                sendFailureEmail()
                            }

                            cleanup {
                                sh '.ci/scripts/cleanup-tmp.sh'
                            }
                        }
                    }
                }
            }
        }
    }
}
