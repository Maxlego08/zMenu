group = "Hooks:Nova"

repositories {
    maven("https://repo.xenondevs.xyz/releases")
}

dependencies {
    compileOnly(projects.core)
    compileOnly(libs.nova.api)
}