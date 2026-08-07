package com.slayerdex;

import com.slayerdex.DexWebhook.Milestone;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class DexWebhookTest
{
    private static final java.util.function.Predicate<Milestone> ALL = m -> true;
    private static final java.util.function.Predicate<Milestone> NONE = m -> false;

    private static DexEntry perfectShinyNow()
    {
        DexEntry entry = new DexEntry("Venator", new int[]{31, 31, 31, 31, 31, 31}, 0L);
        entry.recordKill();
        entry.markShiny();
        return entry;
    }

    private static DexEntry plain()
    {
        return new DexEntry("Rat", new int[]{12, 4, 22, 8, 0, 19}, 0L);
    }

    @Test
    public void oneKillThatIsEverythingReportsOnlyTheRarestThing()
    {
        DexEntry entry = perfectShinyNow();
        CatchResult result = new CatchResult(entry, true, null, 0, true, true);

        assertEquals(Milestone.PERFECT_SHINY, DexWebhook.highest(result, ALL));
    }

    @Test
    public void aDisabledMilestoneFallsThroughToTheNextOne()
    {
        DexEntry entry = perfectShinyNow();
        CatchResult result = new CatchResult(entry, true, null, 0, true, true);

        assertEquals(Milestone.SHINY,
                DexWebhook.highest(result, m -> m != Milestone.PERFECT_SHINY));
        assertEquals(Milestone.PERFECT, DexWebhook.highest(result,
                m -> m != Milestone.PERFECT_SHINY && m != Milestone.SHINY));
    }

    @Test
    public void everythingOffSendsNothing()
    {
        CatchResult result = new CatchResult(perfectShinyNow(), true, null, 0, true, true);

        assertNull(DexWebhook.highest(result, NONE));
    }

    @Test
    public void anOrdinaryKillIsNotAMilestone()
    {
        CatchResult result = new CatchResult(plain(), false, Stat.ATTACK, 4, false, false);

        assertNull(DexWebhook.highest(result, ALL));
    }

    @Test
    public void aPlainFirstCatchReportsAsAFirstCatch()
    {
        CatchResult result = new CatchResult(plain(), true, null, 0, false, false);

        assertEquals(Milestone.FIRST_CATCH, DexWebhook.highest(result, ALL));
    }

    @Test
    public void perfectShinyOnlyFiresOnTheKillThatCompletedThePair()
    {
        DexEntry entry = perfectShinyNow();
        // A later kill on an entry that is already both should not report it again.
        entry.recordKill();
        CatchResult result = new CatchResult(entry, false, null, 0, false, false);

        assertNull(DexWebhook.highest(result, ALL));
    }

    @Test
    public void theStatsSitOnTwoLinesOfThree()
    {
        String[] lines = DexWebhook.message("PokeyRS", Milestone.FIRST_CATCH, plain()).split("\n");

        assertEquals(4, lines.length);
        assertTrue(lines[1].contains("Attack") && lines[1].contains("Strength")
                && lines[1].contains("Defence"));
        assertTrue(lines[2].contains("Ranged") && lines[2].contains("Magic")
                && lines[2].contains("Hitpoints"));
    }

    @Test
    public void theTotalIsAHeaderOnItsOwnLine()
    {
        assertTrue(DexWebhook.message("PokeyRS", Milestone.FIRST_CATCH, plain())
                .endsWith("\n### Total IVs 65/186"));
    }

    @Test
    public void everyStatIsNamedInFull()
    {
        String message = DexWebhook.message("PokeyRS", Milestone.FIRST_CATCH, plain());

        for (Stat stat : Stat.values())
        {
            assertTrue(stat.getDisplayName(), message.contains(stat.getDisplayName()));
        }
    }

    @Test
    public void eachMilestoneCarriesItsOwnMarker()
    {
        DexEntry shiny = plain();
        shiny.markShiny();

        String first = DexWebhook.message("PokeyRS", Milestone.FIRST_CATCH, plain());
        String shinyLine = DexWebhook.message("PokeyRS", Milestone.SHINY, shiny);
        String perfect = DexWebhook.message("PokeyRS", Milestone.PERFECT, perfectShinyNow());
        String both = DexWebhook.message("PokeyRS", Milestone.PERFECT_SHINY, perfectShinyNow());

        assertTrue(first.contains("caught a new **Rat** for the first time!"));
        assertTrue(shinyLine.contains("caught a shiny **Rat**"));
        assertTrue(perfect.contains("maxed **Venator**"));
        assertTrue(both.contains("maxed a shiny **Venator**"));

        // The rarest carries both marks rather than a third symbol nobody has to learn.
        assertTrue(both.startsWith(shinyLine.substring(0, 2) + perfect.substring(0, 2)));
    }

    @Test
    public void thePlayerAndSpeciesAreBold()
    {
        String message = DexWebhook.message("PokeyRS", Milestone.FIRST_CATCH, plain());

        assertTrue(message.contains("**PokeyRS**"));
        assertTrue(message.contains("**Rat**"));
    }
}
