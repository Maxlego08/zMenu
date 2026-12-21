group = "Hooks:ItemsAdder"

repositories {
    maven(url = "https://maven.devs.beer/")
}

dependencies {
    compileOnly(projects.core)
    compileOnly(libs.itemsadder)
}