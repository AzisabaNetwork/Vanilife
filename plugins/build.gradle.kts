import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar

tasks.withType<AbstractArchiveTask>().configureEach {
    enabled = false
}

subprojects {
    apply(plugin = "com.gradleup.shadow")

    dependencies {
        compileOnly(project(":folia-api"))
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
