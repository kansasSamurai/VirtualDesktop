package org.katacode.agents.auditor.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

/**
 * Card for one AI vendor: monogram, name and state label above a detail line.
 * A tile given an open action is clickable and focusable (Enter or Space).
 *
 * <p>The card is inset by {@link #GLOW} on every side to leave room for the
 * halo and focus ring.</p>
 */
@SuppressWarnings("serial")
class VendorTile extends JPanel {

    /** Space between the component's edge and the visible card. */
    static final int GLOW = 6;

    private static final int RADIUS = 8;
    private static final int PAD_Y = 12;
    private static final int PAD_X = 14;
    private static final int GLOW_ALPHA = 8;
    private static final String OPEN_ACTION = "auditor.openVendor";

    private final VendorState state;
    private final JPanel titleRow = new JPanel(new BorderLayout(8, 0));
    private final JPanel detailRow = new JPanel();

    VendorTile(String monogram, String name, VendorState state, String detail) {
        super(new BorderLayout(0, 8));
        this.state = state;

        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(
                GLOW + PAD_Y, GLOW + PAD_X, GLOW + PAD_Y, GLOW + PAD_X));

        boolean unconfigured = state == VendorState.UNCONFIGURED;

        JLabel nameLabel = new JLabel(name,
                new MonogramIcon(monogram, state.iconBackground(), state.iconForeground()),
                JLabel.LEADING);
        nameLabel.setIconTextGap(8);
        nameLabel.setFont(AuditorTheme.uiFont(Font.BOLD, 16f));
        nameLabel.setForeground(unconfigured ? AuditorTheme.textMuted() : AuditorTheme.textPrimary());
        // Lets a long name truncate rather than push the label off the card
        nameLabel.setMinimumSize(new Dimension(0, 0));

        titleRow.setOpaque(false);
        titleRow.add(nameLabel, BorderLayout.CENTER);
        if (state == VendorState.DETECTED_OK || state == VendorState.DETECTED_ISSUE) {
            titleRow.add(createLabel("Detected", state.labelForeground()), BorderLayout.EAST);
        } else if (unconfigured) {
            RoundedButton init = new RoundedButton("+ Init", 26);
            init.setFont(AuditorTheme.uiFont(Font.PLAIN, 13f));
            titleRow.add(init, BorderLayout.EAST);
        }

        detailRow.setLayout(new BoxLayout(detailRow, BoxLayout.X_AXIS));
        detailRow.setOpaque(false);
        detailRow.add(createLabel(detail, unconfigured
                ? AuditorTheme.textMuted()
                : AuditorTheme.textDetail()));

        add(titleRow, BorderLayout.CENTER);
        add(detailRow, BorderLayout.SOUTH);
    }

    /** Appends a highlighted note to the detail line. */
    void addIssue(String text) {
        detailRow.add(Box.createHorizontalStrut(6));
        detailRow.add(createLabel("[!] " + text, state.labelForeground()));
    }

    /** Makes the whole tile open something on click, Enter or Space. */
    void setOpenAction(final Runnable open) {
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (contains(e.getPoint())) {
                    open.run();
                }
            }
        });
        addFocusListener(new FocusListener() {
            @Override
            public void focusGained(FocusEvent e) {
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                repaint();
            }
        });

        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), OPEN_ACTION);
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), OPEN_ACTION);
        getActionMap().put(OPEN_ACTION, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                open.run();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        int width = getWidth() - 2 * GLOW;
        int height = getHeight() - 2 * GLOW;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        paintGlow(g2, width, height);
        g2.setColor(state.background());
        g2.fillRoundRect(GLOW, GLOW, width, height, RADIUS * 2, RADIUS * 2);
        g2.setColor(state.border());
        g2.drawRoundRect(GLOW, GLOW, width - 1, height - 1, RADIUS * 2, RADIUS * 2);
        if (isFocusOwner()) {
            g2.setColor(AuditorTheme.accent());
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(GLOW - 2, GLOW - 2, width + 3, height + 3,
                    (RADIUS + 2) * 2, (RADIUS + 2) * 2);
        }
        g2.dispose();
    }

    /** Stacks faint rounded rectangles so the halo fades outwards. */
    private void paintGlow(Graphics2D g2, int width, int height) {
        Color glow = state.glow();
        if (glow == null) {
            return;
        }

        g2.setColor(new Color(glow.getRed(), glow.getGreen(), glow.getBlue(), GLOW_ALPHA));
        for (int spread = 1; spread <= GLOW; spread++) {
            g2.fillRoundRect(GLOW - spread, GLOW - spread,
                    width + 2 * spread, height + 2 * spread,
                    (RADIUS + spread) * 2, (RADIUS + spread) * 2);
        }
    }

    private static JLabel createLabel(String text, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(AuditorTheme.uiFont(Font.PLAIN, 14f));
        label.setForeground(color);

        return label;
    }
}
