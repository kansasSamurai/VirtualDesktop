package org.jwellman.virtualdesktop.taskbar;

import java.awt.Point;

/**
 * Callback interface from a WindowListView to its controller.
 *
 * The view fires these events in response to user interaction. The controller
 * owns all action logic (activating tools, building context menus, dispatching
 * Redux actions) — the view just reports what the user did and where.
 */
public interface WindowListViewListener {

    /**
     * The user selected a tool or group item in the window list.
     *
     * @param toolId  the ToolInstance id for leaf items; the group type key
     *                (class name) for group items
     * @param isGroup true if the selected item is a group header
     */
    void onItemSelected(String toolId, boolean isGroup);

    /**
     * The user requested a context menu (right-click or equivalent).
     * The controller is responsible for building and showing the popup.
     *
     * @param id          tool id or group type key, matching onItemSelected semantics
     * @param isGroup     true if context was requested on a group header
     * @param screenPoint location to anchor the popup
     */
    void onContextRequested(String id, boolean isGroup, Point screenPoint);

    /**
     * The user requested that a tool be closed (e.g., via a kill-switch button in
     * the row). The controller is responsible for dispatching the close action.
     *
     * @param toolId the ToolInstance id of the tool to close
     */
    void onItemCloseRequested(String toolId);

    /**
     * The user requested that a tool move between its internal frame and an
     * external {@code JFrame}.
     *
     * @param toolId the ToolInstance id of the tool to rehost
     * @param external true to host in a {@code JFrame}; false to return internally
     */
    void onItemHostToggleRequested(String toolId, boolean external);

    /**
     * The user explicitly activated an item via double-click or equivalent gesture.
     * For groups, this typically means "activate all items in the group".
     * For leaf items, this is equivalent to a single selection.
     *
     * @param id      tool id or group type key
     * @param isGroup true if the activated item is a group header
     */
    void onItemActivated(String id, boolean isGroup);

}
