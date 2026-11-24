group = "Hooks:Hmccosmetics"

repositories {
    maven (url = ("https://repo.hibiscusmc.com/releases"))
}


dependencies {
    compileOnly(projects.core)
    compileOnly(libs.hmccosmetics)
}