package org.katacode.agents.auditor.ui;

import java.awt.BorderLayout;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

import org.katacode.agents.auditor.model.RegisteredProject;

/**
 * Posture overview of the selected project. So far the header (project name and
 * folder path) and the vendor tiles.
 */
@SuppressWarnings("serial")
class PosturePanel extends ViewPanel {

    private final VendorSection vendors;

    /**
     * @param openCursorDetail run when the user asks for the Cursor detail view
     */
    PosturePanel(Runnable openCursorDetail) {
        vendors = new VendorSection(openCursorDetail);

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(18, 0, 0, 0));
        body.add(vendors, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        showProject(null);
    }

    /**
     * Displays the given project.
     *
     * @param project the selected project, or null when there is none
     */
    void showProject(RegisteredProject project) {
        if (project == null) {
            showHeader("PROJECT POSTURE", "No project selected");
        } else {
            showHeader("PROJECT POSTURE: " + project.getTitle(), project.getFolder());
            setPathToolTip(project.getFolder());
        }
        vendors.setVisible(project != null);
    }
}
