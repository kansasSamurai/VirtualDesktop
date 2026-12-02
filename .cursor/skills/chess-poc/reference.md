# Chess PoC — reference

Package: `org.jwellman.demo.chess`
Path: `virtualdesktop-java8/src/main/java/org/jwellman/demo/chess/`
Entry points: `ChessUiEngine.main()` (standalone `JFrame`) and the `SpecChess` vapp; both display a `ChessStage` wrapping `ChessUiEngine.getView()`

## File map

| File | Lines | Role |
|---|---:|---|
| `ChessUiEngine.java` | ~673 | Main class: Swing wiring, `ChessBoardLayout` (custom `LayoutManager2`), `PieceFlightController` (drag/drop mouse handler), Control Panel/Settings panels, undo/redo, board-flip orchestration |
| `ChessGame.java` | 423 | Domain model / game state — authoritative. `Map<Point, ChessPiece> activePieces`, turn tracking, en passant, promotion, `submitMove`, `restoreMovedPiece`/`restoreCapturedPiece` for undo |
| `BoardSquare.java` | 284 | One square's `JPanel` — background color, targeted/highlighted painting, square-strength heatmap overlay (uncontrolled squares flat gray, `FILL_UNCONTROLLED_SQUARES`). Constructed once with fixed `(rank, file)`; never recreated on flip, only repositioned |
| `ChessGutterBorder.java` | 174 | Custom `EmptyBorder` painting the 56px perimeter gutter (16px coordinate strip next to the board, 40px outer bank band): file/rank labels (orientation-aware), background wash, turn-indicator pill (`drawNewPlayerIndicator`, orientation-aware via `flipped`), placeholder captured-piece bank slots (decorative, not orientation-aware — no real per-color data feeds them) |
| `ChessPiece.java` | 197 | Domain piece: type, color, `position` (logical `Point`), movement vectors |
| `ChessMoveValidator.java` | 129 | Raycasting move/attack-square generator, logical-coordinate only |
| `ChessPieceToken.java` | 105 | `JToggleButton`-based piece view widget (circle + glyph); orientation-agnostic rendering (no directional shape) |
| `MoveEvent.java` | 71 | Immutable move record (undo/redo, algebraic notation) |
| `MovesScoresheetPanel.java` | 84 | `JTable`-based move list view, driven by `synchronizeHistory(undoStack)` |
| `MoveAnalysis.java` | 68 | Move-submission result value object (`isAccepted()`, `getCapturedPiece()`, `getResultType()`) |
| `ChessMoveVectors.java` | 37 | Static direction-vector constants |
| `SquareControlMatrix.java` | 35 | `int[8][8]` attacker-count heatmap, keyed `[file][rank]` |
| `PromotionChoiceDialog.java` | 45 | Modal promotion picker |
| `Options.java` | 30 | `Chooser` inner class holding one `JCheckBox` per Settings toggle (`SHOW_SQUARE_STRENGTH`, `FLIP_BOARD`) plus boolean getters |
| `XrayAnalyzer.java` | ~195 | X-ray pass run by `ChessGame.generateMatrix`: battery support adds to control counts; lines a pawn could open (diagonal/rank by stepping, file by capturing; `XRAY_RANKS`, `XRAY_FILES`), and lines a knight could open with any available move (`XRAY_KNIGHTS`), are counted separately as latent (shown by `BoardOverlay`); `MARK_PAWN_CAPTURE_SQUARE` also marks a supported pawn capture square latent |
| `BoardOverlay.java` | ~180 | Transparent sheet at `LAYER_DECORATIONS` (above pieces, below the dragged piece) drawing target dots/rings, control badges and an x-ray ring on every square under latent pressure, empty or not, with white/black side dots on it (`SHOW_XRAY_SIDE_DOTS`) (numbered x-ray badges are off via `SHOW_XRAY_COUNT_BADGES`); whole-square fills stay in `BoardSquare` |
| `PgnExporter.java` | ~220 | Replays the history on a private board to write PGN in standard algebraic notation (no `+`/`#` yet) |
| `PgnExportButton.java` | ~120 | Copy/save menu next to Undo and Restart; reports by toast on the stage. Planned rule work: `docs/features/chess/ROADMAP.md` |
| `CollisionMap.java` | 28 | Interface abstraction over board occupancy |
| `RaycastObserver.java` | 17 | Callback interface used by the validator |

Coordinate labels (a–h below the board, 1–8 to its left) are painted by `ChessGutterBorder`.

## Coordinate system

Logical space: `Point(file, rank)`, both `0–7`. `file 0` = a-file, `rank 0` = 1st rank. `a1 = (0,0)`, `h8 = (7,7)`. This is the *only* space the model (`ChessGame`, `ChessPiece`, `ChessMoveValidator`, `SquareControlMatrix`) knows about.

Screen space transform (in `ChessUiEngine.ChessBoardLayout.layoutContainer`, mirrored inversely in `PieceFlightController.mouseReleased`):

```java
int screenCol = flipped ? (7 - file) : file;
int screenRow = flipped ? rank       : (7 - rank);
int x = screenCol * squareSize + BOARD_BORDER_SIZE;
int y = screenRow * squareSize + BOARD_BORDER_SIZE;
```

Non-flipped: white at the bottom, a-file on the left (standard). Flipped: 180° rotation — black at the bottom, h-file on the left. `boardBackground`'s `GridLayout(8,8)` child insertion order must match the same visual ordering; see `ChessUiEngine.rebuildBoardBackgroundOrder(boolean)`.

## Key entry points

| Method | File | Purpose |
|---|---|---|
| `ChessUiEngine.setFlipped(boolean)` | ChessUiEngine.java | Single choke point for board orientation — updates `layout`, `gutterBorder`, rebuilds `boardBackground` order, repaints |
| `ChessUiEngine.addPieceToBoard(ChessPiece, boolean)` | ChessUiEngine.java | Re-syncs a piece's view token (`viewTokens`) to its model position — used by drop, promotion, and undo/redo |
| `ChessGame.submitMove(Point from, Point to)` | ChessGame.java | Applies a move to the model; returns `MoveAnalysis` |
| `ChessUiEngine.recordMove` / `undoLastMove` | ChessUiEngine.java | `undoStack`/`redoStack` of `MoveEvent` |
| `PieceFlightController` (inner class) | ChessUiEngine.java | Shared `MouseAdapter` for all `ChessPieceToken`s — see `mousePressed`/`mouseDragged`/`mouseReleased`. Only the left button drags; it also listens on every `BoardSquare` so that a right click (`handlePopupTrigger`) toggles that square's push pin (amber dot, cleared by Restart) |

## Per-instance state

- `ChessUiEngine.boardSquareMatrix` — `BoardSquare[8][8]`, indexed `[file][rank]`, logical-coordinate lookup, flip-safe by construction
- `ChessUiEngine.viewTokens` — `Map<ChessPiece, ChessPieceToken>`
- `BoardSquare.drawControlIndicators` — per square, set on every square by the "Show Square Strength" checkbox (`BoardOverlay` reads the badge settings from `Options` directly)

None of these are `static`: the desktop can open several games at once.

## Known intentional oddities (don't "clean up" without asking)

- `mousePressed`'s "FORENSIC ALERT" and `mouseReleased`'s "DIAGNOSTIC" console prints are deliberate desync detectors comparing view state vs. domain state — not debug leftovers.
- The anonymous `JLayeredPane` `paintComponent` override in the `ChessUiEngine` constructor (draws its own checkerboard) is effectively dead — `boardBackground` visually covers it. Left alone; not part of the flip-sensitive rendering path.
