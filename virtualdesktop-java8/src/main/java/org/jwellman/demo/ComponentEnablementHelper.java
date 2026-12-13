package org.jwellman.demo;

import java.awt.Component;
import java.awt.Container;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Helper class that sets enabled state on all descendants of a "root" container.
 * <p>
 * Used in JButtons/JToggleButtons that are acting as "containers" 
 * (i.e. pressable/selectable).
 * <p>
 * Usage:
 * <pre>
    public class SelectableCardButton extends JToggleButton {
    
        private final ComponentEnablementHelper childEnablement = new ComponentEnablementHelper();

        public void setEnabled(boolean enabled) {
            super.setEnabled(enabled);
            childEnablement.setDescendantsEnabled(this, enabled);
        }
    }
    </pre>
 * Design:<br>
 * **`IdentityHashMap`:** Keys components by object identity (`==`) rather than `equals`/`hashCode`, avoiding issues with custom components or containers that override equality methods.<br>
 * **`putIfAbsent` on disable:** If you call `setEnabled(false)` twice in a row before calling `setEnabled(true)`, the second call won't overwrite the original `isEnabled()` snapshot with `false`.<br>
 * **Does not touch `root` itself:** Calling `setEnabled(false)` on `this` inside `SelectableCardButton.setEnabled(boolean)` updates the outer button via `super.setEnabled(enabled)` and only walks children—preventing infinite recursion.<br>
 * **Watch out for dynamic child changes:** If you add or remove child components *while* the parent is already disabled, consider calling `clearSavedStates()` when rebuilding children, or re-applying `setDescendantsEnabled(this, isEnabled())` after adding new controls.<br>
 * <p>
 * @author rwellman
 *
 */
public final class ComponentEnablementHelper {

    private final Map<Component, Boolean> savedStates = new IdentityHashMap<>();

    /**
     * Recursively sets enabled state on all descendants of {@code root},
     * saving each descendant's prior enabled state when disabling and
     * restoring it when re-enabling.
     */
    public void setDescendantsEnabled(Container root, boolean enabled) {
        if (root == null) {
            return;
        }
        if (enabled) {
            restoreDescendants(root);
        } else {
            disableDescendants(root);
        }
    }

    private void disableDescendants(Container container) {
        for (Component child : container.getComponents()) {
            // Record prior state only if not already recorded from an active disable pass
            savedStates.putIfAbsent(child, child.isEnabled());
            child.setEnabled(false);

            // Java 16+ syntax:
//            if (child instanceof Container childContainer) {
//                disableDescendants(childContainer);
//            }
        }
    }

    private void restoreDescendants(Container container) {
        for (Component child : container.getComponents()) {
            Boolean previous = savedStates.remove(child);
            if (previous != null) {
                child.setEnabled(previous);
            }

            // Java 16+ syntax:
//            if (child instanceof Container childContainer) {
//                restoreDescendants(childContainer);
//            }
        }
    }

    public void clearSavedStates() {
        savedStates.clear();
    }

}
