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
