group = "Hooks:Oraxen"

repositories {
    maven("https://repo.oraxen.com/releases")
}

dependencies {
    compileOnly(projects.core)
    compileOnly(libs.oraxen)
}