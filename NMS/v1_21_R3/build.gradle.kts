plugins {
    alias(libs.plugins.paperweight)
}

group = "fr.maxlego08.menu.nms.v1_21_R3"

dependencies {
    compileOnly(projects.core)
    paperweightDevelopmentBundle(libs.paperDevBundle1214)
}

paperweight {
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
}

tasks.test {
    val runDirectory = layout.buildDirectory.dir("test-run")
    workingDir = runDirectory.get().asFile
    doFirst { runDirectory.get().asFile.mkdirs() }
}
