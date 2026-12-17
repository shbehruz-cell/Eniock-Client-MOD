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

    // Vanilla does not load mod assets (translations, textures) by itself; bundle the small Fabric resource loader.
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
        options.compilerArgs.add("-Xmaxerrs")
        options.compilerArgs.add("2000")
    }

    jar {
        from("LICENSE")
    }

    // Dev helper: prints the Minecraft jars on the compile classpath (used by the CI API dump).
    register("printMcJars") {
        val cp = sourceSets.main.get().compileClasspath
        doLast {
            cp.files.filter { it.name.endsWith(".jar") && it.name.contains("minecraft") }.forEach { println("MCJAR=" + it.absolutePath) }
        }
    }
}

loom {
    accessWidenerPath = file("src/main/resources/eniock.classtweaker")
    runs {
        named("client") {
            providers.gradleProperty("selftest").orNull?.let {
                vmArg("-Deniock.selftest=$it")
                vmArg("-Dmixin.debug.countInjections=true")
                programArgs("--width", "1600", "--height", "900")
            }
        }
    }
}
