package com.slayerdex;

import com.slayerdex.DexView.Filter;
import com.slayerdex.DexView.Sort;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class DexViewTest
{
    private static final long DAY = 86_400_000L;

    private static DexEntry entry(String name, int[] ivs, int kills, long caught, long last)
    {
        DexEntry e = new DexEntry(name, ivs, caught);
        for (int i = 1; i < kills; i++)
        {
            e.recordKillAt(last);
        }
        return e;
    }

    private static List<DexEntry> sample()
    {
        DexEntry rat = entry("Rat", new int[]{31, 31, 31, 31, 31, 31}, 800, DAY, DAY * 2);
        DexEntry goblin = entry("Goblin", new int[]{12, 4, 22, 8, 0, 19}, 40, DAY * 3, DAY * 9);
        DexEntry spectre = entry("Aberrant spectre", new int[]{28, 21, 19, 31, 4, 30}, 120, DAY * 5, DAY * 5);
        spectre.markShiny();
        return Arrays.asList(rat, goblin, spectre);
    }

    private static String names(List<DexEntry> entries)
    {
        StringBuilder sb = new StringBuilder();
        for (DexEntry e : entries)
        {
            if (sb.length() > 0)
            {
                sb.append(", ");
            }
            sb.append(e.getSpecies());
        }
        return sb.toString();
    }

    @Test
    public void recentPutsTheLastThingYouKilledOnTop()
    {
        assertEquals("Goblin, Aberrant spectre, Rat",
                names(DexView.apply(sample(), "", Filter.ALL, Sort.RECENT)));
    }

    @Test
    public void nameSortsAlphabeticallyIgnoringCase()
    {
        assertEquals("Aberrant spectre, Goblin, Rat",
                names(DexView.apply(sample(), "", Filter.ALL, Sort.NAME)));
    }

    @Test
    public void totalPutsTheBestFirst()
    {
        assertEquals("Rat, Aberrant spectre, Goblin",
                names(DexView.apply(sample(), "", Filter.ALL, Sort.TOTAL)));
    }

    @Test
    public void killsPutsTheMostGroundFirst()
    {
        assertEquals("Rat, Aberrant spectre, Goblin",
                names(DexView.apply(sample(), "", Filter.ALL, Sort.KILLS)));
    }

    @Test
    public void searchMatchesPartOfTheNameInAnyCase()
    {
        assertEquals("Aberrant spectre", names(DexView.apply(sample(), "spec", Filter.ALL, Sort.NAME)));
        assertEquals("Aberrant spectre", names(DexView.apply(sample(), "ABERRANT", Filter.ALL, Sort.NAME)));
        assertEquals("", names(DexView.apply(sample(), "dragon", Filter.ALL, Sort.NAME)));
    }

    @Test
    public void filtersNarrowToPerfectAndShiny()
    {
        assertEquals("Rat", names(DexView.apply(sample(), "", Filter.PERFECT, Sort.NAME)));
        assertEquals("Aberrant spectre", names(DexView.apply(sample(), "", Filter.SHINY, Sort.NAME)));
    }

    @Test
    public void searchAndFilterCombine()
    {
        assertEquals("", names(DexView.apply(sample(), "rat", Filter.SHINY, Sort.NAME)));
        assertEquals("Rat", names(DexView.apply(sample(), "rat", Filter.PERFECT, Sort.NAME)));
    }

    @Test
    public void aRecordSavedBeforeLastKillExistedStillSortsByRecent()
    {
        // lastKill is zero on those, so getLastActive falls back to when it was first caught.
        DexEntry old = new DexEntry("Man", new int[]{1, 1, 1, 1, 1, 1}, DAY * 20);
        DexEntry legacy = new com.google.gson.Gson().fromJson(
                "{\"species\":\"Duck\",\"ivs\":[2,2,2,2,2,2],\"totalKills\":1,\"firstCaught\":"
                        + (DAY * 30) + "}", DexEntry.class);

        assertTrue(legacy.getLastActive() > 0);
        assertEquals("Duck, Man",
                names(DexView.apply(Arrays.asList(old, legacy), "", Filter.ALL, Sort.RECENT)));
    }
}
