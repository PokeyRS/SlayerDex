package com.slayerdex;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup(SlayerDexConfig.GROUP)
public interface SlayerDexConfig extends Config
{
    String GROUP = "slayerdex";

    // Defaults are dark because the default chatbox is light parchment. On the
    // transparent chatbox the background is dark and these want lighter values.
    @ConfigSection(
            name = "Chat colours",
            description = "Colours used in the SlayerDex chat messages",
            position = 0
    )
    String chatColours = "chatColours";

    @ConfigItem(
            keyName = "pluginNameColor",
            name = "Plugin name",
            description = "Colour of the \"SlayerDex:\" prefix",
            section = chatColours,
            position = 1
    )
    default Color pluginNameColor()
    {
        return new Color(70, 70, 70);
    }

    @ConfigItem(
            keyName = "speciesColor",
            name = "Species name",
            description = "Colour of the monster's name",
            section = chatColours,
            position = 2
    )
    default Color speciesColor()
    {
        return new Color(0, 80, 140);
    }

    @ConfigItem(
            keyName = "improvementColor",
            name = "Stat improvement",
            description = "Colour of the stat that went up, for example \"Attack 21 -> 28 (+7)\"",
            section = chatColours,
            position = 3
    )
    default Color improvementColor()
    {
        return new Color(0, 90, 30);
    }

    @ConfigItem(
            keyName = "shinyColor",
            name = "Shiny",
            description = "Colour of the new shiny announcement",
            section = chatColours,
            position = 4
    )
    default Color shinyColor()
    {
        return new Color(0, 70, 95);
    }

    @ConfigItem(
            keyName = "perfectColor",
            name = "Perfect",
            description = "Colour of the all 31s announcement",
            section = chatColours,
            position = 5
    )
    default Color perfectColor()
    {
        return new Color(115, 50, 0);
    }
}
