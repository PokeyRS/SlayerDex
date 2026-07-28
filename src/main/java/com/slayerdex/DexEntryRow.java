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

        JLabel ivs = new JLabel(entry.getIvString());
        ivs.setFont(FontManager.getRunescapeSmallFont());
        ivs.setForeground(ColorScheme.TEXT_COLOR);
        ivs.setToolTipText(tooltip(entry));

        JLabel total = new JLabel(entry.getIvTotal() + "/" + DexEntry.PERFECT_TOTAL);
        total.setFont(FontManager.getRunescapeSmallFont());
        total.setForeground(entry.isPerfect() ? PERFECT_COLOR : ColorScheme.LIGHT_GRAY_COLOR);
        total.setHorizontalAlignment(SwingConstants.RIGHT);

        JPanel stats = new JPanel(new BorderLayout());
        stats.setBackground(getBackground());
        stats.add(ivs, BorderLayout.WEST);
        stats.add(total, BorderLayout.EAST);

        JPanel body = new JPanel(new GridLayout(2, 1, 0, 2));
        body.setBackground(getBackground());
        body.add(header);
        body.add(stats);

        add(body, BorderLayout.CENTER);
    }

    @Override
    public Dimension getMaximumSize()
    {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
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
