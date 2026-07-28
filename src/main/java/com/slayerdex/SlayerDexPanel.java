package com.slayerdex;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.Collection;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

class SlayerDexPanel extends PluginPanel
{
    private final JLabel summary = new JLabel();
    private final JPanel list = new JPanel();

    SlayerDexPanel()
    {
        setLayout(new BorderLayout());
        setBackground(ColorScheme.DARK_GRAY_COLOR);

        summary.setFont(FontManager.getRunescapeSmallFont());
        summary.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
        summary.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));

        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setBackground(getBackground());

        add(summary, BorderLayout.NORTH);
        add(list, BorderLayout.CENTER);
    }

    void update(Collection<DexEntry> entries)
    {
        SwingUtilities.invokeLater(() -> rebuild(entries));
    }

    private void rebuild(Collection<DexEntry> entries)
    {
        list.removeAll();

        if (entries.isEmpty())
        {
            summary.setText("Nothing caught yet");
            JLabel empty = new JLabel("Kill something to start your dex.");
            empty.setFont(FontManager.getRunescapeSmallFont());
            empty.setForeground(ColorScheme.MEDIUM_GRAY_COLOR);
            list.add(empty);
        }
        else
        {
            int perfect = 0;
            int shiny = 0;
            for (DexEntry entry : entries)
            {
                if (entry.isPerfect())
                {
                    perfect++;
                }
                if (entry.isShiny())
                {
                    shiny++;
                }
            }
            summary.setText(entries.size() + " caught, " + perfect + " perfect, " + shiny + " shiny");

            boolean first = true;
            for (DexEntry entry : entries)
            {
                if (!first)
                {
                    list.add(Box.createRigidArea(new Dimension(0, 4)));
                }
                list.add(new DexEntryRow(entry));
                first = false;
            }
        }

        list.revalidate();
        list.repaint();
    }
}
