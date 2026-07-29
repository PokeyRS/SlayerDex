package com.slayerdex;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

class DexEntryRow extends JPanel
{
    private static final Color PERFECT_COLOR = new Color(255, 200, 60);
    private static final Color SHINY_COLOR = new Color(120, 220, 255);

    // Heat tiers for a single stat, brightest at 31. Every one of these clears 4.5:1
    // against DARKER_GRAY_COLOR, so a poor stat reads as dim rather than as absent.
    // MEDIUM_GRAY_COLOR is deliberately not used here, it only manages 1.8:1.
    private static final Color IV_HIGH_COLOR = new Color(120, 200, 120);
    private static final Color IV_POOR_COLOR = new Color(140, 140, 140);

    // Roughly the quarters of MAX_IV, rounded to whole numbers that read well.
    private static final int IV_HIGH_THRESHOLD = 24;
    private static final int IV_MID_THRESHOLD = 16;
    private static final int IV_LOW_THRESHOLD = 8;

    DexEntryRow(DexEntry entry)
    {
        setLayout(new BorderLayout());
        setBackground(ColorScheme.DARKER_GRAY_COLOR);
        setBorder(BorderFactory.createEmptyBorder(5, 7, 5, 7));

        JLabel name = new JLabel(entry.isShiny() ? entry.getSpecies() + " *" : entry.getSpecies());
        name.setFont(FontManager.getRunescapeBoldFont());
        name.setForeground(nameColor(entry));

        JLabel kills = new JLabel(entry.getTotalKills() + " kills");
        kills.setFont(FontManager.getRunescapeSmallFont());
        kills.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
        kills.setHorizontalAlignment(SwingConstants.RIGHT);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(getBackground());
        header.add(name, BorderLayout.WEST);
        header.add(kills, BorderLayout.EAST);

        // Three across and two down. As one line the labelled readout measured 234px
        // inside a 159px column, so Swing ellipsised the tail and magic and hitpoints
        // were never visible on an entry with two digit values.
        String tooltip = tooltip(entry);
        JPanel grid = new JPanel(new GridLayout(2, 3, 6, 1));
        grid.setBackground(getBackground());
        for (Stat stat : Stat.values())
        {
            grid.add(statLabel(stat, entry.getIv(stat), tooltip));
        }

        JLabel total = new JLabel(entry.getIvTotal() + "/" + DexEntry.PERFECT_TOTAL);
        total.setFont(FontManager.getRunescapeSmallFont());
        total.setForeground(entry.isPerfect() ? PERFECT_COLOR : ColorScheme.LIGHT_GRAY_COLOR);
        total.setHorizontalAlignment(SwingConstants.RIGHT);
        total.setVerticalAlignment(SwingConstants.BOTTOM);

        JPanel stats = new JPanel(new BorderLayout(6, 0));
        stats.setBackground(getBackground());
        stats.add(grid, BorderLayout.CENTER);
        stats.add(total, BorderLayout.EAST);

        JPanel body = new JPanel(new BorderLayout(0, 3));
        body.setBackground(getBackground());
        body.add(header, BorderLayout.NORTH);
        body.add(stats, BorderLayout.CENTER);

        add(body, BorderLayout.CENTER);
    }

    @Override
    public Dimension getMaximumSize()
    {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    private static JLabel statLabel(Stat stat, int value, String tooltip)
    {
        JLabel label = new JLabel(stat.getShortName() + " " + value);
        label.setFont(FontManager.getRunescapeSmallFont());
        label.setForeground(ivColor(value));
        label.setToolTipText(tooltip);
        return label;
    }

    private static Color ivColor(int value)
    {
        if (value >= DexEntry.MAX_IV)
        {
            return PERFECT_COLOR;
        }
        if (value >= IV_HIGH_THRESHOLD)
        {
            return IV_HIGH_COLOR;
        }
        if (value >= IV_MID_THRESHOLD)
        {
            return ColorScheme.TEXT_COLOR;
        }
        if (value >= IV_LOW_THRESHOLD)
        {
            return ColorScheme.LIGHT_GRAY_COLOR;
        }
        return IV_POOR_COLOR;
    }

    private static Color nameColor(DexEntry entry)
    {
        if (entry.isPerfect())
        {
            return PERFECT_COLOR;
        }
        return entry.isShiny() ? SHINY_COLOR : ColorScheme.TEXT_COLOR;
    }

    private static String tooltip(DexEntry entry)
    {
        StringBuilder sb = new StringBuilder("<html>");
        for (Stat stat : Stat.values())
        {
            sb.append(stat.getDisplayName()).append(": ").append(entry.getIv(stat)).append("<br>");
        }
        if (entry.isFirstAttemptPerfect())
        {
            sb.append("<br>Perfect on the first catch");
        }
        return sb.append("</html>").toString();
    }
}
