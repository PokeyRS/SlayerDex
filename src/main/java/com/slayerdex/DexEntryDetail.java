package com.slayerdex;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.SkillColor;
import net.runelite.client.ui.components.ProgressBar;

class DexEntryDetail extends JPanel
{
    // ProgressBar hardcodes a 16px fill in paint(), so a taller bar paints only partly.
    private static final int BAR_HEIGHT = 16;

    private static final DateTimeFormatter CAUGHT_FORMAT = DateTimeFormatter
            .ofPattern("d MMM yyyy", Locale.ENGLISH)
            .withZone(ZoneId.systemDefault());

    private static final String UNREACHED = "—";

    DexEntryDetail(DexEntry entry)
    {
        setLayout(new BorderLayout());
        setBackground(ColorScheme.DARK_GRAY_COLOR);

        JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setBackground(getBackground());

        JPanel bars = new JPanel(new GridLayout(Stat.values().length, 1, 0, 2));
        bars.setBackground(getBackground());
        for (Stat stat : Stat.values())
        {
            bars.add(statBar(stat, entry.getIv(stat)));
        }

        JPanel facts = new JPanel(new GridLayout(0, 1, 0, 2));
        facts.setBackground(getBackground());
        facts.add(fact("Total IVs", entry.getIvTotal() + "/" + DexEntry.PERFECT_TOTAL,
                entry.isPerfect() ? DexPalette.PERFECT : ColorScheme.TEXT_COLOR));
        facts.add(fact("Kills", Integer.toString(entry.getTotalKills()), ColorScheme.TEXT_COLOR));
        facts.add(fact("First caught", CAUGHT_FORMAT.format(Instant.ofEpochMilli(entry.getFirstCaught())),
                ColorScheme.TEXT_COLOR));
        facts.add(fact("Shiny at kill", milestone(entry.getShinyKillNumber()),
                entry.isShiny() ? DexPalette.SHINY : ColorScheme.LIGHT_GRAY_COLOR));
        facts.add(fact("Perfect at kill", milestone(entry.getKillsToPerfect()),
                entry.isPerfect() ? DexPalette.PERFECT : ColorScheme.LIGHT_GRAY_COLOR));

        if (entry.getKillsToPerfectShiny() != null)
        {
            facts.add(fact("Perfect shiny at kill", milestone(entry.getKillsToPerfectShiny()), DexPalette.PERFECT));
        }

        column.add(bars);
        column.add(Box.createRigidArea(new Dimension(0, 8)));
        column.add(facts);

        if (entry.isFirstAttemptPerfect())
        {
            JLabel note = new JLabel("Perfect on the first catch");
            note.setFont(FontManager.getRunescapeSmallFont());
            note.setForeground(DexPalette.PERFECT);
            column.add(Box.createRigidArea(new Dimension(0, 6)));
            column.add(note);
        }

        add(column, BorderLayout.NORTH);
    }

    private static ProgressBar statBar(Stat stat, int value)
    {
        ProgressBar bar = new ProgressBar();
        bar.setMaximumValue(DexEntry.MAX_IV);
        bar.setValue(value);
        bar.setBackground(DexPalette.BAR_TRACK);
        bar.setForeground(SkillColor.find(stat.getSkill()).getColor());
        bar.setLeftLabel(stat.getDisplayName());
        bar.setRightLabel(Integer.toString(value));
        bar.setPreferredSize(new Dimension(0, BAR_HEIGHT));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, BAR_HEIGHT));
        return bar;
    }

    private static JPanel fact(String label, String value, Color valueColor)
    {
        JLabel name = new JLabel(label);
        name.setFont(FontManager.getRunescapeSmallFont());
        name.setForeground(ColorScheme.LIGHT_GRAY_COLOR);

        JLabel read = new JLabel(value);
        read.setFont(FontManager.getRunescapeSmallFont());
        read.setForeground(valueColor);

        JPanel row = new JPanel(new BorderLayout());
        row.setBackground(ColorScheme.DARK_GRAY_COLOR);
        row.add(name, BorderLayout.WEST);
        row.add(read, BorderLayout.EAST);
        return row;
    }

    private static String milestone(Integer killNumber)
    {
        return killNumber == null ? UNREACHED : Integer.toString(killNumber);
    }
}
