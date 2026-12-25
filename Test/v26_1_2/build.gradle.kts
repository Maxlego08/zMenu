plugins {
    alias(libs.plugins.paperweight)
}

dependencies {
    testImplementation(project(":Test:Base"))
    testImplementation(project(":"))
    testImplementation(project(":Hooks:Paper-26"))
    testImplementation(libs.paperdispatch)
    testImplementation(libs.paperApi2612)
    testImplementation(libs.mockbukkit2612)
    testImplementation(libs.floodgate) // ZBedrockManager is built in the tests, without Geyser
    testImplementation(libs.placeholderapi) // DistantPlaceholder is built in the tests, without PlaceholderAPI enabled
    paperweightDevelopmentBundle(libs.paperDevBundle2612)
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    targetCompatibility = JavaVersion.VERSION_25
    sourceCompatibility = JavaVersion.VERSION_25
}

tasks.test {
    // Each test class boots zMenu with MockBukkit, and some of its helpers can only be set up once per JVM.
    forkEvery = 1
    // Booting is most of the run: several JVMs at once (Gradle caps them at its workers), which skip the slow C2 compiler.
    maxParallelForks = 4
    jvmArgs("-XX:TieredStopAtLevel=1")
}

paperweight {
    addServerDependencyTo = configurations.named(JavaPlugin.COMPILE_ONLY_CONFIGURATION_NAME).map { setOf(it) }
}
