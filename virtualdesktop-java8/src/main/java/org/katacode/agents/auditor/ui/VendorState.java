package org.katacode.agents.auditor.ui;

import java.awt.Color;

/**
 * How a vendor's setup was found in a project, and the tile colours that go
 * with it.
 */
enum VendorState {

    DETECTED_OK,
    DELEGATES,
    DETECTED_ISSUE,
    UNCONFIGURED;

    Color background() {
        switch (this) {
            case DETECTED_ISSUE:
                return AuditorTheme.color("Workspace.vendor.issueBackground", 0x2A2519);
            case UNCONFIGURED:
                return AuditorTheme.color("Workspace.vendor.offBackground", 0x212328);
            default:
                return AuditorTheme.color("Workspace.vendor.okBackground", 0x1D2A22);
        }
    }

    Color border() {
        switch (this) {
            case DETECTED_ISSUE:
                return AuditorTheme.color("Workspace.vendor.issueBorder", 0xC9952E);
            case UNCONFIGURED:
                return AuditorTheme.lineStrong();
            default:
                return AuditorTheme.color("Workspace.vendor.okBorder", 0x3FA35B);
        }
    }

    /** Base colour of the halo around the tile, or null for none. */
    Color glow() {
        switch (this) {
            case DETECTED_ISSUE:
                return AuditorTheme.color("Workspace.status.warn", 0xE8B23A);
            case UNCONFIGURED:
                return null;
            default:
                return AuditorTheme.color("Workspace.status.ok", 0x4CC26B);
        }
    }

    Color iconBackground() {
        switch (this) {
            case DETECTED_ISSUE:
                return AuditorTheme.color("Workspace.vendor.issueIconBackground", 0x3A3322);
            case UNCONFIGURED:
                return AuditorTheme.color("Workspace.vendor.offIconBackground", 0x2A2D33);
            default:
                return AuditorTheme.color("Workspace.vendor.okIconBackground", 0x2C3A30);
        }
    }

    Color iconForeground() {
        switch (this) {
            case DETECTED_ISSUE:
                return AuditorTheme.color("Workspace.vendor.issueIconForeground", 0xF0CB74);
            case UNCONFIGURED:
                return AuditorTheme.textMuted();
            default:
                return AuditorTheme.color("Workspace.vendor.okIconForeground", 0x9FE0AF);
        }
    }

    /** Colour of the "Detected" label. */
    Color labelForeground() {
        if (this == DETECTED_ISSUE) {
            return AuditorTheme.color("Workspace.status.warn", 0xE8B23A);
        }

        return AuditorTheme.color("Workspace.status.okText", 0x6BD685);
    }
}
