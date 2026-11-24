group = "Hooks:Eco"

repositories {
    maven {
        name = "citizensnpcs"
        url = uri("https://maven.citizensnpcs.co/repo")
    }
}

dependencies {
    compileOnly(projects.core)
    compileOnly(libs.denizen)
}