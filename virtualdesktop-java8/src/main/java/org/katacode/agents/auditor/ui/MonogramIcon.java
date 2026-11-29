package org.katacode.agents.auditor.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.Icon;

/**
 * Two-letter placeholder for a vendor's mark, on a rounded square.
 */
class MonogramIcon implements Icon {

    private static final int SIZE = 22;
    private static final int RADIUS = 5;

    private final String text;
    private final Color background;
    private final Color foreground;

    MonogramIcon(String text, Color background, Color foreground) {
        this.text = text;
        this.background = background;
        this.foreground = foreground;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(background);
        g2.fillRoundRect(x, y, SIZE, SIZE, RADIUS * 2, RADIUS * 2);

        g2.setColor(foreground);
        g2.setFont(AuditorTheme.monoFont(11).deriveFont(Font.BOLD));
        FontMetrics metrics = g2.getFontMetrics();
        g2.drawString(text,
                x + (SIZE - metrics.stringWidth(text)) / 2,
                y + (SIZE - metrics.getHeight()) / 2 + metrics.getAscent());
        g2.dispose();
    }

    @Override
    public int getIconWidth() {
        return SIZE;
    }

    @Override
    public int getIconHeight() {
        return SIZE;
    }
}
