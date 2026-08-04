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
    public void theEmbedNamesThePlayerAndTheSpecies()
    {
        DexWebhook.Embed embed =
                DexWebhook.embed("PokeyRS", Milestone.PERFECT_SHINY, perfectShinyNow());

        assertTrue(embed.getTitle().contains("Venator"));
        assertTrue(embed.getDescription().contains("PokeyRS"));
        assertTrue(embed.getDescription().contains("31/31/31/31/31/31"));
        assertEquals(DexPalette.PERFECT.getRGB() & 0xFFFFFF, embed.getColor());
    }

    @Test
    public void aShinyEmbedUsesTheShinyColour()
    {
        DexEntry entry = plain();
        entry.markShiny();

        DexWebhook.Embed embed = DexWebhook.embed("PokeyRS", Milestone.SHINY, entry);

        assertEquals(DexPalette.SHINY.getRGB() & 0xFFFFFF, embed.getColor());
        assertTrue(embed.getTitle().startsWith("Shiny Rat"));
    }
}
