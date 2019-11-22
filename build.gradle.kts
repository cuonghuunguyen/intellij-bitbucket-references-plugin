import org.jetbrains.intellij.tasks.PatchPluginXmlTask
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile


plugins {
    id("org.jetbrains.intellij") version "0.4.13"
    kotlin("jvm") version "1.3.60"
}

group = "com.atlassian.bitbucket.pipelines"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    implementation(kotlin("stdlib-jdk8"))

//    val commonmarkVersion = "0.13.0"
//    val fuelVersion = "2.2.1"
//    val nanohttpdVersion = "2.3.1"
//    val urlbuilderVersion = "2.0.9"
//
//    implementation("com.atlassian.commonmark", "commonmark", commonmarkVersion)
//    implementation("org.nanohttpd", "nanohttpd", nanohttpdVersion)
//    implementation("com.github.kittinunf.fuel", "fuel", fuelVersion)
//    implementation("com.github.kittinunf.fuel", "fuel-gson", fuelVersion)
//    implementation("io.mikael", "urlbuilder", urlbuilderVersion)

    val bitbucket_rest_client_version = "4.0.3"
    val commonmark_version = "0.13.0"
    val jetty_version = "9.4.19.v20190610"
    val ktor_version = "1.2.3"

    implementation("com.atlassian.commonmark", "commonmark", commonmark_version)
    implementation("org.eclipse.jetty", "jetty-server", jetty_version)
    implementation("org.bitbucket.dpenkin", "bitbucket-cloud-rest-client", bitbucket_rest_client_version) {
        exclude("org.slf4j", "slf4j-api")
    }
    implementation("org.bitbucket.dpenkin", "bitbucket-server-rest-client", bitbucket_rest_client_version) {
        exclude("org.slf4j", "slf4j-api")
    }
    implementation("io.ktor", "ktor-client-apache", ktor_version) { exclude("org.slf4j", "slf4j-api") }
    implementation("io.ktor", "ktor-client-logging-jvm", ktor_version) { exclude("org.slf4j", "slf4j-api") }


    val assertkVersion = "0.19"
    val jsonassertVersion = "1.5.0"
    val junitVersion = "5.5.1"
    val mockkVersion = "1.9.3"

    testImplementation("io.mockk", "mockk", mockkVersion)
    testImplementation("com.willowtreeapps.assertk", "assertk-jvm", assertkVersion)
    testImplementation("org.skyscreamer", "jsonassert", jsonassertVersion) {
        exclude("junit", "junit")
    }
    testImplementation("org.junit.jupiter", "junit-jupiter-api", junitVersion)
    testRuntimeOnly("org.junit.jupiter", "junit-jupiter-engine", junitVersion)

}

intellij {
    version = "2019.2"
    setPlugins("yaml", "sh", "git4idea", "hg4idea")
}

tasks.getByName<PatchPluginXmlTask>("patchPluginXml") {
    changeNotes(
        """
      Add change notes here.<br>
      <em>most HTML tags may be used</em>"""
    )
}

tasks.withType<KotlinCompile> {
    kotlinOptions.apply {
        jvmTarget = "1.8"
        freeCompilerArgs = listOf("-Xinline-classes", "-Xuse-experimental=kotlin.Experimental")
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
