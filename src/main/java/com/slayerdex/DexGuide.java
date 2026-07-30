package com.slayerdex;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

class DexGuide extends JPanel
{
    private static final int PADDING = 10;
    private static final int BULLET_WIDTH = 12;

    // Deliberately not html in a JLabel. Swing treats a css width as a hint and overshoots
    // it by about a third, so the text ran past the panel edge, and its line spacing is
    // nearly double a JTextArea's.
    private static final int TEXT_WIDTH =
            PluginPanel.PANEL_WIDTH - (PluginPanel.BORDER_OFFSET * 2) - (PADDING * 2) - BULLET_WIDTH;

    private static final int ICON_SIZE = 16;

    private static final String[] POINTS = {
            "Every monster you kill is caught, once per species.",
            "A catch rolls six stats from 0 to 31.",
            "Killing that species again has a 1 in 10 chance to raise one stat toward what "
                    + "the monster rolled. Stats never go down.",
            "All six at 31 is a perfect, 186 out of 186.",
            "Shiny is a separate 1 in 4096 roll that shortens to 1 in 1024 as you chain kills "
                    + "of one species. It never changes your stats.",
            "Your dex is saved per account.",
    };

    DexGuide()
    {
        setLayout(new BorderLayout());
        setBackground(ColorScheme.DARKER_GRAY_COLOR);
        setBorder(BorderFactory.createEmptyBorder(PADDING, PADDING, PADDING, PADDING));

        JLabel title = new JLabel("How it works");
        title.setFont(FontManager.getRunescapeBoldFont());
        title.setForeground(DexPalette.PERFECT);
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));

        JPanel points = new JPanel();
        points.setLayout(new BoxLayout(points, BoxLayout.Y_AXIS));
        points.setBackground(getBackground());
        for (int i = 0; i < POINTS.length; i++)
        {
            if (i > 0)
            {
                points.add(Box.createRigidArea(new Dimension(0, 6)));
            }
            points.add(point(POINTS[i]));
        }

        add(title, BorderLayout.NORTH);
        add(points, BorderLayout.CENTER);
    }

    @Override
    public Dimension getMaximumSize()
    {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    private JPanel point(String text)
    {
        JLabel bullet = new JLabel("•");
        bullet.setFont(FontManager.getRunescapeFont());
        bullet.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
        bullet.setVerticalAlignment(JLabel.TOP);
        bullet.setPreferredSize(new Dimension(BULLET_WIDTH, 16));

        JTextArea body = new JTextArea(text);
        body.setFont(FontManager.getRunescapeFont());
        body.setForeground(ColorScheme.TEXT_COLOR);
        body.setBackground(getBackground());
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setEditable(false);
        body.setFocusable(false);
        body.setBorder(null);

        // The panel is a fixed 225px wide, so the wrapped height can be resolved here
        // rather than left to a layout pass that has already decided this row's size.
        body.setSize(TEXT_WIDTH, Short.MAX_VALUE);
        Dimension wrapped = new Dimension(TEXT_WIDTH, body.getPreferredSize().height);
        body.setPreferredSize(wrapped);

        JPanel row = new JPanel(new BorderLayout());
        row.setBackground(getBackground());
        row.add(bullet, BorderLayout.WEST);
        row.add(body, BorderLayout.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, wrapped.height));
        return row;
    }

    static ImageIcon questionIcon(Color color)
    {
        BufferedImage image = new BufferedImage(ICON_SIZE, ICON_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(color);

        // A filled ring rather than a stroked oval, which renders unevenly at this size.
        Area ring = new Area(new Ellipse2D.Float(0, 0, ICON_SIZE, ICON_SIZE));
        ring.subtract(new Area(new Ellipse2D.Float(1, 1, ICON_SIZE - 2, ICON_SIZE - 2)));
        g.fill(ring);

        g.setFont(FontManager.getRunescapeBoldFont());
        FontMetrics metrics = g.getFontMetrics();
        String mark = "?";
        g.drawString(mark,
                (ICON_SIZE - metrics.stringWidth(mark)) / 2f,
                (ICON_SIZE - metrics.getHeight()) / 2f + metrics.getAscent());
        g.dispose();
        return new ImageIcon(image);
    }
}
