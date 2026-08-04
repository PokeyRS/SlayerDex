package com.slayerdex;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * Regression cover for the overwrite reported in issue 1, where a reconnect left the
 * collection empty, the next kill was taken for a first catch, and a fresh roll was written
 * over a perfect record.
 */
public class DexStoreTest
{
    private static DexEntry perfectAfterAGrind()
    {
        DexEntry entry = new DexEntry("Venator", new int[]{31, 31, 31, 31, 31, 31}, 1717459200000L);
        for (int i = 1; i < 800; i++)
        {
            entry.recordKill();
        }
        return entry;
    }

    private static DexEntry freshRoll()
    {
        return new DexEntry("Venator", new int[]{12, 4, 22, 8, 0, 19}, 1717459200000L);
    }

    @Test
    public void aFreshRollNeverOverwritesAGrind()
    {
        assertTrue(DexStore.isRegression(perfectAfterAGrind(), freshRoll()));
    }

    @Test
    public void fewerKillsIsARegressionEvenAtEqualStats()
    {
        DexEntry stored = perfectAfterAGrind();
        DexEntry incoming = new DexEntry("Venator", new int[]{31, 31, 31, 31, 31, 31}, 1717459200000L);

        assertTrue(DexStore.isRegression(stored, incoming));
    }

    @Test
    public void lowerStatsAreARegressionEvenAtEqualKills()
    {
        DexEntry stored = new DexEntry("Venator", new int[]{31, 31, 31, 31, 31, 31}, 0L);
        DexEntry incoming = new DexEntry("Venator", new int[]{31, 31, 31, 31, 31, 30}, 0L);

        assertTrue(DexStore.isRegression(stored, incoming));
    }

    @Test
    public void normalProgressIsNotARegression()
    {
        DexEntry stored = new DexEntry("Venator", new int[]{31, 31, 31, 31, 31, 30}, 0L);

        DexEntry improved = new DexEntry("Venator", new int[]{31, 31, 31, 31, 31, 30}, 0L);
        improved.recordKill();
        improved.applyUpgrade(Stat.HITPOINTS, 31);

        assertFalse(DexStore.isRegression(stored, improved));
    }

    @Test
    public void anotherKillWithNoUpgradeIsNotARegression()
    {
        DexEntry stored = new DexEntry("Venator", new int[]{12, 4, 22, 8, 0, 19}, 0L);

        DexEntry sameButOneMoreKill = new DexEntry("Venator", new int[]{12, 4, 22, 8, 0, 19}, 0L);
        sameButOneMoreKill.recordKill();

        assertFalse(DexStore.isRegression(stored, sameButOneMoreKill));
    }

    @Test
    public void aGenuinelyNewSpeciesIsNotARegression()
    {
        assertFalse(DexStore.isRegression(null, freshRoll()));
    }

    @Test
    public void aMalformedStoredRecordDoesNotBlockSaving()
    {
        DexEntry malformed = new DexEntry();

        assertFalse(malformed.isValid());
        assertFalse(DexStore.isRegression(malformed, freshRoll()));
    }
}
