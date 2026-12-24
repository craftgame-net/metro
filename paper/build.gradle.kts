plugins {
    kotlin("jvm")
    id("dev.detekt")
}

/** The `:api` and `:core` jars, unpacked into the plugin jar so the server needs no extra library. */
val bundled: Configuration by configurations.creating {
    isTransitive = false
}

val paperApi: String by rootProject.extra

dependencies {
    implementation(project(":api"))
    implementation(project(":core"))
    bundled(project(":api"))
    bundled(project(":core"))
    compileOnly(paperApi)
    testImplementation(paperApi)
}

detekt {
    baseline = rootProject.file("config/detekt/baseline.xml")
}

val fileVersion: String by rootProject.extra

tasks {
    processResources {
        val props = mapOf("version" to version)
        inputs.properties(props)
        filteringCharset = "UTF-8"
        filesMatching("plugin.yml") {
            expand(props)
        }
    }

    jar {
        archiveFileName = "Metro-Paper-$fileVersion.jar"
        destinationDirectory = rootProject.layout.buildDirectory.dir("libs")
        from(bundled.elements.map { files -> files.map { zipTree(it) } }) {
            exclude("META-INF/MANIFEST.MF")
        }
    }
}
