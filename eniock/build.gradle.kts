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

    // Dev helper: writes `javap -p` of every Minecraft class to build/mcapi.txt.gz (printed in CI).
    register("dumpAllApi") {
        val cp = sourceSets.main.get().compileClasspath
        doLast {
            val jars = cp.files.filter { it.name.endsWith(".jar") && it.name.contains("minecraft") }
            jars.forEach { println("JAR: $it") }
            val out = layout.buildDirectory.file("mcapi.txt").get().asFile
            out.parentFile.mkdirs()
            out.writeText("")
            val path = jars.joinToString(File.pathSeparator)
            val names = jars.flatMap { j ->
                java.util.zip.ZipFile(j).use { z ->
                    z.entries().asSequence().map { it.name }
                        .filter { it.endsWith(".class") && (it.startsWith("net/minecraft/") || it.startsWith("com/mojang/blaze3d/")) }
                        .map { it.removeSuffix(".class").replace('/', '.') }.toList()
                }
            }.distinct()
            println("classes: ${names.size}")
            names.chunked(400).forEach { chunk ->
                val proc = ProcessBuilder(listOf("javap", "-p", "-cp", path) + chunk).redirectErrorStream(true).start()
                out.appendText(proc.inputStream.bufferedReader().readText())
                proc.waitFor()
            }
        }
    }
}

loom {
    runs {
        named("client") {
            providers.gradleProperty("selftest").orNull?.let { vmArg("-Deniock.selftest=$it") }
        }
    }
}
