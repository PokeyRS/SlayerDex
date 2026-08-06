package com.slayerdex;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nullable;

/**
 * Wintertodt and Tempoross are subdued rather than killed. No npc of theirs dies in a way
 * the damage rule can credit, so the game's own count message is the only signal that the
 * player took part. Everything that is actually fought still goes through hitsplats.
 */
final class SubdueMessage
{
    // Matches "Your subdued Wintertodt count is: 82", colour tags optional.
    private static final Pattern SUBDUED = Pattern.compile(
            "Your subdued (?:<col=[0-9a-fA-F]{6}>)?(?<boss>.+?)(?:</col>)? count is: ?"
                    + "(?:<col=[0-9a-fA-F]{6}>)?[0-9,]+");

    private SubdueMessage()
    {
    }

    @Nullable
    static String bossFrom(String message)
    {
        Matcher matcher = SUBDUED.matcher(message);
        if (!matcher.find())
        {
            return null;
        }

        String boss = matcher.group("boss").trim();
        return DexEntry.isUsableSpecies(boss) ? boss : null;
    }
}
