package com.slayerdex;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

class DexEntryRow extends JPanel
{
    // Not MEDIUM_GRAY_COLOR for the dim tier, it only reaches 1.8:1 on this background.
    private static final Color IV_HIGH_COLOR = new Color(120, 200, 120);
    private static final Color IV_POOR_COLOR = new Color(140, 140, 140);

    private static final int IV_HIGH_THRESHOLD = 24;
    private static final int IV_MID_THRESHOLD = 16;
    private static final int IV_LOW_THRESHOLD = 8;

    DexEntryRow(DexEntry entry, Consumer<String> onSelect)
    {
        setLayout(new BorderLayout());
        setBackground(ColorScheme.DARKER_GRAY_COLOR);
        setBorder(BorderFactory.createEmptyBorder(5, 7, 5, 7));
        setCursor(new Cursor(Cursor.HAND_CURSOR));

        setToolTipText(tooltip(entry));

        JLabel name = new JLabel(DexPalette.nameWithShiny(entry));
        name.setFont(FontManager.getRunescapeBoldFont());
        name.setForeground(DexPalette.nameColor(entry));

        JLabel kills = new JLabel(entry.getTotalKills()
                + (entry.getTotalKills() == 1 ? " kill" : " kills"));
        kills.setFont(FontManager.getRunescapeSmallFont());
        kills.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
        kills.setHorizontalAlignment(SwingConstants.RIGHT);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(getBackground());
        header.add(name, BorderLayout.WEST);
        header.add(kills, BorderLayout.EAST);

        // As one line the labelled readout ran to 234px in a 159px column and Swing
        // ellipsised magic and hitpoints away entirely.
        JPanel grid = new JPanel(new GridLayout(2, 3, 6, 1));
        grid.setBackground(getBackground());
        for (Stat stat : Stat.values())
        {
            grid.add(statLabel(stat, entry.getIv(stat)));
        }

        JLabel total = new JLabel(entry.getIvTotal() + "/" + DexEntry.PERFECT_TOTAL);
        total.setFont(FontManager.getRunescapeSmallFont());
        total.setForeground(entry.isPerfect() ? DexPalette.PERFECT : ColorScheme.LIGHT_GRAY_COLOR);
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

        // On every descendant, not just the row, or the hover dies over the stat labels.
        // Exit is bounds checked because crossing onto a child also fires one.
        MouseAdapter hover = new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent e)
            {
                onSelect.accept(entry.getSpecies());
            }

            @Override
            public void mouseEntered(MouseEvent e)
            {
                paintRow(ColorScheme.DARKER_GRAY_HOVER_COLOR);
            }

            @Override
            public void mouseExited(MouseEvent e)
            {
                Point cursor = SwingUtilities.convertPoint(
                        (Component) e.getSource(), e.getPoint(), DexEntryRow.this);
                if (!contains(cursor))
                {
                    paintRow(ColorScheme.DARKER_GRAY_COLOR);
                }
            }
        };
        listenDeep(this, hover);
    }

    private static void listenDeep(Component component, MouseAdapter listener)
    {
        component.addMouseListener(listener);
        if (component instanceof Container)
        {
            for (Component child : ((Container) component).getComponents())
            {
                listenDeep(child, listener);
            }
        }
    }

    @Override
    public Dimension getMaximumSize()
    {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    private static JLabel statLabel(Stat stat, int value)
    {
        JLabel label = new JLabel(stat.getShortName() + " " + value);
        label.setFont(FontManager.getRunescapeSmallFont());
        label.setForeground(ivColor(value));
        return label;
    }

    private void paintRow(Color color)
    {
        setBackground(color);
        repaintChildren(this, color);
    }

    private static void repaintChildren(Container parent, Color color)
    {
        for (Component child : parent.getComponents())
        {
            if (child instanceof JPanel)
            {
                child.setBackground(color);
                repaintChildren((Container) child, color);
            }
        }
    }

    private static Color ivColor(int value)
    {
        if (value >= DexEntry.MAX_IV)
        {
            return DexPalette.PERFECT;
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
