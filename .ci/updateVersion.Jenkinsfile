library 'f10-jenkins-library@1.1_patches'

pipeline {
    agent { label 'linux' }

    parameters {
        string description: 'Die nächste Version, z.B. 22.12.1 (-SNAPSHOT wird automatisch hinzugefügt)', name: 'NEW_VERSION'
        string defaultValue: 'origin/main', description: 'Der zu bauende Branch', name: 'BRANCH'
    }

    tools {
        jdk 'JDK21'
        maven 'maven 3.9'
    }

    options {
        skipDefaultCheckout true
    }

    stages {
        stage('Checkout') {
            steps {
                script {
                    currentBuild.displayName = "Update version to ${params.NEW_VERSION} (${params.BRANCH})"

                    assert params.NEW_VERSION ==~ /(\d+\.)+\d+/

                    def scmVars = checkout([
                        $class: 'GitSCM',
                        branches: [[name: "${params.BRANCH}"]],
                        extensions: [[$class: 'WipeWorkspace'], [$class: 'LocalBranch']],
                        userRemoteConfigs: scm.userRemoteConfigs
                    ])

                    LOCAL_BRANCH = scmVars.GIT_LOCAL_BRANCH

                    withMaven(publisherStrategy: 'EXPLICIT') {
                        oldVersion = sh(script: "mvn help:evaluate -Dexpression=project.version -q -DforceStdout", returnStdout: true).trim()
                    }
                    newVersion = params.NEW_VERSION+'-SNAPSHOT'
                }
            }
        }

        stage('Update versions') {
            steps {
                withMaven(publisherStrategy: 'EXPLICIT') {
                    sh "mvn -V org.eclipse.tycho:tycho-versions-plugin:set-version -DnewVersion=${newVersion} -DgenerateBackupPoms=false -Dartifacts=base,codequality-config,faktorips-coverage,faktorips-schemas,faktorips-runtime-bom,faktorips-devtools-bom"
                    // add Target-Platforms-BOMs here
                    sh """
                        for boms in \$(find devtools/common/bom/ -type d -name "*-platform-dependencies");
                        do
                            sed -i "s|<version>${oldVersion}</version>|<version>${newVersion}</version>|" \$boms/pom.xml;
                        done
                    """
                }
                // see https://github.com/eclipse-tycho/tycho/issues/1677
                sh "find devtools/eclipse/targets/ -type f -name 'eclipse-*.target' -exec sed -i 's/${oldVersion}/${newVersion}/' {} \\;"
                sh "git add . && git commit -m 'Update version to ${newVersion}'"
                sh "git push origin ${LOCAL_BRANCH}"
            }
        }
    }

    post {
        unsuccessful {
            sendFailureEmail()
        }
    }
}
