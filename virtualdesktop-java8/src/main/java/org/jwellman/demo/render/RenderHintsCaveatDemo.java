package org.jwellman.demo.render;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * 
 * @author rwellman
 *
 */
public final class RenderHintsCaveatDemo {

//    private static final Map<RenderingHints.Key, Object> RAW_AA_ON_UNSCOPED = Map.of(
//        RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON,
//        RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE
//    );
    private static final Map<RenderingHints.Key, Object> RAW_AA_ON_UNSCOPED;
    static {
        Map<RenderingHints.Key, Object> hints = new HashMap<RenderingHints.Key, Object>();
        hints.put(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        hints.put(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        RAW_AA_ON_UNSCOPED = Collections.unmodifiableMap(hints);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Java 2D RenderingHints Caveats — Side-by-Side");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            JPanel grid = new JPanel(new GridLayout(2, 2, 12, 12));
            grid.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
            grid.setBackground(new Color(0x16, 0x1A, 0x20));

            grid.add(createCard(
                "1. AA OFF vs. AA ON on Rounded Shapes",
                "Left: jagged stair-stepped arc. Right: smooth edge coverage.",
                // original line but not sure if it's right...
                // new SplitCanvas((g2, w, h, leftHalf) -> drawRoundedSample(g2, w, h, leftHalf, !leftHalf))
                new SplitCanvas((g2, w, h, leftHalf) -> {
                    if (leftHalf) {
                        drawRoundedSample(g2, w, h, true, false);
                    } else {
                        drawRoundedSample(g2, w, h, false, true);
                    }
                })
            ));

            grid.add(createCard(
                "2. AA ON + STROKE_PURE on 1px Grid Lines",
                "Left: crisp integer grid. Right: AA + STROKE_PURE softens hairlines.",
                new SplitCanvas((g2, w, h, leftHalf) -> {
                    if (leftHalf) {
                        SwingRenderHints.withCrispGeometryHints(g2, c -> drawGridAndCrosshair(c, w, h));
                    } else {
                        SwingRenderHints.withScope(g2, RAW_AA_ON_UNSCOPED, c -> drawGridAndCrosshair(c, w, h));
                    }
                })
            ));

            Map<RenderingHints.Key, Object> normalize = new HashMap<RenderingHints.Key, Object>();
            normalize.put(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            normalize.put(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_NORMALIZE);

            Map<RenderingHints.Key, Object> pure = new HashMap<RenderingHints.Key, Object>();
            pure.put(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            pure.put(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            grid.add(createCard(
                "3. STROKE_NORMALIZE vs. STROKE_PURE",
                "Left: snaps strokes to pixel centers. Right: preserves exact float coordinates.",
                new SplitCanvas((g2, w, h, leftHalf) -> {
                    Map<RenderingHints.Key, Object> mode = leftHalf ? normalize : pure;
                    SwingRenderHints.withScope(g2, mode, c -> drawDiagonalAndRect(c, w, h));
                })
            ));

            grid.add(createCard(
                "4. Unscoped Mutation vs. Scoped Helper",
                "Top: mutating g2 directly leaks AA into sibling/later draw. Bottom: isolated.",
                new BleedComparisonCanvas()
            ));

            frame.setContentPane(grid);
            frame.setSize(1040, 720);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    private static JPanel createCard(String title, String subtitle, JPanel content) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(new Color(0x21, 0x27, 0x30));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(0x36, 0x40, 0x4F)),
            BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(new Color(0xF1, 0xF5, 0xF9));
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 13f));

        JLabel subLabel = new JLabel(subtitle);
        subLabel.setForeground(new Color(0x94, 0xA3, 0xB8));
        subLabel.setFont(subLabel.getFont().deriveFont(11.5f));

        header.add(titleLabel);
        header.add(Box.createVerticalStrut(2));
        header.add(subLabel);

        card.add(header, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private static void drawRoundedSample(Graphics2D g2, int w, int h, boolean leftHalf, boolean aaOn) {
        java.util.function.Consumer<Graphics2D> draw = target -> {
            float pad = 14f;
            float boxW = w - pad * 2f;
            float boxH = h - pad * 2f;
            RoundRectangle2D.Float rr = new RoundRectangle2D.Float(pad, pad, boxW, boxH, 28f, 28f);

            target.setColor(new Color(0x2B, 0x4C, 0x7E));
            target.fill(rr);
            target.setColor(new Color(0x7D, 0xB3, 0xFF));
            target.setStroke(new BasicStroke(2.0f));
            target.draw(rr);

            // Diagonal line highlights aliasing clearly
            target.setColor(new Color(0xF8, 0xFA, 0xFC));
            target.drawLine((int) (pad + 12), (int) (pad + boxH - 12), (int) (pad + boxW - 12), (int) (pad + 12));
        };

        if (aaOn) {
            SwingRenderHints.withUiSurfaceHints(g2, draw);
        } else {
            SwingRenderHints.withCrispGeometryHints(g2, draw);
        }
    }
    
    private static void drawGridAndCrosshair(Graphics2D g2, int w, int h) {
        g2.setColor(new Color(0x12, 0x16, 0x1C));
        g2.fillRect(0, 0, w, h);

        int step = 16;
        g2.setColor(new Color(0x33, 0x41, 0x55));
        g2.setStroke(new BasicStroke(1.0f));
        for (int x = 0; x <= w; x += step) {
            g2.drawLine(x, 0, x, h);
        }
        for (int y = 0; y <= h; y += step) {
            g2.drawLine(0, y, w, y);
        }

        // Accent crosshair
        g2.setColor(new Color(0x38, 0xBD, 0xF8));
        g2.drawLine(0, h / 2, w, h / 2);
        g2.drawLine(w / 2, 0, w / 2, h);
    }

    private static void drawDiagonalAndRect(Graphics2D g2, int w, int h) {
        g2.setColor(new Color(0x12, 0x16, 0x1C));
        g2.fillRect(0, 0, w, h);

        g2.setColor(new Color(0xF5, 0x9E, 0x0B));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRect(14, 14, w - 28, h - 28);

        g2.setColor(new Color(0x34, 0xD3, 0x99));
        g2.drawLine(18, h - 18, w - 18, 18);
    }

    // Java 8 example: fractional stroke + fractional offset in drawDiagonalAndRect
    // Is supposed to be more obvious effect than the original but I can't see it with the naked eye.
    private static void drawDiagonalAndRect_alternate(Graphics2D g2, int w, int h) {
        g2.setColor(new Color(0x12, 0x16, 0x1C));
        g2.fillRect(0, 0, w, h);

        g2.setColor(new Color(0xF5, 0x9E, 0x0B));
        g2.setStroke(new BasicStroke(1.25f));
        g2.draw(new java.awt.geom.Rectangle2D.Float(14.35f, 14.35f, w - 28.7f, h - 28.7f));

        g2.setColor(new Color(0x34, 0xD3, 0x99));
        g2.draw(new java.awt.geom.Line2D.Float(18.25f, h - 18.25f, w - 18.25f, 18.25f));
    }

    @FunctionalInterface
    private interface HalfPainter {
        void paintHalf(Graphics2D g2, int halfWidth, int height, boolean leftHalf);
    }

    @SuppressWarnings("serial")
    private static final class SplitCanvas extends JPanel {

        private final HalfPainter halfPainter;

        private SplitCanvas(HalfPainter halfPainter) {
            this.halfPainter = halfPainter;
            setPreferredSize(new Dimension(440, 220));
            setBackground(new Color(0x12, 0x16, 0x1C));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            
            if (!(g instanceof Graphics2D)) {
                return;
            }
            final Graphics2D g2 = (Graphics2D) g;
            
            int w = getWidth();
            int h = getHeight();
            int mid = w / 2;

            Graphics2D leftG = (Graphics2D) g2.create(0, 0, mid, h);
            try {
                halfPainter.paintHalf(leftG, mid, h, true);
            } finally {
                leftG.dispose();
            }

            Graphics2D rightG = (Graphics2D) g2.create(mid, 0, w - mid, h);
            try {
                halfPainter.paintHalf(rightG, w - mid, h, false);
            } finally {
                rightG.dispose();
            }

            // Center divider line
            g2.setColor(new Color(0x64, 0x74, 0x8B));
            g2.drawLine(mid, 0, mid, h);
        }
    }

    @SuppressWarnings("serial")
    private static final class BleedComparisonCanvas extends JPanel {

        private BleedComparisonCanvas() {
            setPreferredSize(new Dimension(440, 220));
            setBackground(new Color(0x12, 0x16, 0x1C));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            if (!(g instanceof Graphics2D)) {
                return;
            }
            final Graphics2D g2 = (Graphics2D) g;

            int w = getWidth();
            int halfH = getHeight() / 2;

            // Top row: mutating g2 directly changes hint state on g2 for subsequent calls
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0xE2, 0xE8, 0xF0)); // added manually
            g2.drawString("Direct g2 mutation (AA left ON):", 12, 18);
            g2.drawOval(14, 26, 48, 48);

            // Bottom row: isolated via SwingRenderHints scope
            SwingRenderHints.withCrispGeometryHints(g2, crisp -> {
                crisp.setColor(new Color(0xE2, 0xE8, 0xF0));
                crisp.drawString("Scoped SwingRenderHints (AA explicitly OFF):", 12, halfH + 18);
                crisp.drawOval(14, halfH + 26, 48, 48);
            });

            // Divider
            g2.setColor(new Color(0x64, 0x74, 0x8B));
            g2.drawLine(0, halfH, w, halfH);
        }
    }

}
