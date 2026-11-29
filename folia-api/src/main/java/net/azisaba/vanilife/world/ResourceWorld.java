package net.azisaba.vanilife.world;

import net.azisaba.vanilife.Vanilife;
import net.kyori.adventure.key.Key;
import org.bukkit.World;

public interface ResourceWorld extends World {
    float CLOUD_HEIGHT = 192.33F;

    /**
     * Dimension key of the resource world. It no longer contains the season: the world is regenerated
     * at startup when the season has changed (see {@link net.azisaba.vanilife.Season#currentResourceWorldPath()}).
     */
    Key WORLD_KEY = Key.key(Vanilife.NAMESPACE, "resource");
}
