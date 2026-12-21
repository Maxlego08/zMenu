plugins {
    alias(libs.plugins.groupez.publish)
    `java-test-fixtures`
}

dependencies{
    compileOnly(libs.adventure.api)
    compileOnly(libs.adventure.text.minimessage)

    testImplementation(libs.paper.api)
    testFixturesCompileOnly(libs.paper.api)
}

// The test fixtures are shared with the tests of other modules, they are not published.
(components["java"] as AdhocComponentWithVariants).apply {
    withVariantsFromConfiguration(configurations["testFixturesApiElements"]) { skip() }
    withVariantsFromConfiguration(configurations["testFixturesRuntimeElements"]) { skip() }
}

rootProject.extra.properties["sha"]?.let { sha ->
    version = sha
}

tasks {
    shadowJar {
        relocate("fr.robie.minimessageflow", "fr.maxlego08.menu.hooks.minimessageflow")

        destinationDirectory.set(rootProject.extra["apiFolder"] as File)
    }

    build {
        dependsOn(shadowJar)
    }
}

val japicmpTool: Configuration by configurations.creating {
    isTransitive = false
}
val apiBaseline: Configuration by configurations.creating {
    isTransitive = false
}

dependencies {
    japicmpTool(variantOf(libs.japicmp) { classifier("jar-with-dependencies") })
    apiBaseline(libs.zmenu.api.baseline)
}

/**
 * Lists every change of the published API compared to the last released zmenu-api (zmenu-api-baseline in
 * gradle/libs.versions.toml), so each breaking change can be checked against MIGRATION.md.
 * Reports: build/reports/api-changes/api-changes.html and api-changes.md (incompatible changes only).
 * The libraries relocated into the jar, and the ones older jars leaked, are not compared.
 */
tasks.register<JavaExec>("apiChanges") {
    group = "verification"
    description = "Compares the API jar with the last released zmenu-api and writes the changes to build/reports/api-changes."
    val newJar = tasks.shadowJar.flatMap { it.archiveFile }
    val reportDir = layout.buildDirectory.dir("reports/api-changes")
    val compileClasspath = sourceSets.main.get().compileClasspath
    inputs.files(apiBaseline, newJar, compileClasspath)
    outputs.dir(reportDir)
    classpath = japicmpTool
    mainClass.set("japicmp.JApiCmp")
    doFirst {
        val dir = reportDir.get().asFile
        dir.mkdirs()
        standardOutput = dir.resolve("api-changes.md").outputStream()
        val libs = compileClasspath.asPath
        args(
            "--old", apiBaseline.singleFile.absolutePath,
            "--new", newJar.get().asFile.absolutePath,
            "--old-classpath", libs,
            "--new-classpath", libs,
            "--html-file", dir.resolve("api-changes.html").absolutePath,
            "--markdown",
            "--only-incompatible",
            "--ignore-missing-classes",
            "--exclude", "fr.maxlego08.menu.hooks.*;dev.faststats.*;org.slf4j.*"
        )
    }
}

publishConfig {
    githubOwner.set("MaxLego08")
}

tasks.named("publish") {
    description = "Publishes zmenu-api, and zmenu-processor with it: CI runs only this task."
    dependsOn(":processor:publish")
}

publishing.publications.withType<MavenPublication>().configureEach {
    pom.withXml {
        val root = asNode()
        val dependencies = (root.get("dependencies") as groovy.util.NodeList).firstOrNull() as groovy.util.Node? ?: root.appendNode("dependencies")
        dependencies.appendNode("dependency").apply {
            appendNode("groupId", "dev.dejvokep")
            appendNode("artifactId", "boosted-yaml")
            appendNode("version", libs.versions.boostedyaml.get())
            appendNode("scope", "compile")
        }
    }
}
