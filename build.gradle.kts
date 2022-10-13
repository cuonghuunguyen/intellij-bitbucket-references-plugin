import com.jayway.jsonpath.JsonPath
import java.nio.file.Files

plugins {
    id("org.jetbrains.intellij") version "1.9.0"
    kotlin("jvm") version "1.7.20"
}

buildscript {
    dependencies {
        classpath("com.jayway.jsonpath", "json-path", "2.7.0")
    }
}

val intellijBuild: String by project

group = "com.atlassian.bitbucket.pipelines"
version = intellijBuild

repositories {
    mavenCentral()
}

dependencies {
    implementation(kotlin("stdlib"))
    implementation(kotlin("stdlib-jdk8"))
    implementation(kotlin("stdlib-common"))

    val commonmarkVersion = "0.19.0"
    val fuelVersion = "2.3.1"
    val nanoHttpdVersion = "2.3.1"

    implementation("org.commonmark", "commonmark", commonmarkVersion)
    implementation("org.nanohttpd", "nanohttpd", nanoHttpdVersion)
    implementation("com.github.kittinunf.fuel", "fuel", fuelVersion)
    implementation("com.github.kittinunf.fuel", "fuel-gson", fuelVersion)

    val assertkVersion = "0.25"
    val jsonassertVersion = "1.5.1"
    val junitVersion = "5.9.1"
    val mockkVersion = "1.13.2"
    val slf4jVersion = "1.7.36"
    val wiremockVersion = "2.34.0"

    testImplementation("io.mockk", "mockk", mockkVersion)
    testImplementation("com.willowtreeapps.assertk", "assertk-jvm", assertkVersion)
    testImplementation("org.skyscreamer", "jsonassert", jsonassertVersion) {
        exclude("junit", "junit")
    }
    testImplementation("org.junit.jupiter", "junit-jupiter-api", junitVersion)
    testImplementation("org.junit.jupiter", "junit-jupiter-params", junitVersion)
    testRuntimeOnly("org.junit.jupiter", "junit-jupiter-engine", junitVersion)
    testImplementation("com.github.tomakehurst", "wiremock-jre8", wiremockVersion) {
        exclude("junit", "junit")
    }
    testRuntimeOnly("org.slf4j", "slf4j-simple", slf4jVersion)
}

val releaseChannel = System.getenv("BITBUCKET_DEPLOYMENT_ENVIRONMENT")?.substringBefore('-') ?: "local"
val stableRelease = "stable".equals(releaseChannel, ignoreCase = true)

intellij {
    version.set(intellijBuild)
    plugins.set(listOf("yaml", "sh", "Git4Idea"))
}

kotlin {
    target {
        compilations.all {
            kotlinOptions {
                // Do not treat warnings as errors when building against the latest version
                allWarningsAsErrors = intellijBuild != "LATEST-EAP-SNAPSHOT"
                jvmTarget =
                    if (intellijBuild == "LATEST-EAP-SNAPSHOT" || intellijBuild > "2022.3") {
                        "17"
                    } else {
                        "11"
                    }
            }
        }
    }
}

tasks {
    patchPluginXml {
        val buildNumber = System.getenv("BITBUCKET_BUILD_NUMBER") ?: "local"
        val buildSuffix = when (releaseChannel) {
            "stable" -> ""
            "eap" -> ".eap"
            else -> ".${releaseChannel.substring(0, 1)}"
        }
        version.set("${project.version}.$buildNumber$buildSuffix")
        untilBuild.set("")

        changeNotes.set(
            """
            <h5>Changed</h5>
            <ul>
              <li>Support for IntelliJ 2022.2 IDEs</li>
            </ul>
            """.trimIndent()
        )
    }

    runPluginVerifier {
        ideVersions.set(listOf(intellijBuild, "LATEST-EAP-SNAPSHOT"))
    }

    publishPlugin {
        token.set(System.getenv("JB_API_TOKEN"))
        if (stableRelease.not()) {
            channels.set(listOf(releaseChannel))
        }
    }

    test {
        useJUnitPlatform()
        testLogging {
            events("passed", "skipped", "failed")
        }
    }

    processResources {
        doLast {
            val schemasDir = sourceSets.main.get().output.resourcesDir
                ?.resolve("schemas")
                ?: throw IllegalStateException("No resources output directory")
            val schemaFilename = "bitbucket-pipelines.schema.json"
            val internalSchemaFilename = "bitbucket-pipelines-internal.schema.json"

            val schema = JsonPath.parse(File(schemasDir, schemaFilename))
            schema.set("$.definitions.size.enum", listOf("1x", "2x", "4x"))
            Files.writeString(
                schemasDir.toPath().resolve(internalSchemaFilename),
                schema.jsonString(),
            )
        }
    }
}
