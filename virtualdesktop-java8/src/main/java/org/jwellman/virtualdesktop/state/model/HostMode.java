package org.jwellman.virtualdesktop.state.model;

/**
 * Where a running tool's live content is currently hosted.
 *
 * @author rwellman
 */
public enum HostMode {

    /** Content is shown in the tool's {@code JInternalFrame} on the virtual desktop. */
    INTERNAL,

    /** Content is shown in a top-level {@code JFrame}; the internal frame holds a placeholder. */
    EXTERNAL

}
