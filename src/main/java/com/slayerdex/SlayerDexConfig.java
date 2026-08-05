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

    @ConfigSection(
            name = "Discord webhook",
            description = "Post your milestones to a Discord channel",
            position = 1,
            closedByDefault = true
    )
    String webhook = "webhook";

    // The warning sits on the checkbox rather than the url field. ConfigPanel fires a text
    // field's change on focusLost without checking whether it changed, so on the url it
    // popped every time you clicked in and back out.
    @ConfigItem(
            keyName = "webhookEnabled",
            name = "Enable webhook",
            description = "Post your milestones to a Discord channel",
            section = webhook,
            position = 1,
            warning = "This feature submits your IP address to a 3rd-party server not controlled"
                    + " or verified by RuneLite developers"
    )
    default boolean webhookEnabled()
    {
        return false;
    }

    @ConfigItem(
            keyName = "webhookUrl",
            name = "Webhook URL",
            description = "Paste a Discord webhook URL to post milestones to that channel",
            section = webhook,
            position = 2
    )
    default String webhookUrl()
    {
        return "";
    }

    @ConfigItem(
            keyName = "webhookFirstCatch",
            name = "First catches",
            description = "Post the first time you catch a species. Off by default, early on"
                    + " this is most of your kills.",
            section = webhook,
            position = 3
    )
    default boolean webhookFirstCatch()
    {
        return false;
    }

    @ConfigItem(
            keyName = "webhookPerfect",
            name = "Perfects",
            description = "Post when a species reaches all 31s",
            section = webhook,
            position = 4
    )
    default boolean webhookPerfect()
    {
        return true;
    }

    @ConfigItem(
            keyName = "webhookShiny",
            name = "Shinies",
            description = "Post when you catch a shiny",
            section = webhook,
            position = 5
    )
    default boolean webhookShiny()
    {
        return true;
    }

    @ConfigItem(
            keyName = "webhookPerfectShiny",
            name = "Perfect shinies",
            description = "Post when a species is both perfect and shiny",
            section = webhook,
            position = 6
    )
    default boolean webhookPerfectShiny()
    {
        return true;
    }
}
