package org.jwellman.virtualdesktop.vapps;

import org.katacode.appstage.ApplicationStage;

/**
 * Desktop-environment hook for tools that want the host's
 * {@link ApplicationStage}.
 *
 * <p>This interface belongs to VirtualDesktop as a desktop, not to the
 * underlying tool or to {@code org.katacode.appstage}. A tool hosts its
 * own UI on a {@code PanelApplicationStage} and talks to that stage's
 * services. That stage is embeddable and host-agnostic: the same tool
 * content can run in a standalone window, an internal frame, or another
 * container without knowing how it is hosted.</p>
 *
 * <p>Implement this only when a tool, running inside this desktop, needs
 * the desktop-wide stage as well — for example to forward toasts or
 * dialogs beyond its own window. Tools that stay local to their own
 * stage do not implement it.</p>
 *
 * <p>{@code DesktopManager} injects the desktop stage after the spec is
 * constructed and before the tool is shown. Specs keep a no-arg
 * constructor.</p>
 */
public interface DesktopStageAware {

    /**
     * Receives the desktop stage. May be {@code null} if the host has none.
     *
     * @param desktopStage the desktop application stage
     */
    void setDesktopStage(ApplicationStage desktopStage);

}
