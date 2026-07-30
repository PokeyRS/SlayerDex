package com.slayerdex;

import java.awt.Color;
import net.runelite.client.ui.ColorScheme;

final class DexPalette
{
    static final Color PERFECT = new Color(255, 200, 60);
    static final Color SHINY = new Color(120, 220, 255);

    // The xp tracker's bar track, so the two read as one client.
    static final Color BAR_TRACK = new Color(61, 56, 49);

    private DexPalette()
    {
    }

    static Color nameColor(DexEntry entry)
    {
        if (entry.isPerfect())
        {
            return PERFECT;
        }
        return entry.isShiny() ? SHINY : ColorScheme.TEXT_COLOR;
    }

    static String nameWithShiny(DexEntry entry)
    {
        return entry.isShiny() ? entry.getSpecies() + " *" : entry.getSpecies();
    }
}
