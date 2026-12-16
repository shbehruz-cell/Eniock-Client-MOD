plugins {
    alias(libs.plugins.fabric.loom)
}

val archivesBaseName = providers.gradleProperty("archives_base_name").get()

base {
    archivesName = archivesBaseName
    group = providers.gradleProperty("maven_group").get()
    version = "${providers.gradleProperty("mod_version").get()}+${libs.versions.minecraft.get()}"
}

repositories {
    mavenCentral()
    exclusiveContent {
        forRepository {
            maven {
                name = "modrinth"
                url = uri("https://api.modrinth.com/maven")
            }
        }
        filter {
            includeGroup("maven.modrinth")
        }
    }
}

dependencies {
    minecraft(libs.minecraft)
    implementation(libs.fabric.loader)
    compileOnly(libs.modmenu)

    // Vanilla does not load mod assets (translations) by itself; bundle the small Fabric resource loader.
    val fapiVersion = libs.versions.fabric.api.get()
    implementation(fabricApi.module("fabric-api-base", fapiVersion))
    include(fabricApi.module("fabric-api-base", fapiVersion))
    implementation(fabricApi.module("fabric-resource-loader-v1", fapiVersion))
    include(fabricApi.module("fabric-resource-loader-v1", fapiVersion))
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(libs.versions.jdk.get().toInt()))
    }
}

tasks {
    processResources {
        val props = mapOf(
            "version" to project.version,
            "jdk_version" to libs.versions.jdk.get(),
            "minecraft_version" to libs.versions.minecraft.get(),
            "loader_version" to libs.versions.fabric.loader.get()
        )
        inputs.properties(props)
        filesMatching("fabric.mod.json") {
            expand(props)
        }
    }

    withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.release = libs.versions.jdk.get().toInt()
    }

    jar {
        from("LICENSE")
    }

    // Prints Minecraft class signatures into the CI log (dev helper).
    register("dumpApi") {
        val cp = sourceSets.main.get().compileClasspath
        val classes = providers.gradleProperty("dumpClasses").orElse("")
        doLast {
            val jars = cp.files.filter { it.name.endsWith(".jar") }
            jars.filter { it.name.contains("minecraft") }.forEach { println("JAR: $it") }
            val path = jars.joinToString(File.pathSeparator)
            classes.get().split(",").filter { it.isNotBlank() }.forEach { cls ->
                val flags = if (cls.startsWith("!")) listOf("-p", "-c") else listOf("-p")
                val name = cls.removePrefix("!")
                println("===== $name")
                val proc = ProcessBuilder(listOf("javap") + flags + listOf("-cp", path, name)).redirectErrorStream(true).start()
                println(proc.inputStream.bufferedReader().readText())
            }
        }
    }
}

loom {
    runs {
        named("client") {
            providers.gradleProperty("selftest").orNull?.let { vmArg("-Dsmoothmenus.selftest=$it") }
        }
    }
}
