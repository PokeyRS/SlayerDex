package com.slayerdex;

class DexEntry
{
    static final int STAT_COUNT = 6;
    static final int MAX_IV = 31;
    static final int PERFECT_TOTAL = STAT_COUNT * MAX_IV;

    private static final int FORMAT_VERSION = 1;

    private int version = FORMAT_VERSION;
    private String species;
    private int[] ivs;
    private boolean shiny;
    private Integer shinyKillNumber;
    private boolean firstAttemptPerfect;
    private int totalKills;
    private long firstCaught;
    private long lastKill;
    private Integer killsToPerfect;
    private Integer killsToShiny;
    private Integer killsToPerfectShiny;

    DexEntry()
    {
    }

    DexEntry(String species, int[] ivs, long caughtAt)
    {
        this.species = species;
        this.ivs = ivs;
        this.totalKills = 1;
        this.firstCaught = caughtAt;
        this.lastKill = caughtAt;
        this.firstAttemptPerfect = isPerfect();
        updateMilestones();
    }

    String getSpecies()
    {
        return species;
    }

    int getIv(Stat stat)
    {
        return ivs[stat.ordinal()];
    }

    int getIvTotal()
    {
        int total = 0;
        for (int iv : ivs)
        {
            total += iv;
        }
        return total;
    }

    boolean isPerfect()
    {
        return getIvTotal() == PERFECT_TOTAL;
    }

    boolean isShiny()
    {
        return shiny;
    }

    boolean isFirstAttemptPerfect()
    {
        return firstAttemptPerfect;
    }

    int getTotalKills()
    {
        return totalKills;
    }

    long getFirstCaught()
    {
        return firstCaught;
    }

    // Null until reached.
    Integer getShinyKillNumber()
    {
        return shinyKillNumber;
    }

    Integer getKillsToPerfect()
    {
        return killsToPerfect;
    }

    Integer getKillsToPerfectShiny()
    {
        return killsToPerfectShiny;
    }

    String getIvString()
    {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ivs.length; i++)
        {
            if (i > 0)
            {
                sb.append('/');
            }
            sb.append(ivs[i]);
        }
        return sb.toString();
    }

    // Zero on anything saved before this field existed, which is why every read goes
    // through getLastActive rather than touching it directly.
    long getLastActive()
    {
        return lastKill > 0 ? lastKill : firstCaught;
    }

    void recordKill()
    {
        totalKills++;
    }

    void recordKillAt(long now)
    {
        totalKills++;
        lastKill = now;
    }

    void applyUpgrade(Stat stat, int value)
    {
        ivs[stat.ordinal()] = value;
        updateMilestones();
    }

    void markShiny()
    {
        shiny = true;
        // shinyKillNumber is what the panel would show ("shiny on kill 412"); killsToShiny is
        // the milestone series alongside killsToPerfect. Same number, kept apart so the two
        // can diverge later without a save migration.
        shinyKillNumber = totalKills;
        killsToShiny = totalKills;
        updateMilestones();
    }

    boolean isValid()
    {
        return isUsableSpecies(species) && ivs != null && ivs.length == STAT_COUNT;
    }

    // An entity with no name in the cache comes back as the string "null" rather than as a
    // java null, so a Tempoross kill put an entry called null in the dex.
    static boolean isUsableSpecies(String species)
    {
        return species != null && !species.isEmpty() && !"null".equalsIgnoreCase(species);
    }

    private void updateMilestones()
    {
        if (killsToPerfect == null && isPerfect())
        {
            killsToPerfect = totalKills;
        }
        if (killsToPerfectShiny == null && shiny && isPerfect())
        {
            killsToPerfectShiny = totalKills;
        }
    }
}
