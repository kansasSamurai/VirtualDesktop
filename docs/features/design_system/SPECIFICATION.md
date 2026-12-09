# Feature Specification: Design System Color Foundation (v0.1 Prototype)

## 1. Overview & Architectural Principles

* **Goal:** Establish a decoupled, configuration-driven design system service for Java Swing tools that supports both standalone execution and desktop-hosted theming without coupling components to Look-and-Feel internals or specific rendering engines.

* **Service Contract & One-Way Injection:**

  * The design system is defined as a widget-agnostic Java interface (`DesignSystem`).
  * Tools are unaware of whether they are running standalone or embedded in the desktop shell; they query whichever `DesignSystem` implementation is currently active.

* **Standalone Mode:** The tool boots with its own self-contained default `DesignSystem` implementation.

  * **Hosted Mode:** By default, the desktop environment injects its active `DesignSystem` implementation into the tool.
  * **Per-Tool Authority Override:** If a tool's desktop JSON configuration specifies `useToolDefaults: true` (or equivalent flag), the desktop refrains from overriding the tool's service, routing *every* token query from that tool to the tool's own default design system.

* **Look-and-Feel Coexistence & Separation of Concerns:**

  * The service does not manipulate standard Swing widgets (`JButton`, `JTextField`, etc.) directly. Tool authors remain responsible for applying tokens or deferring to the active Swing Look-and-Feel (`UIManager`), and legacy/unaware tools continue functioning untouched.

  * **Lifecycle (v0.1 Scope):** Theme resolution occurs at **startup / tool launch**. Live runtime theme switching across open windows is deferred to a future milestone.

---

## 2. Two-Tier Color Token Model

Colors are organized into two layers to balance human-friendly authoring with semantic consistency:

1. **Global Color Alias Palette (Primitives):**

    * A single, shared JSON definition file acting as a curated "sea of colors" across the desktop environment (e.g., `midnightBlue`, `sapphireGreen`, `fireEngineRed`, `slate`, `whisper`).
    * Updating a color's underlying hex value in the global palette automatically updates all themes referencing that alias.

2. **Semantic Color Tokens (Theme Mappings):**

    * Theme JSON files map purpose-driven semantic roles to either a global alias (`"$aliasName"`) or a direct color literal (`"#RRGGBB"` / `"#RRGGBBAA"`).
    * Tools may also define domain-specific tokens (e.g., `chess.board.lightSquare`) alongside shared semantic tokens.

### Baseline Semantic Color Roles

| Category | Token Key | Purpose |
| --- | --- | --- |
| **Surfaces** | `surface.canvas` | Base desktop or window background |
| | `surface.panel` | Standard containers, toolbars, and structural panes |
| | `surface.elevated` | Floating surfaces (popups, menus, tooltips) |
| | `surface.sunken` | Recessed areas (input fields, wells) |
| **Text** | `text.primary` | Standard body copy, labels, and active items |
| | `text.secondary` | Subtitles, metadata, captions, and secondary labels |
| | `text.disabled` | Inactive or unavailable controls/text |
| | `text.inverse` | Text rendered over contrasting accent/dark/light fills |
| **Borders** | `border.subtle` | Hairline dividers, grid lines, and gentle separators |
| | `border.strong` | Crisp control outlines, splitters, and active container edges |
| **Accents & State** | `accent.primary` | Primary interactive highlight, active indicators, focus cues |
| | `selection.background` | Highlighted rows, active tabs, and selected items |
| | `selection.text` | Foreground text paired with `selection.background` |
| **Status** | `status.info` | Informational callouts and badges |
| | `status.success` | Positive completion or healthy state indicators |
| | `status.warning` | Non-fatal caution or attention states |
| | `status.error` | Error states, validation failures, and critical alerts |

*(Optional candidates noted for future expansion: `focus.ring`, `surface.hover`, `surface.alternate` for zebra-striped grids.)*

---

## 3. Configuration, Ownership & Validation Rules

* **Shipped vs. User-Owned Files:**
* Shipped palette and theme files are treated as **read-only baselines**.
* User customizations are saved to separate user-owned JSON files, with application configuration pointing to the active user files.

* **Reference Syntax:**
  * Leading `$` indicates a global palette lookup (e.g., `"accent.primary": "$midnightBlue"`).
  * Direct color values are stored as literals without requiring an alias name (e.g., `"accent.primary": "#0ffabc"`).

* **Fail-Fast Startup Validation & `HARD_RED` Fallback:**
  * On startup, the loader validates all `$alias` references against the active global palette and logs any resolution errors.
  * If missing or broken references are detected, startup displays a **modal error dialog** containing:
  * Copy-pasteable details: config filename, requesting semantic token key, and unresolved alias name.
  * A visual swatch of the hardcoded system fallback color (**`HARD_RED`**).
  * Two user actions:

    1. **Continue** with `HARD_RED` substituted for all undefined references so the user can visually inspect the layout.
    2. **Exit application** immediately so the user can repair the config file.

---

## 4. Theme Editor UI Requirements (Prototype Scope)

* **Three-Column Layout:**

  1. **Left — Live UI Preview:** Tabbed/card-based preview panel displaying representative Swing controls and custom views (e.g., general controls, chess board) rendered with the active theme mappings.

  2. **Center — Theme Mappings Editor:** Filterable list grouped by semantic category (`Surfaces`, `Text`, `Borders`, `Accents`, `Status`), showing the semantic key, resolved color swatch, and editable mapping field (supporting `$alias` selection or direct hex input).
  
  3. **Right — Global Palette Browser:** Searchable, scrollable swatch grid displaying all named colors from the shared palette file.

        * **Interaction & Ergonomics:**
        * **Keyboard-First Navigation:** All mapping fields, filters, and selectors must support full keyboard navigation and entry without requiring mouse interaction.
        * **Drag-and-Drop Acceleration:** Users can drag a swatch from the Global Palette panel onto any semantic mapping field in the center panel to assign that alias.

---

## 5. Deferred Milestones (Out of v0.1 Scope)

* Typography/font tokens, spacing/border metrics, icon/SVG asset resolution, and animation tokens (to follow the same service/token architecture once the color prototype is validated).
* Runtime/live theme switching across open windows without restart.
* Explicit Look-and-Feel fallback signaling vs. token override semantics for standard Swing controls.

## References

* Bare bones initial UI mockup is:  20260412_mockup.jpg  (formerly Gemini_Generated_Image_mfa4vwmfa4vwmfa4.jpg)

## Notes

### Allowing Duplicate Hex Values Under Different Alias Names

Allowing multiple alias names to map to the same hex value is completely sound—and actually reinforces why a named palette is helpful in the first place.

* **Vocabulary over deduplication:** A palette isn't a relational table enforcing uniqueness on hex codes; it's a named vocabulary. Having `materialIndigo500` and `midnightBlue` point to the same hex value—or keeping a Material swatch alongside a custom personal swatch—preserves the *intent* and *origin* of the color even if two systems happen to converge on the same RGB value.

* **Easy to support in your data structure:** If the global palette is keyed by alias name (e.g., a map/dictionary of `aliasName -> colorSpec` / `group`), duplicate hex values cause zero collisions during lookup or resolution.
* **Already hinted in the UI:** I noticed the usage counts (`3×`, `1×`, `2×`) on the right side of the palette rows. If a user ever deletes or edits a duplicate alias later, seeing how many theme mappings reference that specific alias name (rather than the hex code) keeps impact clear.

