package org.jwellman.demo;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

/**
 * Here is a self-contained EmbeddedControlsPanel (extends JPanel) designed 
 * to be dropped inside a custom JButton or JToggleButton subclass 
 * so you can observe mouse hit routing, selection state side-effects, 
 * and focus traversal firsthand.
 * 
 * see gemini chat (2026DEC): https://gemini.google.com/app/ef43a930687cf4e9
 * 
 * @author rwellman
 *
 */
@SuppressWarnings("serial")
public class EmbeddedControlsPanel extends JPanel {

    private final JCheckBox pinCheckBox;
    private final JTextField noteField;
    private final JButton actionButton;
    private final JLabel statusLabel;
    private final Consumer<String> eventLogger;

    public EmbeddedControlsPanel(String title, Consumer<String> eventLogger) {
        this.eventLogger = eventLogger != null ? eventLogger : System.out::println;

        setLayout(new BorderLayout(6, 6));
        setOpaque(false);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(120, 130, 150)),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));

        JPanel topRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        topRow.setOpaque(false);

        JLabel heading = new JLabel(title);
        pinCheckBox = new JCheckBox("Pin");
        noteField = new JTextField(12);
        noteField.setToolTipText("Type here without toggling parent");
        actionButton = new JButton("Inner Action");

        topRow.add(heading);
        topRow.add(pinCheckBox);
        topRow.add(noteField);
        topRow.add(actionButton);

        statusLabel = new JLabel("Ready");
        statusLabel.setFont(statusLabel.getFont().deriveFont(11f));

        add(topRow, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        wireDiagnostics();
    }

    private void wireDiagnostics() {
        pinCheckBox.addActionListener(e ->
                record("CheckBox action: selected=" + pinCheckBox.isSelected()));

        actionButton.addActionListener(e ->
                record("Inner JButton actionPerformed"));

        noteField.addActionListener(e ->
                record("TextField Enter action: text=\"" + noteField.getText() + "\""));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                record("Panel mousePressed at (" + e.getX() + ", " + e.getY()
                        + ") button=" + e.getButton());
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                record("Panel mouseClicked at (" + e.getX() + ", " + e.getY() + ")");
            }
        });

        installFocusLogging(this, "EmbeddedControlsPanel");
        installFocusLogging(pinCheckBox, "PinCheckBox");
        installFocusLogging(noteField, "NoteField");
        installFocusLogging(actionButton, "InnerActionButton");
    }

    private void installFocusLogging(java.awt.Component comp, String name) {
        comp.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                record("FOCUS GAINED -> " + name + " (from " + describe(e.getOppositeComponent()) + ")");
            }

            @Override
            public void focusLost(FocusEvent e) {
                record("FOCUS LOST   <- " + name + " (to " + describe(e.getOppositeComponent()) + ")");
            }
        });
    }

    private String describe(java.awt.Component c) {
        if (c == null) {
            return "null";
        }
        return c.getName() != null ? c.getName() : c.getClass().getSimpleName();
    }

    private void record(String message) {
        statusLabel.setText(message);
        eventLogger.accept("[EmbeddedControlsPanel] " + message);
    }

    public JCheckBox getPinCheckBox() {
        return pinCheckBox;
    }

    public JTextField getNoteField() {
        return noteField;
    }

    public JButton getActionButton() {
        return actionButton;
    }

}
