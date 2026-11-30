import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.jlleitschuh.gradle.ktlint.KtlintExtension

// Version embedded in paper-plugin.yml and in the jar names.
// CI builds: "<mcVersion>-b<BUILD_NUMBER>" (+ commit in paper-plugin.yml); local builds: "<mcVersion>-local".
val mcVersion: String = providers.gradleProperty("mcVersion").get()
val buildNumber: String? = providers.environmentVariable("BUILD_NUMBER").orNull
val commitHash: String? = providers.environmentVariable("GITHUB_SHA").orNull?.take(7)
val distributionVersion: String = if (buildNumber != null) "$mcVersion-b$buildNumber" else "$mcVersion-local"
val pluginVersion: String = if (commitHash != null) "$distributionVersion+$commitHash" else distributionVersion

// The :plugins project itself has no code; only its own jar is disabled so the distribution zips below still run
tasks.withType<Jar>().configureEach {
    enabled = false
}

// Captured here because `libs` inside `subprojects {}` would be looked up on each subproject, which lacks it
val catalog = libs

subprojects {
    apply(plugin = "com.gradleup.shadow")
    // Lints Kotlin sources and build scripts as part of `check`; rules are configured in the root .editorconfig
    apply(plugin = "org.jlleitschuh.gradle.ktlint")

    extensions.configure<KtlintExtension> {
        version.set(catalog.versions.ktlint)
    }

    dependencies {
        compileOnly(project(":folia-api"))

        // Plugins only get these at runtime from the server, so unit tests need them on their own classpath
        testImplementation(project(":folia-api"))
        testImplementation(catalog.kotlinx.coroutines.core)
        testImplementation(catalog.kotlinx.serialization.core)
        testImplementation(kotlin("test"))
        testImplementation(platform(catalog.junit.bom))
        testImplementation(catalog.junit.jupiter)
        testRuntimeOnly(catalog.junit.platform.launcher)
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }

    if (name.startsWith("plugin-")) {
        // plugin-tool-swap -> Vanilife-ToolSwap-<version>.jar, matching the AzisabaNetwork.Vanilife.ToolSwap plugin name
        val displayName = name.removePrefix("plugin-").split('-').joinToString("") { part ->
            part.replaceFirstChar(Char::uppercaseChar)
        }
        tasks.named<ShadowJar>("shadowJar") {
            archiveBaseName.set("Vanilife-$displayName")
            archiveVersion.set(distributionVersion)
        }

        tasks.named<ProcessResources>("processResources") {
            val injectedVersion = pluginVersion
            inputs.property("pluginVersion", injectedVersion)
            filesMatching("paper-plugin.yml") {
                filter { line -> if (line.startsWith("version:")) "version: '$injectedVersion'" else line }
            }
        }
    }

    tasks.named<ShadowJar>("shadowJar") {
        archiveClassifier.set("")
        if (project.path == ":plugins:plugin-runtime") {
            dependsOn(":plugins:common:shadowJar")
        } else {
            dependencies {
                exclude(dependency("org.jetbrains.kotlin:.*"))
                exclude(dependency("org.jetbrains.kotlinx:.*"))
            }
        }
    }
}

gradle.projectsEvaluated {
    val pluginProjects = subprojects.filter { it.name.startsWith("plugin-") }
    val pluginShadowJarTasks = pluginProjects.map { it.tasks.named<ShadowJar>("shadowJar") }
    val pluginShadowJarFiles = pluginProjects.map { project ->
        project.tasks.named<ShadowJar>("shadowJar").flatMap { it.archiveFile }
    }

    tasks.register("shadowPluginModules") {
        group = "build"
        description = "Builds shadow JARs for plugin modules under :plugins."
        dependsOn(pluginShadowJarTasks)
    }

    // Everything a server needs from this repository besides the server jar: build/dist/vanilife-plugins-<version>.zip
    tasks.register<Zip>("distPlugins") {
        group = "distribution"
        description = "Packs all plugin JARs into a zip that extracts into a server's root directory."
        archiveFileName.set("vanilife-plugins-$distributionVersion.zip")
        destinationDirectory.set(rootProject.layout.buildDirectory.dir("dist"))
        from(pluginShadowJarFiles) {
            into("plugins")
        }
    }

    // Configuration of third-party plugins (BetterHud, BetterModel, ...) kept in plugin-configs/
    tasks.register<Zip>("distConfigs") {
        group = "distribution"
        description = "Packs plugin-configs/ into a zip that extracts into a server's root directory."
        archiveFileName.set("vanilife-configs-$distributionVersion.zip")
        destinationDirectory.set(rootProject.layout.buildDirectory.dir("dist"))
        from(rootProject.layout.projectDirectory.dir("plugin-configs")) {
            into("plugins")
            exclude("ToDo")
        }
    }

    tasks.register<Sync>("collectPluginJars") {
        group = "build"
        description = "Builds shadow JARs for plugin modules and collects them into build/plugins."
        from(pluginShadowJarFiles)
        into(rootProject.layout.buildDirectory.dir("plugins"))
    }

    listOf("runServer", "runDevServer").forEach { taskName ->
        (rootProject.findProject(":folia-server")?.tasks?.findByName(taskName) as? JavaExec)?.apply {
            dependsOn(pluginShadowJarTasks)
            // On Windows the console encoding defaults to the system code page (MS932), which garbles Japanese
            // log output (e.g. PostgreSQL error messages) in IDE consoles, so force UTF-8.
            jvmArgs("-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
            argumentProviders.add(
                objects.newInstance(AddPluginArgumentProvider::class.java).apply {
                    pluginJars.from(pluginShadowJarFiles)
                },
            )
        }
    }
}

abstract class AddPluginArgumentProvider : CommandLineArgumentProvider {
    @get:InputFiles
    abstract val pluginJars: ConfigurableFileCollection

    override fun asArguments(): Iterable<String> =
        pluginJars.files.flatMap { listOf("--add-plugin", it.absolutePath) }
}
