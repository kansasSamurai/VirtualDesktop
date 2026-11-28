package org.katacode.agents.auditor.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

import org.katacode.agents.auditor.model.RegisteredProject;

/**
 * Everything right of the project list: the breadcrumb bar over a card per view.
 */
@SuppressWarnings("serial")
public class PostureArea extends JPanel {

    private static final String POSTURE_CARD = "POSTURE";
    private static final String VENDOR_DETAIL_CARD = "VENDOR_DETAIL";
    private static final String NO_PROJECT = "No project selected";
    private static final String BACK_ACTION = "auditor.back";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final BreadcrumbBar breadcrumb = new BreadcrumbBar(this::navigateTo);
    private final PosturePanel posture = new PosturePanel(this::openCursorDetail);

    private RegisteredProject currentProject;

    public PostureArea() {
        super(new BorderLayout());

        setBackground(AuditorTheme.contentBackground());
        // Holds keyboard focus after navigating, so the Back keys keep working
        setFocusable(true);

        cards.setOpaque(false);
        cards.add(posture, POSTURE_CARD);
        cards.add(new VendorDetailPanel(), VENDOR_DETAIL_CARD);

        add(breadcrumb, BorderLayout.NORTH);
        add(cards, BorderLayout.CENTER);

        breadcrumb.reset(NO_PROJECT, POSTURE_CARD);
    }

    /**
     * Displays the given project. A different project returns the view to that
     * project's top level; showing the same project again leaves the view as it
     * is (the list re-selects it after a filter change).
     *
     * @param project the selected project, or null when there is none
     */
    public void showProject(RegisteredProject project) {
        if (project == currentProject) {
            return;
        }
        currentProject = project;

        posture.showProject(project);
        breadcrumb.reset(project == null ? NO_PROJECT : project.getTitle(), POSTURE_CARD);
        showCard(POSTURE_CARD);
    }

    /**
     * Binds Alt+Left and Esc to Back whenever the focus is inside the given
     * component. Deliberately not window-wide: the window is the whole desktop,
     * shared with other tools.
     *
     * @param scope the tool's root component
     */
    public void installBackKeys(JComponent scope) {
        Action back = new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                breadcrumb.back();
            }

            @Override
            public boolean isEnabled() {
                // At the root the key is left for others to handle
                return breadcrumb.canGoBack();
            }
        };
        scope.getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, InputEvent.ALT_DOWN_MASK), BACK_ACTION);
        scope.getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), BACK_ACTION);
        scope.getActionMap().put(BACK_ACTION, back);
    }

    private void openCursorDetail() {
        breadcrumb.push("Vendor Health: Cursor", VENDOR_DETAIL_CARD);
        navigateTo(VENDOR_DETAIL_CARD);
    }

    /** Shows a card in response to the user moving between views. */
    private void navigateTo(String card) {
        showCard(card);
        requestFocusInWindow();
    }

    private void showCard(String name) {
        cardLayout.show(cards, name);
    }
}
