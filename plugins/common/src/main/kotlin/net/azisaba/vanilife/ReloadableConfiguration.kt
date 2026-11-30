package net.azisaba.vanilife

import com.charleskorn.kaml.PolymorphismStyle
import com.charleskorn.kaml.Yaml
import com.charleskorn.kaml.YamlConfiguration
import kotlinx.serialization.KSerializer
import org.bukkit.plugin.Plugin
import java.util.concurrent.atomic.AtomicReference
import kotlin.io.path.readText

const val DEFAULT_CONFIG_FILE_NAME: String = "config.yml"

val defaultYaml: Yaml = Yaml(
    configuration = YamlConfiguration(
        polymorphismStyle = PolymorphismStyle.Property,
        polymorphismPropertyName = "kind",
    )
)

fun <T : Any> Plugin.reloadableConfig(default: T, serializer: KSerializer<T>): ReloadableConfiguration<T> {
    val reloadableConfig = ReloadableConfiguration(DEFAULT_CONFIG_FILE_NAME, defaultYaml, default, serializer)
    reloadableConfig.bootstrap(this)
    return reloadableConfig
}

class ReloadableConfiguration<T : Any>(
    val name: String,
    private val yaml: Yaml,
    private val default: T,
    private val serializer: KSerializer<T>,
) : ConfigurationHolder<T> {
    private val reference: AtomicReference<T?> = AtomicReference(null)

    override fun value(): T = reference.get()
        ?: throw IllegalStateException("You are trying to access configuration too early")

    fun bootstrap(plugin: Plugin) {
        val dataFolder = plugin.dataFolder.toPath()
        DefaultFiles(dataFolder).sync(
            mapOf(name to yaml.encodeToString(serializer, default)),
            restoreDeleted = true,
        )
        val path = dataFolder.resolve(name)

        val pathContent = path.readText()
        val config = yaml.decodeFromString(serializer, pathContent)

        reference.set(config)
    }
}
