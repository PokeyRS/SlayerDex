package com.slayerdex;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;

/**
 * Per-species storage scoped to the logged in RuneScape profile, so every account keeps its
 * own dex and it follows the player between clients via their RuneLite account.
 */
@Slf4j
@Singleton
class DexStore
{
    private static final String CONFIG_GROUP = "slayerdex";
    private static final String KEY_PREFIX = "entry_";

    private final ConfigManager configManager;
    private final Gson gson;

    @Inject
    DexStore(ConfigManager configManager, Gson gson)
    {
        this.configManager = configManager;
        this.gson = gson;
    }

    Map<String, DexEntry> load()
    {
        Map<String, DexEntry> collection = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        String profileKey = configManager.getRSProfileKey();
        if (profileKey == null)
        {
            return collection;
        }

        List<String> keys = configManager.getRSProfileConfigurationKeys(CONFIG_GROUP, profileKey, KEY_PREFIX);
        for (String key : keys)
        {
            String json = configManager.getRSProfileConfiguration(CONFIG_GROUP, key);
            if (json == null)
            {
                continue;
            }

            try
            {
                DexEntry entry = gson.fromJson(json, DexEntry.class);
                if (entry == null || !entry.isValid())
                {
                    log.warn("SlayerDex: discarding malformed record for {}", key);
                    continue;
                }
                collection.put(entry.getSpecies(), entry);
            }
            catch (JsonSyntaxException e)
            {
                log.warn("SlayerDex: could not read record for {}", key, e);
            }
        }

        return collection;
    }

    void save(DexEntry entry)
    {
        String key = keyFor(entry.getSpecies());
        if (key == null)
        {
            return;
        }

        configManager.setRSProfileConfiguration(CONFIG_GROUP, key, gson.toJson(entry));
    }

    // ConfigManager throws on a key containing a colon. No OSRS npc name has one, but the call
    // sites are event handlers where an exception would take out kill tracking as well.
    private static String keyFor(String species)
    {
        return species.indexOf(':') == -1 ? KEY_PREFIX + species : null;
    }
}
