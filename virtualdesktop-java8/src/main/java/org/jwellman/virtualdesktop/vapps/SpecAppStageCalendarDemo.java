package org.jwellman.virtualdesktop.vapps;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;

import org.jwellman.demo.calendar.CalendarPoCPanel;
import org.katacode.appstage.ApplicationStage;
import org.katacode.appstage.ModalService;
import org.katacode.appstage.NotificationService;
import org.katacode.appstage.PanelApplicationStage;
import org.katacode.appstage.ToastType;

/**
 * Demo tool: {@link PanelApplicationStage} hosting dummy chrome around
 * {@link CalendarPoCPanel}. Proves stage toasts/modals; calendar PoC keeps
 * its own layered-pane drag for now.
 *
 * <p>A checkbox at the top of the tool forwards those overlays to the
 * desktop stage when the host has injected one.</p>
 */
public class SpecAppStageCalendarDemo extends VirtualAppSpec implements DesktopStageAware {

    private final PanelApplicationStage localStage;
    private ApplicationStage desktopStage;
    private JCheckBox forwardCheckBox;

    public SpecAppStageCalendarDemo() {
        super();
        this.setTitle("App Stage Calendar");
        this.setWidth(1000);
        this.setHeight(700);

        this.localStage = new PanelApplicationStage();
        this.localStage.addCard("main", createMainCard());
        this.localStage.showCard("main");
        this.setContent(this.localStage);
    }

    @Override
    public void setDesktopStage(ApplicationStage desktopStage) {
        this.desktopStage = desktopStage;
        if (this.forwardCheckBox != null) {
            this.forwardCheckBox.setEnabled(desktopStage != null);
            if (desktopStage == null) {
                this.forwardCheckBox.setSelected(false);
            }
        }
    }

    private JPanel createMainCard() {
        JPanel root = new JPanel(new BorderLayout(0, 0));

        JPanel north = new JPanel(new BorderLayout(0, 0));
        north.add(createForwardBar(), BorderLayout.NORTH);
        north.add(createToolbar(), BorderLayout.SOUTH);

        root.add(north, BorderLayout.NORTH);
        root.add(createSidebar(), BorderLayout.WEST);
        root.add(new CalendarPoCPanel(), BorderLayout.CENTER);
        root.add(createStatusBar(), BorderLayout.SOUTH);

        return root;
    }

    private JPanel createForwardBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(200, 200, 200)));

        this.forwardCheckBox = new JCheckBox("Forward to desktop");
        this.forwardCheckBox.setEnabled(this.desktopStage != null);
        bar.add(this.forwardCheckBox);
        return bar;
    }

    private JPanel createToolbar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(200, 200, 200)));

        JButton newEvent = new JButton("New Event");
        newEvent.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                currentNotificationService().showToast(
                        "Event", "Dummy event created (PoC).", ToastType.SUCCESS);
            }
        });

        JButton help = new JButton("Help");
        help.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JPanel body = new JPanel(new BorderLayout(0, 8));
                body.setOpaque(false);
                JLabel title = new JLabel("App Stage Calendar Demo");
                title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
                body.add(title, BorderLayout.NORTH);
                body.add(new JLabel("<html>This tool hosts a calendar PoC inside a<br>"
                        + "<b>PanelApplicationStage</b>. Toolbar actions use<br>"
                        + "NotificationService and ModalService.</html>"), BorderLayout.CENTER);
                currentModalService().showModal(body);
            }
        });

        JButton infoToast = new JButton("Toast");
        infoToast.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                currentNotificationService().showToast("Stage toast demo", 2500);
            }
        });

        bar.add(newEvent);
        bar.add(help);
        bar.add(infoToast);
        return bar;
    }

    private JPanel createSidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setPreferredSize(new Dimension(160, 0));
        side.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(200, 200, 200)),
                new EmptyBorder(8, 8, 8, 8)));

        JLabel heading = new JLabel("Calendars");
        heading.setFont(heading.getFont().deriveFont(Font.BOLD));
        side.add(heading, BorderLayout.NORTH);

        DefaultListModel model = new DefaultListModel();
        model.addElement("Work");
        model.addElement("Personal");
        model.addElement("Team");
        JList list = new JList(model);
        side.add(new JScrollPane(list), BorderLayout.CENTER);

        return side;
    }

    private JPanel createStatusBar() {
        JPanel status = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        status.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(200, 200, 200)));
        status.add(new JLabel("Ready — drag event cards on the calendar grid."));
        return status;
    }

    private boolean isForwarding() {
        return this.forwardCheckBox != null
                && this.forwardCheckBox.isSelected()
                && this.desktopStage != null;
    }

    private NotificationService currentNotificationService() {
        if (isForwarding()) {
            return this.desktopStage.getNotificationService();
        }
        return this.localStage.getNotificationService();
    }

    private ModalService currentModalService() {
        if (isForwarding()) {
            return this.desktopStage.getModalService();
        }
        return this.localStage.getModalService();
    }
}
