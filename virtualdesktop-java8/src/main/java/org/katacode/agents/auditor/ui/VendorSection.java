package org.katacode.agents.auditor.ui;

import java.awt.Font;
import java.awt.font.TextAttribute;
import java.util.Collections;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * "Supported AI Vendors": one tile per vendor, the same four for every project.
 * Their states are mocked until projects are scanned.
 */
@SuppressWarnings("serial")
class VendorSection extends JPanel {

    private static final int MIN_TILE_WIDTH = 180;

    /**
     * @param openCursorDetail run when the user opens the Cursor tile
     */
    VendorSection(Runnable openCursorDetail) {
        // The tiles' own insets supply most of the design's 10px and 14px gaps
        super(new TileSectionLayout(MIN_TILE_WIDTH + 2 * VendorTile.GLOW,
                10 - VendorTile.GLOW, 14 - 2 * VendorTile.GLOW));
        setOpaque(false);

        JLabel heading = new JLabel("1. SUPPORTED AI VENDORS");
        heading.setFont(AuditorTheme.uiFont(Font.BOLD, 15f)
                .deriveFont(Collections.singletonMap(TextAttribute.TRACKING, 0.05f)));
        heading.setForeground(AuditorTheme.textSecondary());
        heading.setBorder(BorderFactory.createEmptyBorder(0, VendorTile.GLOW, 0, 0));
        add(heading);

        add(new VendorTile("Cl", "CLAUDE", VendorState.DETECTED_OK, "CLAUDE.md + .claude/ (3)"));
        add(new VendorTile("Cx", "CODEX/AGENTS", VendorState.DELEGATES, "AGENTS.md (delegates)"));

        VendorTile cursor = new VendorTile(
                "Cu", "CURSOR", VendorState.DETECTED_ISSUE, ".cursor/rules/ (2)");
        cursor.addIssue("1 issue");
        cursor.setOpenAction(openCursorDetail);
        add(cursor);

        add(new VendorTile("Ge", "GEMINI", VendorState.UNCONFIGURED, "unconfigured"));
    }
}
