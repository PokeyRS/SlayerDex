package com.slayerdex;

import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nullable;

/**
 * The bosses no hitsplat of yours ever lands on. Wintertodt takes damage from braziers and
 * Tempoross from cannons, so the damage rule never sees either, and the count the game
 * prints is the only signal that the player took part. Everything that is actually fought
 * still goes through hitsplats and must not match here, or it would be credited twice.
 */
final class SubdueMessage
{
    // "Your subdued Wintertodt count is: 83"
    private static final Pattern SUBDUED = Pattern.compile(
            "Your subdued (?:<col=[0-9a-fA-F]{6}>)?(?<boss>.+?)(?:</col>)? count is: ?"
                    + "(?:<col=[0-9a-fA-F]{6}>)?[0-9,]+");

    // "Your Tempoross kill count is: 2". Ordinary wording, so the name has to be checked
    // against the list below rather than the phrasing.
    private static final Pattern KILL_COUNT = Pattern.compile(
            "Your (?:<col=[0-9a-fA-F]{6}>)?(?<boss>.+?)(?:</col>)? kill count is: ?"
                    + "(?:<col=[0-9a-fA-F]{6}>)?[0-9,]+");

    private static final Set<String> BY_KILL_COUNT;

    static
    {
        Set<String> bosses = new HashSet<>();
        bosses.add("tempoross");
        BY_KILL_COUNT = Collections.unmodifiableSet(bosses);
    }

    private SubdueMessage()
    {
    }

    @Nullable
    static String bossFrom(String message)
    {
        String subdued = match(SUBDUED, message);
        if (subdued != null)
        {
            return subdued;
        }

        String killed = match(KILL_COUNT, message);
        return killed != null && BY_KILL_COUNT.contains(killed.toLowerCase(Locale.ENGLISH))
                ? killed
                : null;
    }

    @Nullable
    private static String match(Pattern pattern, String message)
    {
        Matcher matcher = pattern.matcher(message);
        if (!matcher.find())
        {
            return null;
        }

        String boss = matcher.group("boss").trim();
        return DexEntry.isUsableSpecies(boss) ? boss : null;
    }
}
