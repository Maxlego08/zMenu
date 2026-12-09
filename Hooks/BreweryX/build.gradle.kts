group = "Hooks:BreweryX"

repositories {
    maven("https://repo.jsinco.dev/releases")
}

dependencies {
    compileOnly(projects.core)
    compileOnly(libs.breweryx)
}
