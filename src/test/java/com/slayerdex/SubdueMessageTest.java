package com.slayerdex;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class SubdueMessageTest
{
    @Test
    public void readsTheRealMessageTheGameSends()
    {
        // Copied verbatim from a client log after an actual Wintertodt, trailing stop included.
        assertEquals("Wintertodt", SubdueMessage.bossFrom(
                "Your subdued Wintertodt count is: <col=ff0000>82</col>."));
    }

    @Test
    public void readsTheBossFromASubdueCount()
    {
        assertEquals("Wintertodt", SubdueMessage.bossFrom(
                "Your subdued Wintertodt count is: <col=ff0000>82</col>"));
        assertEquals("Tempoross", SubdueMessage.bossFrom(
                "Your subdued Tempoross count is: <col=ff0000>7</col>"));
    }

    @Test
    public void copesWithColourTagsAroundTheName()
    {
        assertEquals("Wintertodt", SubdueMessage.bossFrom(
                "Your subdued <col=ff0000>Wintertodt</col> count is: <col=ff0000>1,204</col>"));
    }

    @Test
    public void ignoresOrdinaryKillCounts()
    {
        // These are fought, so the damage rule already credits them and this must not double up.
        assertNull(SubdueMessage.bossFrom("Your Zalcano kill count is: <col=ff0000>41</col>"));
        assertNull(SubdueMessage.bossFrom("Your Zulrah kill count is: <col=ff0000>500</col>"));
        assertNull(SubdueMessage.bossFrom(
                "Your completion count for Chambers of Xeric is: <col=ff0000>12</col>"));
    }

    @Test
    public void ignoresUnrelatedChatter()
    {
        assertNull(SubdueMessage.bossFrom("You subdued the Wintertodt!"));
        assertNull(SubdueMessage.bossFrom("Your Slayer task is complete."));
        assertNull(SubdueMessage.bossFrom(""));
    }
}
