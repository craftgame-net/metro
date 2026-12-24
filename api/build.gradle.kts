// Compiled against by other plugins. Signatures use only JDK, Bukkit and own types: a plugin may load its own copy of
// the Kotlin stdlib, and then a Kotlin type in a signature would be a different class on each side.

plugins {
    kotlin("jvm")
    `maven-publish`
}

val paperApi: String by rootProject.extra

dependencies {
    "compileOnly"(paperApi)
}

kotlin {
    explicitApi()
}

java {
    withSourcesJar()
}

publishing {
    publications {
        create<MavenPublication>("api") {
            artifactId = "metro-api"
            from(components["java"])
        }
    }
}
