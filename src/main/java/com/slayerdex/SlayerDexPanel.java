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
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.IconTextField;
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

    // Built once and never rebuilt. The list is torn down on every credited kill, and a
    // search box recreated mid word would drop what the player was typing.
    private final JPanel controls = new JPanel(new BorderLayout(0, 4));
    private final IconTextField search = new IconTextField();
    private final JComboBox<DexView.Sort> sort = new JComboBox<>(DexView.Sort.values());
    private final JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
    private DexView.Filter filter = DexView.Filter.ALL;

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

        buildControls();

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(getBackground());
        top.add(header, BorderLayout.NORTH);
        top.add(controls, BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);
        add(content, BorderLayout.CENTER);
    }

    private void buildControls()
    {
        controls.setBackground(getBackground());
        controls.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));

        search.setIcon(IconTextField.Icon.SEARCH);
        search.setPreferredSize(new Dimension(PluginPanel.PANEL_WIDTH - 20, 28));
        search.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        search.setHoverBackgroundColor(ColorScheme.DARK_GRAY_HOVER_COLOR);
        search.getDocument().addDocumentListener(new DocumentListener()
        {
            @Override
            public void insertUpdate(DocumentEvent e)
            {
                refresh();
            }

            @Override
            public void removeUpdate(DocumentEvent e)
            {
                refresh();
            }

            @Override
            public void changedUpdate(DocumentEvent e)
            {
                refresh();
            }
        });

        sort.setFont(FontManager.getRunescapeSmallFont());
        sort.setForeground(ColorScheme.TEXT_COLOR);
        sort.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        sort.setFocusable(false);
        sort.addItemListener(e -> refresh());

        chips.setBackground(getBackground());
        for (DexView.Filter option : DexView.Filter.values())
        {
            chips.add(chip(option));
        }

        controls.add(search, BorderLayout.NORTH);

        JPanel row = new JPanel(new BorderLayout(0, 4));
        row.setBackground(getBackground());
        row.add(sort, BorderLayout.NORTH);
        row.add(chips, BorderLayout.CENTER);
        controls.add(row, BorderLayout.CENTER);
    }

    private JLabel chip(DexView.Filter option)
    {
        JLabel label = new JLabel(option.getLabel());
        label.setFont(FontManager.getRunescapeSmallFont());
        label.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        label.setOpaque(true);
        label.setCursor(new Cursor(Cursor.HAND_CURSOR));
        paintChip(label, option);
        label.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent e)
            {
                filter = option;
                for (Component c : chips.getComponents())
                {
                    if (c instanceof JLabel)
                    {
                        paintChip((JLabel) c, DexView.Filter.valueOf(
                                ((JLabel) c).getText().toUpperCase(java.util.Locale.ENGLISH)));
                    }
                }
                refresh();
            }
        });
        return label;
    }

    private void paintChip(JLabel label, DexView.Filter option)
    {
        boolean active = option == filter;
        label.setBackground(active ? ColorScheme.DARKER_GRAY_HOVER_COLOR : ColorScheme.DARKER_GRAY_COLOR);
        label.setForeground(active ? Color.WHITE : ColorScheme.LIGHT_GRAY_COLOR);
    }

    private void refresh()
    {
        rebuild(entries);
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
        controls.setVisible(open == null && !entries.isEmpty());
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

            java.util.List<DexEntry> shown = DexView.apply(
                    entries, search.getText(), filter, (DexView.Sort) sort.getSelectedItem());

            if (shown.isEmpty())
            {
                JLabel none = new JLabel("Nothing matches that.");
                none.setFont(FontManager.getRunescapeSmallFont());
                none.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
                list.add(none);
            }

            boolean first = true;
            for (DexEntry entry : shown)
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
