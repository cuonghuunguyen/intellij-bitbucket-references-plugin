import com.jayway.jsonpath.JsonPath
import de.undercouch.gradle.tasks.download.Download
import org.jetbrains.changelog.Changelog
import org.jetbrains.changelog.markdownToHTML
import java.nio.file.Files

plugins {
    id("org.jetbrains.changelog") version "2.2.0"
    id("org.jetbrains.intellij") version "1.17.1"
    id("org.jlleitschuh.gradle.ktlint") version "12.1.0"
    id("de.undercouch.download") version "5.5.0"
    kotlin("jvm") version "1.9.22"
}

buildscript {
    dependencies {
        classpath("com.jayway.jsonpath", "json-path", "2.9.0")
    }
}

val intellijBuild: String by project
val isEapBuild = intellijBuild == "LATEST-EAP-SNAPSHOT"

val releaseChannel = System.getenv("BITBUCKET_DEPLOYMENT_ENVIRONMENT")?.substringBefore('-') ?: "local"
val stableRelease = "stable".equals(releaseChannel, ignoreCase = true)
val buildNumber = System.getenv("BITBUCKET_BUILD_NUMBER") ?: "0"

group = "com.atlassian.bitbucket.pipelines"
version = "$intellijBuild.$buildNumber"

repositories {
    mavenCentral()
}

configurations.all {
    // Dependencies provided by IntelliJ runtime
    exclude(" com.google.code.gson", "gson")
    // Junit 4 should not be used
    exclude("junit", "junit")
}

dependencies {
    implementation(kotlin("stdlib"))
    implementation(kotlin("stdlib-jdk8"))
    implementation(kotlin("stdlib-common"))

    val commonsTextVersion = "1.11.0"
    val commonmarkVersion = "0.21.0"
    val fuelVersion = "2.3.1"
    val nanoHttpdVersion = "2.3.1"
    val jsonPathVersion = "2.9.0"

    implementation("org.apache.commons", "commons-text", commonsTextVersion)
    implementation("org.commonmark", "commonmark", commonmarkVersion)
    implementation("org.nanohttpd", "nanohttpd", nanoHttpdVersion)
    implementation("com.github.kittinunf.fuel", "fuel", fuelVersion)
    implementation("com.github.kittinunf.fuel", "fuel-gson", fuelVersion)
    implementation("com.jayway.jsonpath", "json-path", jsonPathVersion)

    val assertkVersion = "0.28.0"
    val jsonassertVersion = "1.5.1"
    val junitVersion = "5.10.2"
    val mockkVersion = "1.13.9"
    val slf4jVersion = "1.7.36"
    val wiremockVersion = "2.35.1"

    testImplementation("io.mockk", "mockk", mockkVersion)
    testImplementation("com.willowtreeapps.assertk", "assertk-jvm", assertkVersion)
    testImplementation("org.skyscreamer", "jsonassert", jsonassertVersion)
    testImplementation("org.junit.jupiter", "junit-jupiter-api", junitVersion)
    testImplementation("org.junit.jupiter", "junit-jupiter-params", junitVersion)
    testRuntimeOnly("org.junit.jupiter", "junit-jupiter-engine", junitVersion)
    testImplementation("com.github.tomakehurst", "wiremock-jre8", wiremockVersion)
    testRuntimeOnly("org.slf4j", "slf4j-simple", slf4jVersion)
}

intellij {
    version.set(intellijBuild)
    plugins.set(listOf("yaml", "sh", "Git4Idea"))
}

changelog {
    groups.set(listOf("Added", "Changed", "Removed", "Fixed"))
}

val javaVersion = JavaVersion.VERSION_17

java {
    sourceCompatibility = javaVersion
    targetCompatibility = javaVersion
}

kotlin {
    target {
        compilations.all {
            kotlinOptions {
                // Do not treat warnings as errors when building against the latest version
                allWarningsAsErrors = !isEapBuild
                jvmTarget = javaVersion.majorVersion
            }
        }
    }
}

ktlint {
    version.set("0.50.0")
}

idea {
    module {
        isDownloadSources = true
    }
}

tasks {
    // Workaround for a bug (buildSearchableOptions stucks with no logs)
    if (isEapBuild) {
        buildSearchableOptions {
            enabled = false
        }
    }

    val description = provider {
        projectDir.resolve("README.md")
            .readText().lines().run {
                val start = "<!-- Plugin description -->"
                val end = "<!-- Plugin description end -->"

                if (!containsAll(listOf(start, end))) {
                    throw GradleException("Plugin description section not found in README.md:\n$start ... $end")
                }
                subList(indexOf(start) + 1, indexOf(end))
            }
            .joinToString("\n")
            .let { markdownToHTML(it) }
    }

    patchPluginXml {
        val buildSuffix = when (releaseChannel) {
            "stable" -> ""
            "eap" -> ".eap"
            else -> ".${releaseChannel.substring(0, 1)}"
        }
        val pluginVersion = "${project.version}$buildSuffix"

        version.set(pluginVersion)
        untilBuild.set("")
        pluginDescription.set(description)
        changeNotes.set(
            provider {
                changelog.renderItem(
                    changelog.getOrNull("${project.version}") ?: changelog.getUnreleased(),
                    Changelog.OutputType.HTML,
                )
            }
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
            schema.set("$.components.schemas.size", listOf("1x", "2x", "4x", "8x", "16x"))
            Files.writeString(
                schemasDir.toPath().resolve(internalSchemaFilename),
                schema.jsonString(),
            )
        }
    }

    register<Download>("downloadPipelinesJsonSchema") {
        val schemaFile = sourceSets.main.get().resources.sourceDirectories
            .map { it.resolve("schemas/bitbucket-pipelines.schema.json") }
            .first { it.exists() }

        src("https://bitbucket.org/atlassianlabs/atlascode/raw/master/resources/schemas/pipelines-schema.json")
        dest(schemaFile)
        overwrite(true)
    }
}
