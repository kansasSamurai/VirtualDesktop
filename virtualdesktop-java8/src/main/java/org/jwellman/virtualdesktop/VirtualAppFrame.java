package org.jwellman.virtualdesktop;

import java.awt.Component;
import java.util.UUID;

import javax.swing.JInternalFrame;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import org.jwellman.virtualdesktop.docking.DockingSession;

/**
 * JInternalFrame subclass representing a tool window in the virtual desktop.
 *
 * Each frame has a unique toolId for tracking in the Redux-style state store.
 * When the tool is presented via docking, ownership of that session lives here
 * (keyed by toolId), not on the launch Spec.
 *
 * @author Rick Wellman
 */
@SuppressWarnings("serial")
public class VirtualAppFrame extends JInternalFrame {

    static int openFrameCount = 0;

    static final int xOffset = 30, yOffset = 30;

    /** Unique identifier for this tool instance in the state store */
    private final String toolId;

    /** The tool type (VirtualAppSpec class name) for grouping */
    private String toolType;

    /** ToolId-scoped docking host; null for non-dockable / internal-frame-provider tools */
    private DockingSession dockingSession;

    public VirtualAppFrame() {
        this("Document #" + (++openFrameCount), false);
    }

    public VirtualAppFrame(String title) {
        this(title, true);
    }

    @SuppressWarnings("unused")
	private VirtualAppFrame(String title, boolean updateCount) {
        super(title,
              true, //resizable
              true, //closable
              true, //maximizable
              true);//iconifiable

        // Transitional: HIDE_ON_CLOSE (DesktopManager may re-assert). Not DISPOSE until cleanup SPI.
        this.setDefaultCloseOperation(JInternalFrame.HIDE_ON_CLOSE);

        // Generate unique ID for state tracking
        this.toolId = UUID.randomUUID().toString();

        if (updateCount) { ++openFrameCount; }

        //...Create the GUI and put it in the window...

        // TODO 9/2/2018... setSize() and setLocation() should probably be removed;
        // this should be handled by the framework that create vappframe(s).

        //...Then set the window size or call pack...
        // setSize(300,300); // commented out on 11/25/2019

        //Set the window's location.
        setLocation(xOffset*openFrameCount, yOffset*openFrameCount);

        // This is a workaround for weblaf
        if (App.CHOSEN_LAF == App.LAF_WEBLAF) setBorder(new EmptyBorder(2, 2, 3, 3)); // this is a workaround for weblaf
        //LookAndFeel.installProperty(this, WebLookAndFeel.PROPERTY_HONOR_USER_BORDER, Boolean.TRUE);

    }
    
    public String toString() {
    	return this.title;
    }

    /**
     * Get the unique tool ID for state tracking.
     * @return the tool ID (UUID string)
     */
    public String getToolId() {
        return toolId;
    }

    /**
     * Get the tool type (VirtualAppSpec class name).
     * @return the tool type, or null if not set
     */
    public String getToolType() {
        return toolType;
    }

    /**
     * Set the tool type (VirtualAppSpec class name).
     * @param toolType the tool type
     */
    public void setToolType(String toolType) {
        this.toolType = toolType;
    }

    /**
     * Attach the docking session created for this tool window.
     *
     * @param session toolId-scoped session
     */
    public void setDockingSession(DockingSession session) {
        this.dockingSession = session;
    }

    /**
     * @return docking session for this tool, or null
     */
    public DockingSession getDockingSession() {
        return dockingSession;
    }

    /**
     * Releases docking resources owned by this frame. Idempotent.
     */
    public void releaseDockingSession() {
        if (dockingSession != null) {
            dockingSession.release();
            dockingSession = null;
        }
    }

    /**
     * Restores focus inside this frame only.
     *
     * <p>After content is moved to an external {@code JFrame}, the remembered
     * focus owner still points at a component that now lives in that window.
     * The default {@code JInternalFrame} implementation would call
     * {@code requestFocus()} on that component and raise the OS window.
     * Keep focus on this frame's current content pane instead.</p>
     */
    @Override
    public void restoreSubcomponentFocus() {
        if (isIcon()) {
            super.restoreSubcomponentFocus();
            return;
        }

        Component candidate = getMostRecentFocusOwner();
        if (candidate != null && SwingUtilities.isDescendingFrom(candidate, this)) {
            super.restoreSubcomponentFocus();
            return;
        }

        Component pane = getContentPane();
        if (pane == null) {
            return;
        }
        pane.setFocusable(true);
        pane.requestFocusInWindow();
    }

    @Override protected void finalize() throws Throwable {
        System.out.println("finalizing VirtualAppFrame");
        super.finalize();
    }

}
