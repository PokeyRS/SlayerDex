package com.slayerdex;

import java.util.Random;

class CatchEngine
{
    private static final int UPGRADE_GATE = 10;
    private static final int SHINY_BASE_ODDS = 4096;

    // Descending, so the first threshold the combo clears is the one that applies.
    private static final int[] COMBO_THRESHOLDS = {750, 350, 150, 50};
    private static final int[] COMBO_ODDS = {1024, 1365, 2048, 2731};

    private final Random random;

    private String comboSpecies;
    private int combo;

    CatchEngine()
    {
        this(new Random());
    }

    CatchEngine(Random random)
    {
        this.random = random;
    }

    CatchResult onKill(String species, DexEntry existing, long now)
    {
        advanceCombo(species);

        if (existing == null)
        {
            DexEntry caught = new DexEntry(species, rollIvs(), now);
            boolean shiny = rollShiny(caught);
            return new CatchResult(caught, true, null, 0, shiny, caught.isPerfect());
        }

        existing.recordKillAt(now);
        boolean wasPerfect = existing.isPerfect();

        Stat improved = null;
        int improvedFrom = 0;
        if (random.nextInt(UPGRADE_GATE) == 0)
        {
            int[] challenger = rollIvs();
            Stat stat = pickUpgrade(existing, challenger);
            if (stat != null)
            {
                improved = stat;
                improvedFrom = existing.getIv(stat);
                existing.applyUpgrade(stat, challenger[stat.ordinal()]);
            }
        }

        boolean shiny = rollShiny(existing);
        return new CatchResult(existing, false, improved, improvedFrom, shiny,
                !wasPerfect && existing.isPerfect());
    }

    void reset()
    {
        comboSpecies = null;
        combo = 0;
    }

    private void advanceCombo(String species)
    {
        if (!species.equals(comboSpecies))
        {
            comboSpecies = species;
            combo = 0;
        }
        combo++;
    }

    private int[] rollIvs()
    {
        int[] ivs = new int[DexEntry.STAT_COUNT];
        for (int i = 0; i < ivs.length; i++)
        {
            ivs[i] = random.nextInt(DexEntry.MAX_IV + 1);
        }
        return ivs;
    }

    // A stat is only eligible when the killed NPC rolled higher than the stored entry,
    // which is what stops an entry ever losing ground.
    private Stat pickUpgrade(DexEntry entry, int[] challenger)
    {
        Stat[] eligible = new Stat[DexEntry.STAT_COUNT];
        int count = 0;
        for (Stat stat : Stat.values())
        {
            if (challenger[stat.ordinal()] > entry.getIv(stat))
            {
                eligible[count++] = stat;
            }
        }
        return count == 0 ? null : eligible[random.nextInt(count)];
    }

    private boolean rollShiny(DexEntry entry)
    {
        if (entry.isShiny() || random.nextInt(shinyOdds()) != 0)
        {
            return false;
        }
        entry.markShiny();
        return true;
    }

    private int shinyOdds()
    {
        for (int i = 0; i < COMBO_THRESHOLDS.length; i++)
        {
            if (combo >= COMBO_THRESHOLDS[i])
            {
                return COMBO_ODDS[i];
            }
        }
        return SHINY_BASE_ODDS;
    }
}
