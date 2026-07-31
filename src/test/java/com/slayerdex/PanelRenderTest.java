package com.slayerdex;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * Covers the states a player cannot reach on demand. A shiny is 1 in 4096 and a perfect
 * is around 800 kills, so the branches that render them are never exercised by hand and
 * would otherwise first run on somebody else's machine.
 */
public class PanelRenderTest
{
    private static final int[] PERFECT = {31, 31, 31, 31, 31, 31};
    private static final int[] MIDDLING = {12, 31, 8, 0, 4, 22};

    @Test
    public void theHelpIconResolvesItsResource()
    {
        // ICON_IDLE and ICON_ACTIVE are static finals on the panel. A wrong resource path
        // throws in the initialiser, which takes the whole panel down on startup rather
        // than only when the guide is opened.
        assertNotNull(DexGuide.questionIcon(true));
        assertNotNull(DexGuide.questionIcon(false));
        assertEquals(16, DexGuide.questionIcon(true).getIconWidth());
        assertEquals(16, DexGuide.questionIcon(true).getIconHeight());
    }

    @Test
    public void theGuideBuilds()
    {
        assertNotNull(new DexGuide());
    }

    @Test
    public void theDetailViewBuildsForEveryMilestoneCombination()
    {
        assertNotNull(new DexEntryDetail(plain()));
        assertNotNull(new DexEntryDetail(perfectOnly()));
        assertNotNull(new DexEntryDetail(shinyOnly()));
        assertNotNull(new DexEntryDetail(perfectThenShiny()));
        assertNotNull(new DexEntryDetail(shinyThenPerfect()));
        assertNotNull(new DexEntryDetail(firstAttemptPerfect()));
    }

    @Test
    public void shinyOnAPerfectEntryKeepsTheStatsAndStampsPerfectShiny()
    {
        DexEntry entry = perfectThenShiny();

        assertTrue(entry.isPerfect());
        assertTrue(entry.isShiny());
        assertEquals("31/31/31/31/31/31", entry.getIvString());
        assertEquals(Integer.valueOf(1), entry.getKillsToPerfect());
        assertEquals(Integer.valueOf(3), entry.getShinyKillNumber());
        assertEquals(Integer.valueOf(3), entry.getKillsToPerfectShiny());
    }

    @Test
    public void perfectOnAShinyEntryStampsPerfectShinyAtTheLaterKill()
    {
        DexEntry entry = shinyThenPerfect();

        assertEquals(Integer.valueOf(1), entry.getShinyKillNumber());
        assertEquals(Integer.valueOf(2), entry.getKillsToPerfect());
        assertEquals(Integer.valueOf(2), entry.getKillsToPerfectShiny());
    }

    @Test
    public void unreachedMilestonesStayNullRatherThanZero()
    {
        DexEntry entry = plain();

        assertNull(entry.getKillsToPerfect());
        assertNull(entry.getShinyKillNumber());
        assertNull(entry.getKillsToPerfectShiny());
    }

    private static DexEntry plain()
    {
        return new DexEntry("Goblin", MIDDLING.clone(), 1717459200000L);
    }

    private static DexEntry perfectOnly()
    {
        return new DexEntry("Goblin", PERFECT.clone(), 1717459200000L);
    }

    private static DexEntry shinyOnly()
    {
        DexEntry entry = plain();
        entry.markShiny();
        return entry;
    }

    private static DexEntry perfectThenShiny()
    {
        DexEntry entry = perfectOnly();
        entry.recordKill();
        entry.recordKill();
        entry.markShiny();
        return entry;
    }

    private static DexEntry shinyThenPerfect()
    {
        DexEntry entry = new DexEntry("Goblin", new int[]{31, 31, 31, 31, 31, 30}, 1717459200000L);
        entry.markShiny();
        entry.recordKill();
        entry.applyUpgrade(Stat.HITPOINTS, 31);
        return entry;
    }

    private static DexEntry firstAttemptPerfect()
    {
        return new DexEntry("Goblin", PERFECT.clone(), 1717459200000L);
    }
}
