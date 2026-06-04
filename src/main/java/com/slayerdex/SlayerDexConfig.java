package com.slayerdex;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("slayerdex")
public interface SlayerDexConfig extends Config
{
    @ConfigItem(
            keyName = "greeting",
            name = "Login Message",
            description = "Message shown in chat when you log in"
    )
    default String greeting()
    {
        return "SlayerDex loaded. Go catch something.";
    }
}