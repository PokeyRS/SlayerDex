package com.slayerdex;

import com.google.gson.Gson;
import net.runelite.http.api.RuneLiteAPI;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class DexEntryTest
{
    private static final Gson GSON = RuneLiteAPI.GSON;

    @Test
    public void roundTripPreservesRecord()
    {
        DexEntry entry = new DexEntry("Goblin", new int[]{12, 31, 8, 0, 4, 22}, 1717459200000L);
        entry.recordKill();
        entry.applyUpgrade(Stat.DEFENCE, 27);
        entry.markShiny();

        DexEntry restored = GSON.fromJson(GSON.toJson(entry), DexEntry.class);

        assertTrue(restored.isValid());
        assertEquals("Goblin", restored.getSpecies());
        assertEquals("12/31/27/0/4/22", restored.getIvString());
        assertEquals(entry.getIvTotal(), restored.getIvTotal());
        assertEquals(2, restored.getTotalKills());
        assertTrue(restored.isShiny());
        assertFalse(restored.isFirstAttemptPerfect());
    }

    @Test
    public void roundTripKeepsUnreachedMilestonesNull()
    {
        DexEntry entry = new DexEntry("Goblin", new int[]{1, 1, 1, 1, 1, 1}, 0L);

        DexEntry restored = GSON.fromJson(GSON.toJson(entry), DexEntry.class);

        assertFalse(restored.isPerfect());
        assertFalse(restored.isShiny());
        assertEquals(1, restored.getTotalKills());
    }

    @Test
    public void anUnnamedEntityIsNotASpecies()
    {
        // The cache returns the string "null" for anything without a name, which is how a
        // Tempoross kill produced an entry called null.
        assertFalse(DexEntry.isUsableSpecies("null"));
        assertFalse(DexEntry.isUsableSpecies("NULL"));
        assertFalse(DexEntry.isUsableSpecies(null));
        assertFalse(DexEntry.isUsableSpecies(""));
        assertTrue(DexEntry.isUsableSpecies("Tempoross"));
        assertTrue(DexEntry.isUsableSpecies("Goblin"));
    }

    @Test
    public void aRecordNamedNullIsDiscardedOnLoad()
    {
        DexEntry unnamed = GSON.fromJson(
                "{\"species\":\"null\",\"ivs\":[7,9,24,9,28,20],\"totalKills\":1}", DexEntry.class);

        assertFalse(unnamed.isValid());
    }

    @Test
    public void malformedRecordIsRejected()
    {
        assertFalse(GSON.fromJson("{\"species\":\"Goblin\"}", DexEntry.class).isValid());
        assertFalse(GSON.fromJson("{\"ivs\":[1,2,3]}", DexEntry.class).isValid());
        assertNotNull(GSON.fromJson("{}", DexEntry.class));
    }

    @Test
    public void perfectFreshCatchIsFlaggedOnTheFirstKill()
    {
        DexEntry entry = new DexEntry("Goblin", new int[]{31, 31, 31, 31, 31, 31}, 0L);

        assertTrue(entry.isPerfect());
        assertTrue(entry.isFirstAttemptPerfect());
        assertEquals(DexEntry.PERFECT_TOTAL, entry.getIvTotal());
    }

    @Test
    public void upgradeThatCompletesTheSetRecordsTheMilestone()
    {
        DexEntry entry = new DexEntry("Goblin", new int[]{31, 31, 31, 31, 31, 30}, 0L);
        assertFalse(entry.isFirstAttemptPerfect());

        entry.recordKill();
        entry.applyUpgrade(Stat.HITPOINTS, 31);

        assertTrue(entry.isPerfect());
        assertFalse(entry.isFirstAttemptPerfect());
    }
}
