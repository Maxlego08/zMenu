group = "Hooks:ZItems"

repositories {
    maven("https://repo.xenondevs.xyz/releases")
    maven("https://repo.groupez.dev/snapshots")
}

dependencies {
    compileOnly(projects.core)
    compileOnly("fr.traqueur:zitems-api:c5830d0")
}
