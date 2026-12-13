package org.jwellman.demo;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JComponent;

/**
 * Here is a Java 8 example of a custom JComponent that computes getPreferredSize(), 
 * getMinimumSize(), and getMaximumSize() around getInsets() while respecting 
 * explicit caller overrides (isPreferredSizeSet(), isMinimumSizeSet(), isMaximumSizeSet()).
 * 
 * Key Design Details
 *     * Checking is*SizeSet() first: If a caller sets an explicit size (for example, comp.setPreferredSize(new Dimension(200, 32))), delegating to super.getPreferredSize() lets JComponent honor that explicit value instead of clobbering it.
 *     * Centralizing addInsets(...): getInsets() already accounts for both setMargin (on subclasses that support it) and any active Border (such as EmptyBorder or LineBorder). Adding insets in one helper keeps preferred, minimum, and maximum calculations consistent.
 *     * Capping getMaximumSize(): Layout managers like BoxLayout query getMaximumSize() heavily. Setting a sensible width cap (MAX_CONTENT_WIDTH) and keeping vertical maximum tied to content height prevents awkward vertical stretching in flexible box containers.
 *     * Separating layout vs. paint triggers: setStatusText(...) and setShowBadge(...) call revalidate() and repaint() because content width changes; setAccentColor(...) calls only repaint() because size metrics are unchanged.
 *     
 *     see https://gemini.google.com/app/e4f950bae8b66c41
 * 
 * @author rwellman
 *
 */
@SuppressWarnings("serial")
public class StatusPillComponent extends JComponent {

    private static final int MIN_CONTENT_WIDTH = 48;
    private static final int MIN_CONTENT_HEIGHT = 20;
    private static final int MAX_CONTENT_WIDTH = 420;
    private static final int BADGE_DIAMETER = 10;
    private static final int BADGE_GAP = 8;

    private String statusText;
    private Color accentColor;
    private boolean showBadge;

    public StatusPillComponent(String statusText, Color accentColor, boolean showBadge) {
        this.statusText = Objects.toString(statusText, "");
        this.accentColor = accentColor != null ? accentColor : new Color(0x38, 0xBD, 0xF8);
        this.showBadge = showBadge;

        setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        setForeground(new Color(0xF1, 0xF5, 0xF9));
        setBackground(new Color(0x1E, 0x29, 0x3B));
        setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        setOpaque(false);
    }

    public void setStatusText(String newText) {
        String normalized = Objects.toString(newText, "");
        if (normalized.equals(this.statusText)) {
            return;
        }
        this.statusText = normalized;
        revalidate();
        repaint();
    }

    public void setShowBadge(boolean showBadge) {
        if (this.showBadge == showBadge) {
            return;
        }
        this.showBadge = showBadge;
        revalidate();
        repaint();
    }

    public void setAccentColor(Color accentColor) {
        Color resolved = accentColor != null ? accentColor : new Color(0x38, 0xBD, 0xF8);
        if (resolved.equals(this.accentColor)) {
            return;
        }
        this.accentColor = resolved;
        repaint();
    }

    private Dimension measureContent() {
        FontMetrics fm = getFontMetrics(getFont());
        int textW = fm != null ? fm.stringWidth(statusText) : statusText.length() * 7;
        int lineH = fm != null ? fm.getHeight() : 16;

        int badgeW = showBadge ? (BADGE_DIAMETER + BADGE_GAP) : 0;
        int contentW = Math.max(MIN_CONTENT_WIDTH, badgeW + textW);
        int contentH = Math.max(MIN_CONTENT_HEIGHT, lineH + 4);
        return new Dimension(contentW, contentH);
    }

    private Dimension addInsets(int innerW, int innerH) {
        Insets insets = getInsets();
        int totalW = Math.max(0, insets.left + innerW + insets.right);
        int totalH = Math.max(0, insets.top + innerH + insets.bottom);
        return new Dimension(totalW, totalH);
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        Dimension content = measureContent();
        return addInsets(content.width, content.height);
    }

    @Override
    public Dimension getMinimumSize() {
        if (isMinimumSizeSet()) {
            return super.getMinimumSize();
        }
        int minW = showBadge ? Math.min(MIN_CONTENT_WIDTH, BADGE_DIAMETER + BADGE_GAP + 16) : 28;
        Dimension content = measureContent();
        return addInsets(minW, content.height);
    }

    @Override
    public Dimension getMaximumSize() {
        if (isMaximumSizeSet()) {
            return super.getMaximumSize();
        }
        Dimension content = measureContent();
        int maxW = Math.max(content.width, MAX_CONTENT_WIDTH);
        return addInsets(maxW, content.height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (!(g instanceof Graphics2D)) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_NORMALIZE);

            Insets insets = getInsets();
            int availW = Math.max(0, getWidth() - insets.left - insets.right);
            int availH = Math.max(0, getHeight() - insets.top - insets.bottom);

            g2.setColor(getBackground());
            g2.fillRoundRect(insets.left, insets.top, availW, availH, availH, availH);

            int cursorX = insets.left;
            if (showBadge) {
                int badgeY = insets.top + (availH - BADGE_DIAMETER) / 2;
                g2.setColor(accentColor);
                g2.fillOval(cursorX, badgeY, BADGE_DIAMETER, BADGE_DIAMETER);
                cursorX += BADGE_DIAMETER + BADGE_GAP;
            }

            FontMetrics fm = g2.getFontMetrics(getFont());
            int textBaselineY = insets.top + ((availH - fm.getHeight()) / 2) + fm.getAscent();
            g2.setColor(getForeground());
            g2.drawString(statusText, cursorX, textBaselineY);
        } finally {
            g2.dispose();
        }
    }

}
