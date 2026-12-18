library 'f10-jenkins-library@1.1_patches'
library 'fips-jenkins-library@main'

// Creates the screenshots of the tutorial (SWTBot tests of the module org.faktorips.doc.screenshots) and
// uploads the changed ones as Gerrit change to the tutorial repository.
//
// The images are copied from the screen, so the first stage needs a node with a real desktop session
// (Windows 11, automatic logon, agent started in the desktop session, 100 % scaling), see FIPS-15846.
// The job and the node have to be created manually.

// The sources of the build: the given ref (e.g. the tag of a release) or the branch of this job
def checkoutRef() {
    if (params.FIPS_REF) {
        checkout([$class: 'GitSCM', branches: [[name: params.FIPS_REF]], userRemoteConfigs: scm.userRemoteConfigs])
    } else {
        checkout scm
    }
}

pipeline {
    agent none

    parameters {
        string(name: 'NODE_LABEL', defaultValue: 'windows-ui', description: 'Label of the node with a desktop session that takes the screenshots')
        string(name: 'LINUX_NODE_LABEL', defaultValue: 'linux', description: 'Label of the node that compares the images and creates the Gerrit change')
        string(name: 'TIMEOUT_FACTOR', defaultValue: '1', description: 'Multiplies all timeouts and pauses of the UI tests, e.g. 2 on a slow node (see Timing.java of the module)')
        string(name: 'FIPS_REF', defaultValue: '', description: 'Git ref (e.g. the tag 27.1.0.release) that is built. Empty: the branch of this job. Set by the release job.')
        string(name: 'UPDATE_SITE_URL', defaultValue: '', description: 'Update site of the image of the Faktor-IPS installation, e.g. https://update.faktorzehn.org/faktorips/v27_1/27.1.0.release. Empty: the update site of the release stream (v<major>_<minor>) of the built version.')
        string(name: 'TUTORIAL_BRANCH', defaultValue: 'main', description: 'Branch of faktorips.tutorial.asciidoc that is compared with and that gets the change. It has to match the Faktor-IPS version of this branch.')
    }

    tools {
        jdk 'JDK21'
        maven 'maven 3.9'
    }

    environment {
        TUTORIAL_REPO = 'ssh://gerrit.faktorzehn.de:29418/faktorips/faktorips.tutorial.asciidoc'
        IMAGES_SUBPATH = 'src/main/jbake/assets/images/content'
        MODULE = 'devtools/eclipse/plugins/tests/org.faktorips.doc.screenshots'
    }

    stages {
        stage('Create screenshots') {
            agent { label params.NODE_LABEL }
            steps {
                script {
                    checkoutRef()
                    currentBuild.displayName = "#${env.BUILD_NUMBER}.${params.FIPS_REF ?: env.GIT_BRANCH}"
                }
                // an empty value would overwrite the default of the module, so the argument is only set if there is a value
                withEnv(["UPDATE_SITE_ARG=${params.UPDATE_SITE_URL ? '-Ddocscreenshots.updatesite=' + params.UPDATE_SITE_URL : ''}"]) {
                withMaven(publisherStrategy: 'EXPLICIT') {
                    // The tutorial projects are generated into C:\tutorial, this path is visible in the image of the
                    // Maven import. The build installs the archetype, the Maven plugin and the features, then the module
                    // runs the tests for German and English.
                    bat '''mvn -U -V -T 4 clean install -P doc-screenshots ^
                        -Dtarget-platform=eclipse-2026-03 -Drevapi.skip=true -DskipTests ^
                        -Dcheckstyle.skip=true -Dspotbugs.skip=true -Dmaven.javadoc.skip=true ^
                        -Dtutorial.dir=C:\\tutorial -Ddocscreenshots.timeoutFactor=%TIMEOUT_FACTOR% ^
                        %UPDATE_SITE_ARG% ^
                        -pl :org.faktorips.doc.screenshots.installation,:org.faktorips.doc.screenshots,:org.faktorips.feature,:org.faktorips.feature.nls1,:org.faktorips.m2e.feature,:org.faktorips.groovy.feature,:org.faktorips.groovy.feature.nls1 -am'''
                }
                }
            }
            post {
                always {
                    junit testResults: '**/target/*/surefire-reports/*.xml', allowEmptyResults: true
                    archiveArtifacts artifacts: "${env.MODULE}/target/doc-screenshots/**/*.png,${env.MODULE}/target/error-screenshots-*/**,${env.MODULE}.installation/target/error-screenshots-*/**", allowEmptyArchive: true
                    stash name: 'screenshots', includes: "${env.MODULE}/target/doc-screenshots/tutorial/**/*.png,${env.MODULE}/target/doc-screenshots/samples/**", allowEmpty: true
                }
                unsuccessful {
                    sendFailureEmail()
                }
                cleanup {
                    // the projects are generated outside of the workspace (see above), so the cleanup of the job does not remove them
                    bat 'if exist C:\\tutorial rmdir /s /q C:\\tutorial'
                }
            }
        }

        stage('Diff and Gerrit change') {
            agent { label params.LINUX_NODE_LABEL }
            steps {
                checkoutRef()
                unstash 'screenshots'
                dir('tutorial-repo') {
                    git branch: params.TUTORIAL_BRANCH, credentialsId: 'gerrit', url: env.TUTORIAL_REPO
                }
                sh 'python3 -m venv target/venv'
                sh 'target/venv/bin/pip3 install --quiet Pillow numpy'
                script {
                    // exit code 0 = no changes, exit code 1 = changes found (no error)
                    def diffExit = sh returnStatus: true, script: '''target/venv/bin/python3 .ci/doc-screenshots/screenshot_diff.py \
                        --generated ${MODULE}/target/doc-screenshots/tutorial \
                        --doc-repo tutorial-repo \
                        --images-subpath ${IMAGES_SUBPATH} \
                        --diff-output target/screenshot-diffs'''
                    if (diffExit > 1) {
                        error "screenshot_diff.py failed with exit code ${diffExit}"
                    }
                }
                script {
                    // generated images that no page of the tutorial uses (renamed there?): the build is unstable.
                    // The list of images that are still taken by hand is only informational.
                    def referenceExit = sh returnStatus: true, script: '''target/venv/bin/python3 .ci/doc-screenshots/check_image_references.py \
                        --generated ${MODULE}/target/doc-screenshots/tutorial \
                        --doc-repo tutorial-repo'''
                    if (referenceExit == 1) {
                        unstable 'Generated screenshots that the tutorial does not use, see the log'
                    } else if (referenceExit > 1) {
                        error "check_image_references.py failed with exit code ${referenceExit}"
                    }
                }
                sh '''target/venv/bin/python3 .ci/doc-screenshots/create-screenshot-update-gerrit-commit.py \
                    --generated ${MODULE}/target/doc-screenshots/tutorial \
                    --doc-repo tutorial-repo \
                    --images-subpath ${IMAGES_SUBPATH} \
                    --changed-list target/screenshot-diffs/changed-screenshots.txt \
                    --samples ${MODULE}/target/doc-screenshots/samples \
                    --gerrit-remote ${TUTORIAL_REPO} \
                    --branch ${TUTORIAL_BRANCH} \
                    --commit-message "FIPS-15846 :: Update tutorial screenshots and sample solutions" \
                    --ci \
                    --git-user-name "Jenkins FaktorZehn.org" \
                    --git-user-email "jenkins-f10org@faktorzehn.de"'''
                archiveArtifacts allowEmptyArchive: true, artifacts: 'target/screenshot-diffs/**'
                script {
                    if (fileExists('gerrit-change-url.txt')) {
                        def changeUrl = readFile('gerrit-change-url.txt').trim()
                        currentBuild.description = "<a href='${changeUrl}'>Screenshot update: Gerrit change</a>"
                        emailext(
                            to: "${env.TEAM_EMAIL}",
                            subject: "[Faktor-IPS] Tutorial screenshot update created - Build #${env.BUILD_NUMBER}",
                            body: """<p>Changed tutorial screenshots were detected and a Gerrit change was created. Please review the change.</p>
<p><b>Gerrit change:</b> <a href="${changeUrl}">${changeUrl}</a></p>
<p><b>Jenkins build:</b> <a href="${env.BUILD_URL}">${env.JOB_NAME} #${env.BUILD_NUMBER}</a></p>""",
                            mimeType: 'text/html'
                        )
                    }
                }
            }
            post {
                unsuccessful {
                    sendFailureEmail()
                }
                cleanup {
                    sh '.ci/scripts/cleanup-tmp.sh'
                }
            }
        }
    }
}
