package net.azisaba.vanilife.npc

import com.charleskorn.kaml.Yaml
import kotlinx.serialization.Serializable
import net.azisaba.vanilife.DefaultFiles
import net.azisaba.vanilife.npc.spawn.NpcNaturalSpawner
import kotlin.io.path.readText

private val defaultYaml: Yaml = Yaml.default

internal fun Main.yamlConfig(yaml: Yaml = defaultYaml): Configuration {
    val dataFolder = dataFolder.toPath()
    DefaultFiles(dataFolder).sync(
        mapOf(CONFIG_FILE_NAME to yaml.encodeToString(Configuration.serializer(), Configuration())),
        restoreDeleted = true,
    )
    val pathContent = dataFolder.resolve(CONFIG_FILE_NAME).readText()
    return yaml.decodeFromString(Configuration.serializer(), pathContent)
}

private const val CONFIG_FILE_NAME: String = "config.yml"

@Serializable
internal data class Configuration(
    val naturalSpawner: NpcNaturalSpawner.Configuration = NpcNaturalSpawner.Configuration(),
)
