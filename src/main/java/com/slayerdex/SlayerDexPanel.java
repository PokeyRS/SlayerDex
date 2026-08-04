package com.slayerdex;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collection;
import java.util.Collections;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.LinkBrowser;

class SlayerDexPanel extends PluginPanel
{
    private static final String DISCORD_URL = "https://discord.gg/zre3CtrhaS";

    private static final ImageIcon ICON_IDLE = DexGuide.questionIcon(false);
    private static final ImageIcon ICON_ACTIVE = DexGuide.questionIcon(true);
    private static final ImageIcon DISCORD_IDLE = DexGuide.discordIcon(false);
    private static final ImageIcon DISCORD_ACTIVE = DexGuide.discordIcon(true);

    private final JPanel header = new JPanel(new BorderLayout());
    private final JPanel content = new JPanel(new BorderLayout());
    private final JLabel summary = new JLabel();
    private final JPanel list = new JPanel();

    // By name, not by entry: the collection is replaced wholesale on a reload.
    private String selected;
    private Collection<DexEntry> entries = Collections.emptyList();

    // An empty dex explains itself. Once there is something in it the guide steps aside
    // until asked for.
    private boolean guidePinned;

    SlayerDexPanel()
    {
        setLayout(new BorderLayout());
        setBackground(ColorScheme.DARK_GRAY_COLOR);

        summary.setFont(FontManager.getRunescapeSmallFont());
        summary.setForeground(ColorScheme.LIGHT_GRAY_COLOR);

        header.setBackground(getBackground());
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));

        content.setBackground(getBackground());

        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setBackground(getBackground());

        add(header, BorderLayout.NORTH);
        add(content, BorderLayout.CENTER);
    }

    void update(Collection<DexEntry> entries)
    {
        SwingUtilities.invokeLater(() -> rebuild(entries));
    }

    private void rebuild(Collection<DexEntry> entries)
    {
        this.entries = entries;

        header.removeAll();
        content.removeAll();

        DexEntry open = findSelected();
        if (open == null)
        {
            selected = null;
            buildList();
        }
        else
        {
            buildDetail(open);
        }

        header.revalidate();
        header.repaint();
        content.revalidate();
        content.repaint();
    }

    private DexEntry findSelected()
    {
        if (selected == null)
        {
            return null;
        }
        for (DexEntry entry : entries)
        {
            if (selected.equals(entry.getSpecies()))
            {
                return entry;
            }
        }
        return null;
    }

    private void open(String species)
    {
        selected = species;
        rebuild(entries);
    }

    private void buildList()
    {
        list.removeAll();

        if (entries.isEmpty())
        {
            summary.setText("Nothing caught yet");
            JLabel empty = new JLabel("Kill anything to start your dex.");
            empty.setFont(FontManager.getRunescapeSmallFont());
            empty.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
            empty.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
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
                list.add(new DexEntryRow(entry, this::open));
                first = false;
            }
        }

        if (entries.isEmpty() || guidePinned)
        {
            list.add(Box.createRigidArea(new Dimension(0, 4)));
            list.add(new DexGuide());
        }

        // A JLabel aligns left by default and a JPanel centres, and a BoxLayout reconciles
        // the two by shifting one against the other. Left throughout, so the empty message
        // starts on the same edge as everything below it.
        for (Component child : list.getComponents())
        {
            if (child instanceof JComponent)
            {
                ((JComponent) child).setAlignmentX(Component.LEFT_ALIGNMENT);
            }
        }

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.setBackground(getBackground());
        buttons.add(discordLink());
        buttons.add(guideToggle());

        header.add(summary, BorderLayout.CENTER);
        header.add(buttons, BorderLayout.EAST);
        content.add(list, BorderLayout.NORTH);
    }

    private JLabel discordLink()
    {
        JLabel discord = new JLabel(DISCORD_IDLE);
        discord.setToolTipText("Join the SlayerDex Discord");
        discord.setCursor(new Cursor(Cursor.HAND_CURSOR));
        discord.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent e)
            {
                LinkBrowser.browse(DISCORD_URL);
            }

            @Override
            public void mouseEntered(MouseEvent e)
            {
                discord.setIcon(DISCORD_ACTIVE);
            }

            @Override
            public void mouseExited(MouseEvent e)
            {
                discord.setIcon(DISCORD_IDLE);
            }
        });
        return discord;
    }

    private JLabel guideToggle()
    {
        JLabel toggle = new JLabel(guidePinned ? ICON_ACTIVE : ICON_IDLE);
        toggle.setToolTipText("How SlayerDex works");
        toggle.setCursor(new Cursor(Cursor.HAND_CURSOR));
        toggle.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 2));
        toggle.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent e)
            {
                guidePinned = !guidePinned;
                rebuild(entries);
            }

            @Override
            public void mouseEntered(MouseEvent e)
            {
                toggle.setIcon(ICON_ACTIVE);
            }

            @Override
            public void mouseExited(MouseEvent e)
            {
                toggle.setIcon(guidePinned ? ICON_ACTIVE : ICON_IDLE);
            }
        });
        return toggle;
    }

    private void buildDetail(DexEntry entry)
    {
        JLabel title = new JLabel(DexPalette.nameWithShiny(entry));
        title.setFont(FontManager.getRunescapeBoldFont());
        title.setForeground(DexPalette.nameColor(entry));

        JPanel bar = new JPanel(new BorderLayout(0, 4));
        bar.setBackground(getBackground());
        bar.add(backLink(), BorderLayout.NORTH);
        bar.add(title, BorderLayout.CENTER);

        header.add(bar, BorderLayout.CENTER);
        content.add(new DexEntryDetail(entry), BorderLayout.NORTH);
    }

    private JLabel backLink()
    {
        JLabel back = new JLabel("< Back");
        back.setFont(FontManager.getRunescapeSmallFont());
        back.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
        back.setCursor(new Cursor(Cursor.HAND_CURSOR));
        back.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent e)
            {
                open(null);
            }

            @Override
            public void mouseEntered(MouseEvent e)
            {
                back.setForeground(Color.WHITE);
            }

            @Override
            public void mouseExited(MouseEvent e)
            {
                back.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
            }
        });
        return back;
    }
}
