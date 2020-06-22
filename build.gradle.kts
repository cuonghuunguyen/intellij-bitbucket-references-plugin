import org.jetbrains.intellij.tasks.PatchPluginXmlTask
import org.jetbrains.intellij.tasks.PublishTask
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile


plugins {
    id("org.jetbrains.intellij") version "0.4.21"
    kotlin("jvm") version "1.3.72"
}

val intellijBuild = "2020.2"

group = "com.atlassian.bitbucket.pipelines"
version = intellijBuild

repositories {
    mavenCentral()
}

dependencies {
    implementation(kotlin("stdlib-jdk8"))

    val commonmarkVersion = "0.14.0"
    val fuelVersion = "2.2.2"
    val nanoHttpdVersion = "2.3.1"
    val urlBuilderVersion = "2.0.9"

    implementation("com.atlassian.commonmark", "commonmark", commonmarkVersion)
    implementation("org.nanohttpd", "nanohttpd", nanoHttpdVersion)
    implementation("com.github.kittinunf.fuel", "fuel", fuelVersion)
    implementation("com.github.kittinunf.fuel", "fuel-gson", fuelVersion)
    implementation("io.mikael", "urlbuilder", urlBuilderVersion)

    val assertkVersion = "0.22"
    val jsonassertVersion = "1.5.0"
    val junitVersion = "5.6.2"
    val mockkVersion = "1.9.3"

    testImplementation("io.mockk", "mockk", mockkVersion)
    testImplementation("com.willowtreeapps.assertk", "assertk-jvm", assertkVersion)
    testImplementation("org.skyscreamer", "jsonassert", jsonassertVersion) {
        exclude("junit", "junit")
    }
    testImplementation("org.junit.jupiter", "junit-jupiter-api", junitVersion)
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
            jvmTarget = "1.8"
            freeCompilerArgs = listOf("-Xinline-classes", "-Xuse-experimental=kotlin.Experimental")
        }
    }

    withType<PatchPluginXmlTask> {
        val buildNumber = System.getenv("BITBUCKET_BUILD_NUMBER") ?: "local"
        val buildSuffix = when(releaseChannel) {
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
              <li>Support for more clone properties at the pipeline step level</li>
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
