group = "Hooks:Nexo"

repositories {
    maven("https://repo.nexomc.com/releases")
}

dependencies {
    compileOnly(projects.core)
    compileOnly(libs.nexo)
    compileOnly(libs.adventure.text.minimessage)
}