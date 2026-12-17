group = "Hooks:PacketEvents"

dependencies {
    compileOnly(projects.core)
    compileOnly(libs.packetevents)

    testImplementation(projects.core)
    testImplementation(libs.packetevents)
    testImplementation(libs.paper.api)
}
