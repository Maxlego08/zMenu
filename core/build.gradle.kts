repositories {
    maven(url = "https://repo.codemc.io/repository/maven-public/")
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    api(projects.api)
    compileOnly(libs.paper.api)
    compileOnly(libs.adventure.text.minimessage)

    implementation(libs.paper.minimessageflow) {
        exclude(group = "org.jetbrains")
    }
    implementation(libs.currenciesapi)
    implementation(libs.xseries)
    implementation(libs.sarah)
    implementation(libs.paperdispatch)
    implementation(libs.fastStatsBukkit)
    implementation(libs.exp4j)
    // Java-WebSocket pulls slf4j, which the server already provides - exclude it from the shaded jar to
    // avoid duplicate classes (Paper plugin-remap fails otherwise).
    implementation(libs.java.websocket) {
        exclude(group = "org.slf4j")
    }

    compileOnly(libs.jedis)
    compileOnly(libs.mongodb.driver.sync)

    testImplementation(libs.paper.api)
    testImplementation(testFixtures(projects.api))
    testRuntimeOnly(libs.sqlite.jdbc)
    testImplementation(libs.jedis)
    testImplementation(libs.jedis.mock)
    testImplementation(libs.mongodb.driver.sync)
    testImplementation(libs.mongo.java.server)
    testRuntimeOnly("com.mysql:mysql-connector-j:8.4.0")
    testRuntimeOnly("org.mariadb.jdbc:mariadb-java-client:3.5.6")
    testRuntimeOnly("org.postgresql:postgresql:42.7.4")
}

tasks {
    // -Dzmenu.it.<backend>=host:port runs the storage tests against a real server, see RealDatabases
    test {
        System.getProperties().stringPropertyNames()
            .filter { it.startsWith("zmenu.it.") || it == "zmenu.generateLanguages" || it == "zmenu.icons.update" }
            .forEach { systemProperty(it, System.getProperty(it)) }
    }

    processResources {
        val version = rootProject.version
        inputs.property("version", version)
        filesMatching(listOf("plugin.yml", "paper-plugin.yml")) {
            expand("version" to version)
        }
    }
}
