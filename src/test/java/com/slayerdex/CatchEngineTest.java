package com.slayerdex;

import java.util.Random;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class CatchEngineTest
{
    private static final String GOBLIN = "Goblin";

    @Test
    public void freshCatchRollsEveryStatInRange()
    {
        CatchEngine engine = new CatchEngine(new Random(1));

        for (int i = 0; i < 500; i++)
        {
            DexEntry entry = engine.onKill(GOBLIN + i, null, 0L).getEntry();
            for (Stat stat : Stat.values())
            {
                int iv = entry.getIv(stat);
                assertTrue(iv >= 0 && iv <= DexEntry.MAX_IV);
            }
            assertEquals(1, entry.getTotalKills());
        }
    }

    @Test
    public void entryNeverLosesGround()
    {
        CatchEngine engine = new CatchEngine(new Random(7));
        DexEntry entry = engine.onKill(GOBLIN, null, 0L).getEntry();

        int[] previous = snapshot(entry);
        for (int kill = 0; kill < 20_000; kill++)
        {
            engine.onKill(GOBLIN, entry, 0L);
            int[] current = snapshot(entry);
            for (Stat stat : Stat.values())
            {
                assertTrue(current[stat.ordinal()] >= previous[stat.ordinal()]);
            }
            previous = current;
        }
    }

    @Test
    public void anUpgradeMovesExactlyOneStat()
    {
        CatchEngine engine = new CatchEngine(new Random(11));
        DexEntry entry = engine.onKill(GOBLIN, null, 0L).getEntry();

        int upgrades = 0;
        for (int kill = 0; kill < 20_000; kill++)
        {
            int[] before = snapshot(entry);
            CatchResult result = engine.onKill(GOBLIN, entry, 0L);
            int[] after = snapshot(entry);

            int changed = 0;
            for (int i = 0; i < before.length; i++)
            {
                if (before[i] != after[i])
                {
                    changed++;
                }
            }

            if (result.getImprovedStat() == null)
            {
                assertEquals(0, changed);
            }
            else
            {
                assertEquals(1, changed);
                Stat stat = result.getImprovedStat();
                assertEquals(before[stat.ordinal()], result.getImprovedFrom());
                assertTrue(after[stat.ordinal()] > result.getImprovedFrom());
                upgrades++;
            }
        }

        assertTrue(upgrades > 0);
    }

    @Test
    public void killCountTracksEveryKillNotJustUpgrades()
    {
        CatchEngine engine = new CatchEngine(new Random(3));
        DexEntry entry = engine.onKill(GOBLIN, null, 0L).getEntry();

        for (int kill = 0; kill < 250; kill++)
        {
            engine.onKill(GOBLIN, entry, 0L);
        }

        assertEquals(251, entry.getTotalKills());
    }

    @Test
    public void shinyPreservesStatsAndOnlyTriggersOnce()
    {
        CatchEngine engine = new CatchEngine(new AlwaysShinyRandom());
        CatchResult first = engine.onKill(GOBLIN, null, 0L);
        DexEntry entry = first.getEntry();

        assertTrue(first.isNewShiny());
        assertTrue(entry.isShiny());
        assertTrue(entry.isFirstAttemptPerfect());
        assertEquals("31/31/31/31/31/31", entry.getIvString());

        CatchResult second = engine.onKill(GOBLIN, entry, 0L);
        assertFalse(second.isNewShiny());
        assertTrue(entry.isShiny());
        assertEquals("31/31/31/31/31/31", entry.getIvString());
    }

    @Test
    public void firstCatchIsReportedOnlyOnce()
    {
        CatchEngine engine = new CatchEngine(new Random(5));

        CatchResult first = engine.onKill(GOBLIN, null, 0L);
        assertTrue(first.isFirstCatch());
        assertTrue(first.isNotable());
        assertNull(first.getImprovedStat());

        CatchResult second = engine.onKill(GOBLIN, first.getEntry(), 0L);
        assertFalse(second.isFirstCatch());
        assertNotNull(second.getEntry());
    }

    @Test
    public void newPerfectIsAnnouncedOnTheKillThatCompletesTheSet()
    {
        CatchEngine engine = new CatchEngine(new Random(13));
        DexEntry entry = engine.onKill(GOBLIN, null, 0L).getEntry();

        int announcements = 0;
        for (int kill = 0; kill < 20_000; kill++)
        {
            if (engine.onKill(GOBLIN, entry, 0L).isNewPerfect())
            {
                announcements++;
            }
        }

        assertTrue(entry.isPerfect());
        assertEquals(1, announcements);
    }

    private static int[] snapshot(DexEntry entry)
    {
        int[] ivs = new int[DexEntry.STAT_COUNT];
        for (Stat stat : Stat.values())
        {
            ivs[stat.ordinal()] = entry.getIv(stat);
        }
        return ivs;
    }

    /**
     * Returns the top of any small roll and zero for the shiny roll, giving a perfect shiny on
     * the first kill without needing to know the order the engine draws in.
     */
    private static final class AlwaysShinyRandom extends Random
    {
        @Override
        public int nextInt(int bound)
        {
            return bound >= 1024 ? 0 : bound - 1;
        }
    }
}
