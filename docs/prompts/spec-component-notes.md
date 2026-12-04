# Spec boilerplate: component notes

Paste into a feature spec. Keep the SmartGrid section only if the tool uses a grid or list.
Links assume the spec is at `docs/features/<feature>/`.

````markdown
## Component Notes

### Application stage (`PanelApplicationStage`, every tool)
Reference: [appstage README](../appstage/README.md)

- The stage is the tool's content root. Views are cards (`addCard` / `showCard`).
- Toasts, modals, popovers and drag ghosts go through the stage services, not `JOptionPane` or
  `JLayeredPane`. One modal or popover is active at a time.
- Pass `ApplicationStage`, or a single service, into child panels through constructors.
- Overlays and drags are confined to the tool's own window.
- The Spec class sets both width and height; a stage has no useful preferred size.
- The stage has no dispose hook: the spec must say how timers and background work stop.

### SmartGrid (tables, trees and lists)
Reference: [design](../smartgrid/DESIGN.md), [roadmap](../smartgrid/ROADMAP.md)

- Data lives in the model (`GridRow`); row renderers only present it. Call
  `notifyDataChanged()` after changing data.
- Row components are recycled: `bind()` must be fast, with no I/O, and must not accumulate
  listeners. Load data off the EDT.
- All rows in a grid have the same height.
- `DefaultGridModel` holds every row in memory: fine for tens of thousands of rows.
- Light or dark is chosen at construction (`new SmartGrid(model, darkTheme)`).
- Do not assume `JTable` behavior: no cell-level keyboard navigation, copy to clipboard,
  drag column resizing or screen reader support. A spec needing one must list it as grid work.
- Check the roadmap before specifying a grid feature, and call out any enhancement needed.
````
