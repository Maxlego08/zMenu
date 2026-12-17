group = "Hooks:Eco"

repositories {
    maven("https://repo.auxilor.io/repository/maven-public/")
}


dependencies {
    compileOnly(projects.core)
    compileOnly(libs.eco)
}