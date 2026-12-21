group = "Hooks:PhoenixPack"

repositories {
    maven("https://repo.phoenixplugins.com/repository/maven-public/")
}

dependencies {
    compileOnly(projects.core)
    compileOnly(libs.phoenixpack)
    compileOnly(libs.adventure.text.minimessage)
}
