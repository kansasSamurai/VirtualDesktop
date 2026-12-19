package org.jwellman.virtualdesktop;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Placeholder shown in a {@code JInternalFrame} while that tool's live content
 * is hosted in an external {@code JFrame}.
 */
public final class ExternalHostPlaceholder {

    private ExternalHostPlaceholder() {
        // utility
    }

    /**
     * Builds the placeholder panel for one externalized tool.
     *
     * @param title tool title
     * @param onActivate called when the user asks to bring the external window forward
     * @return placeholder panel
     */
    public static JPanel create(String title, final Runnable onActivate) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.setFocusable(true);

        String message = String.format(
            "<html><center>" +
            "<b>External Window</b><br><br>" +
            "Application: <i>%s</i><br><br>" +
            "This tool is displayed in an external window." +
            "</center></html>",
            title != null ? title : ""
        );

        JLabel label = new JLabel(message, SwingConstants.CENTER);
        label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));

        JLabel bringToFrontLink = new JLabel(
            "<html><center><br>If the window is hidden,<br>" +
            "<u>click here</u> to bring it to front.</center></html>",
            SwingConstants.CENTER
        );
        bringToFrontLink.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        bringToFrontLink.setForeground(new Color(0, 102, 204));
        bringToFrontLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bringToFrontLink.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (onActivate != null) {
                    onActivate.run();
                }
            }
        });

        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.add(Box.createVerticalGlue());
        label.setAlignmentX(JLabel.CENTER_ALIGNMENT);
        bringToFrontLink.setAlignmentX(JLabel.CENTER_ALIGNMENT);
        centerPanel.add(label);
        centerPanel.add(bringToFrontLink);
        centerPanel.add(Box.createVerticalGlue());

        panel.add(centerPanel, BorderLayout.CENTER);
        return panel;
    }

}
