plugins {
    alias(libs.plugins.groupez.publish)
}

group = "fr.maxlego08.menu"

rootProject.extra.properties["sha"]?.let { sha ->
    version = sha
}

publishConfig {
    githubOwner.set("MaxLego08")
}
