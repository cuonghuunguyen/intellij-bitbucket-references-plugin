import org.jetbrains.intellij.tasks.PatchPluginXmlTask
import org.jetbrains.intellij.tasks.PublishTask
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("org.jetbrains.intellij") version "0.6.5"
    kotlin("jvm") version "1.4.20"
}

val intellijBuild = "2020.3"

group = "com.atlassian.bitbucket.pipelines"
version = intellijBuild

repositories {
    mavenCentral()
}

dependencies {
    implementation(kotlin("stdlib-jdk8"))

    val commonmarkVersion = "0.15.2"
    val fuelVersion = "2.3.0"
    val nanoHttpdVersion = "2.3.1"
    val urlBuilderVersion = "2.0.9"

    implementation("com.atlassian.commonmark", "commonmark", commonmarkVersion)
    implementation("org.nanohttpd", "nanohttpd", nanoHttpdVersion)
    implementation("com.github.kittinunf.fuel", "fuel", fuelVersion)
    implementation("com.github.kittinunf.fuel", "fuel-gson", fuelVersion)
    implementation("io.mikael", "urlbuilder", urlBuilderVersion)

    val assertkVersion = "0.23"
    val jsonassertVersion = "1.5.0"
    val junitVersion = "5.7.0"
    val mockkVersion = "1.10.3"

    testImplementation("io.mockk", "mockk", mockkVersion)
    testImplementation("com.willowtreeapps.assertk", "assertk-jvm", assertkVersion)
    testImplementation("org.skyscreamer", "jsonassert", jsonassertVersion) {
        exclude("junit", "junit")
    }
    testImplementation("org.junit.jupiter", "junit-jupiter-api", junitVersion)
    testImplementation("org.junit.jupiter", "junit-jupiter-params", junitVersion)
    testRuntimeOnly("org.junit.jupiter", "junit-jupiter-engine", junitVersion)
}

val releaseChannel = System.getenv("BITBUCKET_DEPLOYMENT_ENVIRONMENT")?.substringBefore('-') ?: "local"
val prodRelease = "production".equals(releaseChannel, ignoreCase = true)

intellij {
    version = "LATEST-EAP-SNAPSHOT"
    setPlugins("yaml", "sh", "git4idea", "hg4idea")
}

tasks {
    withType<KotlinCompile> {
        kotlinOptions.apply {
            jvmTarget = "11"
            freeCompilerArgs = listOf("-Xinline-classes", "-Xuse-experimental=kotlin.Experimental")
        }
    }

    withType<PatchPluginXmlTask> {
        val buildNumber = System.getenv("BITBUCKET_BUILD_NUMBER") ?: "local"
        val buildSuffix = when (releaseChannel) {
            "production" -> ""
            "eap" -> ".eap"
            else -> ".${releaseChannel.substring(0, 1)}"
        }
        version("${project.version}.$buildNumber$buildSuffix")

        // Only `master` non-production releases are open-ended
        if (!prodRelease && System.getenv("BITBUCKET_BRANCH") == "master") {
            untilBuild(null)
        }

        changeNotes(
            """
            <h5>New</h5>
            <ul>
              <li>Compatibility with IntelliJ 2020.3</li>
              <li>Link to the source view for Markdown files in Bitbucket Server</li>
              <li>Automatically handle Bitbucket Server mirror instances</li>
            </ul>
            <h5>Fixed</h5>
            <ul>
              <li>Line numbers in the URL when the caret is at the start/end of a line</li>
              <li>Custom URL for Bitbucket Server</li>
            </ul>
            """.trimIndent()
        )
    }

    withType<PublishTask> {
        token(System.getenv("JB_API_TOKEN"))
        if (prodRelease.not()) {
            channels(releaseChannel)
        }
    }
}

repositories {
    jcenter()
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
    }
}
