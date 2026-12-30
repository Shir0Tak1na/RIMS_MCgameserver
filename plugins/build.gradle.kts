plugins {
    java
}

allprojects {
    group = "cn.rims"
    version = "0.9.1-SNAPSHOT"

    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
    }
}

val paperApiVersion = providers.gradleProperty("paperApiVersion").get()

subprojects {
    apply(plugin = "java")

    java {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(25))
        }
    }

    dependencies {
        compileOnly("io.papermc.paper:paper-api:$paperApiVersion")
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(25)
    }

    tasks.withType<ProcessResources>().configureEach {
        filteringCharset = "UTF-8"
        val props = mapOf(
            "version" to project.version.toString(),
            "apiVersion" to providers.gradleProperty("paperPluginApiVersion").get(),
        )
        inputs.properties(props)
        filesMatching(listOf("paper-plugin.yml", "plugin.yml")) {
            expand(props)
        }
    }
}

tasks.register<Sync>("collectJars") {
    group = "build"
    description = "Collect all built RIMS plugin jars into plugins/build/dist"
    subprojects.forEach { sub ->
        dependsOn(sub.tasks.named("jar"))
        from(sub.tasks.named<Jar>("jar").map { it.archiveFile })
    }
    into(layout.buildDirectory.dir("dist"))
}
