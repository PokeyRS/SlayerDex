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
                    configManager.unsetRSProfileConfiguration(CONFIG_GROUP, key);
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

    boolean hasProfile()
    {
        return configManager.getRSProfileKey() != null;
    }

    boolean exists(String species)
    {
        String key = keyFor(species);
        return key != null && configManager.getRSProfileConfiguration(CONFIG_GROUP, key) != null;
    }

    void save(DexEntry entry)
    {
        String key = keyFor(entry.getSpecies());
        if (key == null)
        {
            log.warn("SlayerDex: cannot store {}, the name is not usable as a config key",
                    entry.getSpecies());
            return;
        }

        DexEntry stored = read(key);
        if (isRegression(stored, entry))
        {
            log.warn("SlayerDex: refusing to overwrite {} ({} kills, {} total) with a weaker record"
                    + " ({} kills, {} total)", entry.getSpecies(), stored.getTotalKills(),
                    stored.getIvTotal(), entry.getTotalKills(), entry.getIvTotal());
            return;
        }

        configManager.setRSProfileConfiguration(CONFIG_GROUP, key, gson.toJson(entry));
    }

    // Kills only ever increment and a stat is only ever raised, so a record that came back
    // smaller than the stored one did not come from play. It means the in memory copy was
    // stale and is about to write a fresh roll over a real grind.
    static boolean isRegression(DexEntry stored, DexEntry incoming)
    {
        if (stored == null || !stored.isValid())
        {
            return false;
        }
        return incoming.getTotalKills() < stored.getTotalKills()
                || incoming.getIvTotal() < stored.getIvTotal();
    }

    private DexEntry read(String key)
    {
        String json = configManager.getRSProfileConfiguration(CONFIG_GROUP, key);
        if (json == null)
        {
            return null;
        }
        try
        {
            return gson.fromJson(json, DexEntry.class);
        }
        catch (JsonSyntaxException e)
        {
            return null;
        }
    }

    // ConfigManager throws on a key containing a colon. No OSRS npc name has one, but the call
    // sites are event handlers where an exception would take out kill tracking as well.
    private static String keyFor(String species)
    {
        return species.indexOf(':') == -1 ? KEY_PREFIX + species : null;
    }
}
