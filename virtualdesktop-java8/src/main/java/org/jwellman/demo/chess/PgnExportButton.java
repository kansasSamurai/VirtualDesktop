package org.jwellman.demo.chess;

import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;

import org.katacode.appstage.ApplicationStage;
import org.katacode.appstage.ToastType;

/**
 * Offers to copy the move history as PGN or save it to a file, and reports the
 * outcome as a toast on the enclosing application stage.
 */
@SuppressWarnings("serial")
class PgnExportButton extends JButton {

    private static final String TOAST_TITLE = "Export PGN";

    private final List<MoveEvent> history;
    private final JFileChooser chooser = new JFileChooser();

    /**
     * @param history the live move history, oldest first; read at the time of each export
     */
    PgnExportButton(List<MoveEvent> history) {
        super("PGN");
        this.history = history;
        setToolTipText("Export the moves as PGN");

        chooser.setFileFilter(new FileNameExtensionFilter("PGN files (*.pgn)", "pgn"));

        final JPopupMenu menu = new JPopupMenu();
        final JMenuItem copy = new JMenuItem("Copy to clipboard");
        copy.addActionListener(e -> {
            copyToClipboard();
        });
        menu.add(copy);
        final JMenuItem save = new JMenuItem("Save to file...");
        save.addActionListener(e -> {
            saveToFile();
        });
        menu.add(save);

        addActionListener(e -> {
            if (this.history.isEmpty()) {
                report("There are no moves to export yet.", ToastType.WARN);
            } else {
                menu.show(this, 0, getHeight());
            }
        });
    }

    private void copyToClipboard() {
        final String pgn = PgnExporter.export(history, new Date());
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(pgn), null);
            report("Copied to the clipboard.", ToastType.SUCCESS);
        } catch (IllegalStateException e) {
            // Another application can be holding the clipboard
            report("The clipboard is busy, please try again.", ToastType.ERROR);
        }
    }

    private void saveToFile() {
        chooser.setSelectedFile(new File(chooser.getCurrentDirectory(),
                "chess-" + new SimpleDateFormat("yyyy-MM-dd").format(new Date()) + ".pgn"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();
        if (!file.getName().contains(".")) {
            file = new File(file.getParentFile(), file.getName() + ".pgn");
        }
        if (file.exists() && JOptionPane.showConfirmDialog(this,
                file.getName() + " already exists. Replace it?", TOAST_TITLE,
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            Files.write(file.toPath(), PgnExporter.export(history, new Date()).getBytes(StandardCharsets.UTF_8));
            report("Saved " + file.getName(), ToastType.SUCCESS);
        } catch (IOException e) {
            e.printStackTrace();
            report("Could not save " + file.getName() + ": " + e.getMessage(), ToastType.ERROR);
        }
    }

    private void report(String message, ToastType type) {
        final ApplicationStage stage =
                (ApplicationStage) SwingUtilities.getAncestorOfClass(ApplicationStage.class, this);
        if (stage != null) {
            stage.getNotificationService().showToast(TOAST_TITLE, message, type);
        }
    }

}
