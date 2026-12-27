package org.jwellman.demo.chess;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager2;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Stack;

import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;

/**
 * Demonstrate a domain-specific LayoutManager operating directly on 
 * a JLayeredPane to manage spatial tracking, zero-allocation coordinate snapping, 
 * and high-altitude z-stack drag-and-drop.
 *
 * <p>Each instance is an independent game. Hosts display it in a {@link ChessStage};
 * {@link #main(String[])} does so in a standalone frame.</p>
 */
public class ChessUiEngine {

    private ChessGame game; // model
    private JLayeredPane chessBoard; // board view
    private ChessBoardLayout layout;
    private JPanel boardBackground;
    private ChessGutterBorder gutterBorder;
    private PieceFlightController mouseController; // controller
    private MovesScoresheetPanel scoresheetPanel; // game view / interactions
    private Options options;
    private final JPanel view; // everything a host needs to display

    // The castle buttons are kept in line with the position; see updateCastlingButtons
    private JButton whiteKingsideButton;
    private JButton whiteQueensideButton;
    private JButton blackKingsideButton;
    private JButton blackQueensideButton;

    // Whether this game has already shown the board consistency warning
    private boolean boardAuditReported;

    // Support undo/redo
    private final Stack<MoveEvent> undoStack = new Stack<>();
    private final Stack<MoveEvent> redoStack = new Stack<>();

    // Board Squares - they only know how to draw a square and whether they are targeted or highlighted.
    private final BoardSquare[][] boardSquareMatrix = new BoardSquare[8][8];

    // Inside your BoardView / BoardController layer, NOT the domain
    private final Map<ChessPiece, ChessPieceToken> viewTokens = new HashMap<>();

    private static final int SQUARE_SIZE = 70;
    private static final int BANK_SIZE = 40; // outer band: captured slots, turn and material badges
    private static final int COORDINATE_STRIP_SIZE = 16; // inner band: rank and file labels
    private static final int BOARD_BORDER_SIZE = BANK_SIZE + COORDINATE_STRIP_SIZE;
    private static final int BOARD_SIZE = (SQUARE_SIZE * 8) + (BOARD_BORDER_SIZE * 2);
    public static final Integer LAYER_BOARD_SQUARES = Integer.valueOf(0);
    public static final Integer LAYER_CHESS_PIECES  = Integer.valueOf(20);
    public static final Integer LAYER_DECORATIONS   = Integer.valueOf(30); // markers drawn over the pieces
    // (And remember, your dragging piece temporarily jumps up to JLayeredPane.DRAG_LAYER)

    @SuppressWarnings("serial")
    public ChessUiEngine() {
        game = new ChessGame();
        options = new Options();
        mouseController = new PieceFlightController(this);
        scoresheetPanel = new MovesScoresheetPanel();
        chessBoard = new JLayeredPane() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    // Replace your integer division with a clean, precise double calculation:
                    // int squareSize = getWidth() / 8;
                    double squareSizeDouble = (double) getWidth() / 8.0;
                    int squareSize = (int)squareSizeDouble;

                    Color lightSquare = new Color(240, 217, 181); // Classic wood tones
                    Color darkSquare  = new Color(181, 136, 99);

                    for (int file = 0; file < 8; file++) {
                        for (int rank = 0; rank < 8; rank++) {
                            // Alternating checkerboard math
                            g2.setColor(((file + rank) % 2 == 0) ? darkSquare : lightSquare);
                            g2.fillRect(file * squareSize, rank * squareSize, squareSize, squareSize);
                        }
                    }
                } finally {
                    g2.dispose();
                }
            }
        };
        chessBoard.setLayout(layout = new ChessBoardLayout());

        view = createView();
    }

    /**
     * @return the complete game UI (board, control panel and settings), ready
     *     to be placed in any container
     */
    public JPanel getView() {
        return view;
    }

    private JPanel createView() {
        // Create the board wrapper to maintain a perfect square aspect ratio
        JPanel boardWrapper = new JPanel(new GridBagLayout());
        boardWrapper.setBackground(new Color(180, 180, 180));

        chessBoard.setPreferredSize(new Dimension(BOARD_SIZE, BOARD_SIZE));
        chessBoard.setBackground(new Color(220, 220, 220));

        Color lightSquare = new Color(235, 236, 208); // Modern tactical tones
        Color darkSquare  = new Color(119, 149, 86);

        // 1. Create the squares and populate the logical-coordinate lookup matrix.
        // Their color/rank/file are intrinsic and never change; only their visual
        // insertion order into boardBackground (below) depends on board orientation.
        boardBackground = new JPanel(new GridLayout(8, 8));
        for (int rank = 0; rank < 8; rank++) {
            for (int file = 0; file < 8; file++) {
                Color bg = ((file + rank) % 2 == 0) ? darkSquare : lightSquare;
                BoardSquare square = new BoardSquare(game, bg, rank, file);
                square.setOptions(options);
                square.addMouseListener(mouseController); // for right clicks on empty squares
                boardSquareMatrix[file][rank] = square;
            }
        }
        rebuildBoardBackgroundOrder(options.isFlipped());

        placePieces();

        // 2. Lock the background panel to the absolute bottom of your JLayeredPane
        chessBoard.add(boardBackground, JLayeredPane.DEFAULT_LAYER);

        // Force it to fill the entire board canvas via your layout manager
        boardBackground.setBounds(0, 0, BOARD_SIZE, BOARD_SIZE);
        gutterBorder = new ChessGutterBorder(BANK_SIZE, COORDINATE_STRIP_SIZE, game);
        boardBackground.setBorder(gutterBorder);

        // 3. Markers go on their own sheet above the pieces (but below a dragged piece)
        BoardOverlay overlay = new BoardOverlay(game, boardSquareMatrix, options);
        chessBoard.add(overlay, LAYER_DECORATIONS);
        overlay.setBounds(0, 0, BOARD_SIZE, BOARD_SIZE);

        boardWrapper.add(chessBoard);

        JPanel east = new JPanel(new BorderLayout());
        east.add(createControlPanel(), BorderLayout.CENTER);
        east.add(createSettings(), BorderLayout.SOUTH);

        // The board is a fixed size, so scroll rather than squash it when the
        // host window is smaller than the board.
        JScrollPane boardScroller = new JScrollPane(boardWrapper);
        boardScroller.setBorder(null);

        JPanel content = new JPanel(new BorderLayout());
        content.add(boardScroller, BorderLayout.CENTER);
        content.add(east, BorderLayout.EAST);
        return content;
    }

    /**
     * Create a token for every piece in the game and put it on the board.
     */
    private void placePieces() {
        for (ChessPiece piece : game.getActivePieces().values()) {
            ChessPieceToken token = new ChessPieceToken(piece, mouseController);
            // The layer must be explicit: on a restart the board background is
            // already present and would otherwise be drawn over the new tokens.
            chessBoard.setLayer(token, LAYER_CHESS_PIECES);
            chessBoard.add(token, piece.getPosition());
            viewTokens.put(piece, token);
        }
    }

    private void confirmRestart() {
        Object[] choices = { "Yes", "No" };
        int answer = JOptionPane.showOptionDialog(view,
                "Are you sure? The board and move history will be reset.",
                "Restart Game",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE,
                null,
                choices,
                choices[1]); // default to "No" so a stray Enter keeps the game
        if (answer == JOptionPane.YES_OPTION) {
            restart();
        }
    }

    /**
     * Discard the current game and set up a new one. View settings, such as
     * board orientation, are kept.
     */
    public void restart() {
        // Includes captured and promoted-away tokens that are no longer on the board
        for (ChessPieceToken token : viewTokens.values()) {
            chessBoard.remove(token);
        }
        viewTokens.clear();
        undoStack.clear();
        redoStack.clear();

        for (BoardSquare[] fileOfSquares : boardSquareMatrix) {
            for (BoardSquare square : fileOfSquares) {
                square.setPushPinned(false);
                square.setMarkColor(null);
            }
        }

        game.reset();
        placePieces();
        scoresheetPanel.synchronizeHistory(undoStack);

        chessBoard.revalidate();
        chessBoard.repaint();

        boardAuditReported = false;
        afterPositionChange("restart");
    }

    /** Remove every user color mark. Push pins are left alone. */
    private void clearSquareMarks() {
        for (BoardSquare[] fileOfSquares : boardSquareMatrix) {
            for (BoardSquare square : fileOfSquares) {
                square.setMarkColor(null);
            }
        }
    }

    public static void main(String[] args) {
        // Set up the frame environment
        SwingUtilities.invokeLater(() -> {
            ChessUiEngine engine = new ChessUiEngine();

            JFrame frame = new JFrame("Foundation ChessUiEngine Prototype");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new ChessStage(engine));
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    // --- Domain Custom Layout Manager ---
    public static class ChessBoardLayout implements LayoutManager2 {

        private final Map<Component, Point> coordMap = new HashMap<>();
        private boolean flipped;

        public void setFlipped(boolean flipped) {
            this.flipped = flipped;
        }

        public boolean isFlipped() {
            return flipped;
        }

        @Override
        public void addLayoutComponent(Component comp, Object constraints) {
            if (constraints instanceof Point) {
                coordMap.put(comp, new Point((Point) constraints));
            }
        }

        @Override
        public void layoutContainer(Container parent) {
            synchronized (parent.getTreeLock()) {
                JLayeredPane board = (JLayeredPane) parent;
                int boardSize = Math.min(board.getWidth(), board.getHeight()) - (BOARD_BORDER_SIZE*2);
                int squareSize = boardSize / 8;

                // First Pass: Paint the standard alternating checkerboard background canvas layout
                // Using a background panel or direct component layout could go here, 
                // but we will keep this manager purely focused on the piece layout geometry.

                for (Component comp : board.getComponents()) {
                    // CRITICAL RULE: If the piece has taken off into the flying drag layer,
                    // instantly bail out and let the absolute mouse system govern its pixels!
                    if (board.getLayer(comp) == JLayeredPane.DRAG_LAYER) {
                        continue;
                    }

                    Point coord = coordMap.get(comp);
                    if (coord != null) {
                        // Invert rank coordinate because Swing (0,0) is top-left,
                        // while chess rank 0 (1st rank) is bottom-left. When flipped
                        // (black's perspective), invert file instead of rank.
                        int screenCol = flipped ? (7 - coord.x) : coord.x;
                        int screenRow = flipped ? coord.y : (7 - coord.y);
                        int x = screenCol * squareSize + BOARD_BORDER_SIZE;
                        int y = screenRow * squareSize + BOARD_BORDER_SIZE;

                        comp.setBounds(x, y, squareSize, squareSize);
                    }
                }
            }
        }

        public void updateCoordinate(Component comp, Point newCoord) {
            coordMap.put(comp, newCoord);
            if (comp instanceof ChessPieceToken) {
                // This appears to no longer be necessary due to evolution of the app
                // ChessPieceToken t = (ChessPieceToken)comp;
                // t.getPiece().setPosition(newCoord);
            }
        }

        public Point getCoordinate(Component comp) {
            return coordMap.get(comp);
        }

        @Override public void removeLayoutComponent(Component comp) { coordMap.remove(comp); }
        @Override public Dimension preferredLayoutSize(Container p) { return new Dimension(400, 400); }
        @Override public Dimension minimumLayoutSize(Container p) { return new Dimension(200, 200); }
        @Override public Dimension maximumLayoutSize(Container p) { return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE); }
        @Override public void addLayoutComponent(String name, Component comp) {}
        @Override public void invalidateLayout(Container target) {}
        @Override public float getLayoutAlignmentX(Container target) { return 0.5f; }
        @Override public float getLayoutAlignmentY(Container target) { return 0.5f; }
    }

    // --- Interactive Shared Flight Controller (Zero-Allocation Mouse Handler) ---
    public class PieceFlightController extends MouseAdapter {

        // Only one piece can be dragged at a time so despite this being a shared
        // controller, there will be no conflicts piece to piece.
        private Point dragStartOffset = null;
        private Point logicalOriginPoint = null;
        private List<Point> validDestinations;
        private ChessUiEngine engine;

        private PieceFlightController(ChessUiEngine e) {
            this.engine = e;
        }

        /**
         * A right click toggles the push pin of the square under the mouse. Platforms
         * differ on whether the press or the release is the trigger, so both ask here.
         * A popup menu, if one is wanted later, would be shown from here.
         *
         * @return true if the event was a popup trigger, whether or not it did anything
         */
        private boolean handlePopupTrigger(MouseEvent e) {
            // Real right button only: on a Mac, ctrl+left click is also a popup trigger
            if (!e.isPopupTrigger() || !SwingUtilities.isRightMouseButton(e)) {
                return false;
            }

            // While dragging, events belong to the lifted piece and not to what is under the mouse
            if (dragStartOffset == null) {
                // Works from a piece or a square, whichever way round the board is
                final Point at = SwingUtilities.convertPoint((Component) e.getSource(), e.getPoint(), boardBackground);
                final Component under = boardBackground.getComponentAt(at);
                if (under instanceof BoardSquare) {
                    final BoardSquare square = (BoardSquare) under;
                    if (e.isControlDown()) {
                        square.setPushPinned(!square.isPushPinned());
                    } else {
                        final Color wanted = e.isShiftDown() ? BoardSquare.MARK_GREEN : BoardSquare.MARK_RED;
                        square.setMarkColor(wanted.equals(square.getMarkColor()) ? null : wanted);
                    }
                }
            }
            return true;
        }

        @Override
        public void mousePressed(MouseEvent e) {
            if (handlePopupTrigger(e) || e.getButton() != MouseEvent.BUTTON1) {
                return; // only the left button drags
            }

            // For now, enforce that only the pieces can be drag/dropped
            if (!(e.getSource() instanceof ChessPieceToken)) 
                return;

            final JComponent piece = (JComponent) e.getSource();
            final JLayeredPane board = (JLayeredPane) piece.getParent();
            final ChessBoardLayout layout = (ChessBoardLayout) board.getLayout();
            final ChessPieceToken token = (ChessPieceToken)piece;

            // Only initiate drag logic if it is your turn
            if (token.getPiece().isWhite() != game.isWhiteTurn())
                return;

            /* On Lift (`mousePressed`):** 
             * Your coordinator runs the fast vector raycasting math we discussed 
             * to get a list of valid destination `Point` coordinates. 
             * It loops through the target squares at those points and 
             * calls `square.setTargeted(true)`
             * 
             */

            // 1. Get your targeted points from the validator
            validDestinations = game.getValidMovementSquares(token.getPiece());
//                    .getValidator().getValidMoves(game, token.getPiece(),
//                    ChessMoveValidator.EvaluationContext.MOVEMENT, null);

            List<Point> validCaptures = game.getValidControlSquares(token.getPiece());
//                    .getValidator().getValidMoves(game, ((ChessPieceToken)piece).getPiece(),
//                    ChessMoveValidator.EvaluationContext.CONTROL, null);
            // Filter captures: Only allow a CONTROL square if it actively contains an eligible victim
            for (Point capturePoint : validCaptures) {
                ChessPiece occupant = game.getPieceAt(capturePoint);
                if (occupant == null) {
                    // Case B: En Passant Capture (Square is empty, but it's the active temporal target)
                    if (token.getPiece().isPawn() && capturePoint.equals(game.getEnPassantVulnerableSquare())) {
                        validDestinations.add(capturePoint);
                    }
                } else {
                    // Case A: Standard Capture (An enemy piece occupies the target square)
                    if (occupant.isWhite() != ((ChessPieceToken)piece).getPiece().isWhite()) {
                        validDestinations.add(capturePoint);
                    }
                }
            }

            // 2. Direct index routing—zero searching required!
            for (Point targetPoint : validDestinations) {
                BoardSquare square = boardSquareMatrix[targetPoint.x][targetPoint.y];
                square.setTargeted(true);
            }

            // Cache the original anchor coordinate in case the move is canceled
            dragStartOffset = e.getPoint();
            
            // logicalOriginPoint - The bulletproof trap inside mousePressed():
            Point domainPoint = token.getPiece().getPosition();
            Point layoutPoint = layout.getCoordinate(piece);
            if (layoutPoint == null || !layoutPoint.equals(domainPoint)) {
                System.out.println("FORENSIC ALERT -> Component Tracking Desynchronization Detected!");
                System.out.println("   Token Domain Position: " + domainPoint);
                System.out.println("   Layout Map Position:   " + layoutPoint);
                System.out.println("   Component Identity:    " + token.getPiece().getType() + " (" + (token.getPiece().isWhite() ? "White" : "Black") + ")");
            }
            logicalOriginPoint = domainPoint; // Fall back to domain truth to keep gameplay running

            // 1. POP INTO ATMOSPHERE: Lift the piece to the absolute highest layer
            board.setLayer(piece, JLayeredPane.DRAG_LAYER);
            board.moveToFront(piece);

        }

        @Override
        public void mouseDragged(MouseEvent e) {
            if (dragStartOffset == null || !(e.getSource() instanceof JComponent)) 
                return;

            // Translate native cursor deltas straight to raw layout pixels
            JComponent piece = (JComponent) e.getSource();
            int newX = piece.getX() + e.getX() - dragStartOffset.x;
            int newY = piece.getY() + e.getY() - dragStartOffset.y;

            piece.setLocation(newX, newY);
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            // Releasing another button must not drop a piece being dragged with the left one
            if (handlePopupTrigger(e) || e.getButton() != MouseEvent.BUTTON1) {
                return;
            }

            if (!(e.getSource() instanceof JComponent))
                return;

            // A release only ends a drag that mousePressed started; it starts none for
            // the side that is not on the move
            if (dragStartOffset == null) {
                return;
            }

            ChessPieceToken token = (ChessPieceToken) e.getSource();
            ChessPiece piece = token.getPiece();
            JLayeredPane board = (JLayeredPane) token.getParent();
            ChessBoardLayout layout = (ChessBoardLayout) board.getLayout();

            // original...
            int boardSize = board.getWidth() - (BOARD_BORDER_SIZE * 2);
            // Replace your integer division with a clean, precise double calculation:
            // int squareSize = getWidth() / 8;
            double squareSize = (double) boardSize / 8.0;

            // Compute center point of the token to find the targeted square midpoint
            int centerX = token.getX() + (token.getWidth() / 2) - BOARD_BORDER_SIZE;
            int centerY = token.getY() + (token.getHeight() / 2) - BOARD_BORDER_SIZE;

            // floor, not a cast: a cast rounds toward zero, which would put a drop just
            // off the left or top edge on the first column or row
            int screenCol = (int) Math.floor(centerX / squareSize);
            int screenRow = (int) Math.floor(centerY / squareSize);
            boolean flipped = layout.isFlipped();
            int targetFile = flipped ? (7 - screenCol) : screenCol;
            int targetRank = flipped ? screenRow : (7 - screenRow);

            Point droppedAt = new Point(targetFile, targetRank);

            // Check if this specific drop triggers the promotion state. It only looks at the
            // rank, so the move must also be a valid one (which implies it is on the board)
            if (game.isPromotionPending(token.getPiece(), droppedAt) && validDestinations.contains(droppedAt)) {

                // 1. Pause the loop and block the UI with our modal choice selection
                new PromotionChoiceDialog(chessBoard, piece.isWhite(), (chosenType) -> {

                    // 2. DOMAIN MUTATION: Swap the Pawn out for the shiny new piece!
                    final Point enPassantBefore = game.getEnPassantVulnerableSquare();
                    PromotionResult promotionResult = game.executePromotion(piece, droppedAt, chosenType);
                    ChessPiece promotedPiece = promotionResult.getPromotedPiece();
                    ChessPiece capturedPiece = promotionResult.getCapturedPiece();

                    // 3. UI RENDERING MUTATION: Clean up your view maps
                    // NOTE: viewTokens keeps the pawn's entry (matches how captured pieces are
                    // handled elsewhere) so undo can still look its token up and re-add it.
                    chessBoard.remove(token); // Yank the token out of the layout container

                    // If the promoting pawn captured a piece, its view token would otherwise
                    // be orphaned on the board forever - remove it same as a normal capture.
                    if (capturedPiece != null) {
                        chessBoard.remove(viewTokens.get(capturedPiece));
                    }

                    // Generate the new visual piece token wrapper
                    ChessPieceToken newVisualToken = new ChessPieceToken(promotedPiece, engine.mouseController);
                    viewTokens.put(promotedPiece, newVisualToken);

                    // 1. Permanently anchor it into the dedicated piece stratosphere
                    chessBoard.setLayer(newVisualToken, LAYER_CHESS_PIECES);

                    // 2. Map it straight back into your custom layout coordinates
                    layout.updateCoordinate(newVisualToken, droppedAt);
                    chessBoard.add(newVisualToken);

                    // 4. TIMELINE HISTORY UPDATE: Capture the event delta
                    MoveEvent event = new MoveEvent(logicalOriginPoint, droppedAt,
                            piece, capturedPiece,
                            enPassantBefore, false,
                            promotedPiece);
                    undoStack.push(event);
                    redoStack.clear();

                    game.advanceTurn();

                    // Refresh scoreboard and matrices
                    engine.scoresheetPanel.synchronizeHistory(engine.undoStack);

                }).setVisible(true);

            } else {
                // 2. BOUNDARY DEFENSE: Verify the drop is inside the actual 8x8 matrix boundaries
                boolean onboard = targetFile >= 0 && targetFile < 8 && targetRank >= 0 && targetRank < 8;
                if (onboard && validDestinations.contains(droppedAt)) {
                    // cache this value because submitMove will alter it
                    boolean hasNotMoved = token.getPiece().hasNotMoved();
                    final Point enPassantBefore = game.getEnPassantVulnerableSquare();
                    MoveAnalysis result = game.submitMove(logicalOriginPoint, droppedAt);
                    if (result.isAccepted()) {
                        System.out.println("Move was accepted to: " + droppedAt);
                        layout.updateCoordinate(token, droppedAt);
                        if (result.getCapturedPiece().isPresent())
                            board.remove(viewTokens.get(result.getCapturedPiece().get()));

                        MoveEvent move = new MoveEvent(logicalOriginPoint, droppedAt,
                                token.getPiece(), result.getCapturedPiece().orElse(null),
                                enPassantBefore, hasNotMoved);
                        recordMove(move);
                    } else {
                        System.out.println("Move was rejected to: " + droppedAt + ", because " + result.getResultType());
                        // Return safely back to where it was picked up
                        layout.updateCoordinate(token, logicalOriginPoint);
                    }
                } else {
                    System.out.println("Move not valid to: " + droppedAt + ", onboard: " + onboard);
                    System.out.println("Valid Destination were: " + validDestinations);
                    // Return safely back to where it was picked up
                    layout.updateCoordinate(token, logicalOriginPoint);
                }
            }

            // 2a. undecorate destination squares
            for (Point targetPoint : validDestinations) {
                BoardSquare square = boardSquareMatrix[targetPoint.x][targetPoint.y];
                square.setTargeted(false);
                square.setHighlighted(false);
            }

            // 3. DROP TO BEDROCK: Land the piece back down and re-assert layout control
            board.setLayer(token, LAYER_CHESS_PIECES); // JLayeredPane.DEFAULT_LAYER);
            board.revalidate(); 
            board.repaint();

            engine.scoresheetPanel.synchronizeHistory(engine.undoStack);

            dragStartOffset = null;
            logicalOriginPoint = null;

            afterPositionChange("move");

         // Place this at the absolute end of mouseReleased()
            Point modelPoint = token.getPiece().getPosition(); // game.getCoordinateOfPiece(token.getPiece());
            if (modelPoint != null && !modelPoint.equals(droppedAt)) {
                // If a move was truly accepted by the model, modelPoint will match droppedAt.
                // If it was rejected, modelPoint should still match logicalOriginPoint.
                System.out.println("DIAGNOSTIC -> Token View vs Model Integrity Check:");
                System.out.println("   Calculated Target: " + droppedAt);
                System.out.println("   Actual Model State: " + modelPoint);
            }
        }
    }
    
    public void recordMove(MoveEvent event) {
        undoStack.push(event);
        redoStack.clear(); // A fresh player move ALWAYS wipes out the redo timeline
    }

    /**
     * Encapsulate adding a piece to the board for ALL scenarios:
     * 1) undo/redo
     * 2) drop piece (standard drag/drop)
     * 3) ...
     */
    public void addPieceToBoard(ChessPiece piece, boolean actuallyNeedsAdded) {
        // TODO use instance object for layout
        ChessBoardLayout layout = (ChessBoardLayout) chessBoard.getLayout();
        ChessPieceToken token = viewTokens.get(piece);

        // 1. Permanently anchor it into the dedicated piece stratosphere
        chessBoard.setLayer(token, LAYER_CHESS_PIECES);

        // 2. Map it straight back into your custom layout coordinates
        layout.updateCoordinate(token, piece.getPosition());

        // 3. 
        if (actuallyNeedsAdded)
         chessBoard.add(token);

    }

    /**
     * Encapsulate removing a piece from the board for ALL scenarios:
     * 1) undo/redo
     * 2) drop piece (standard drag/drop)
     * 3) ...
     */
    public void removePieceFromBoard(ChessPiece piece) {
        
    }

    public void undoLastMove() {
        if (undoStack.isEmpty()) return;

        final MoveEvent event = undoStack.pop();
        // TODO use instance object for layout
//        ChessBoardLayout layout = (ChessBoardLayout) chessBoard.getLayout();

        // 1. Teleport the primary piece straight back to its home coordinate
        game.restoreMovedPiece(event);
        // A promoted piece's token was fully removed from the board (not just repositioned),
        // so the original piece's token needs to be re-added, not merely relocated.
        boolean pawnTokenNeedsReAdd = event.getPromotedPiece() != null;
        this.addPieceToBoard(event.getMovedPiece(), pawnTokenNeedsReAdd);
//        ChessPieceToken movedToken = viewTokens.get(event.getMovedPiece());
//        layout.updateCoordinate(movedToken, event.getOrigin());

        // 1b. Promotion: banish the promoted piece's token now that the pawn is back
        if (event.getPromotedPiece() != null) {
            chessBoard.remove(viewTokens.get(event.getPromotedPiece()));
        }

        // 2. Resurrection: If a piece was captured, pop it back into existence!
        if (event.getCapturedPiece() != null) {
            game.restoreCapturedPiece(event);
            this.addPieceToBoard(event.getCapturedPiece(), true);
        }

        // 2b. Castling: teleport the rook's half of the move back too
        if (event.getRookMoved() != null) {
            game.restoreCastleRook(event);
            this.addPieceToBoard(event.getRookMoved(), false);
        }

        // 3. Restore the temporal En Passant target window
        game.setEnPassantVulnerableSquare(event.getEnPassantSquareBeforeMove());

        // All pieces are back in place, so the square control counts can be rebuilt
        game.refreshControlMatrix();

        // 4. Push to redo stack so the user can change their mind
        redoStack.push(event);

        // Update the visual scoreboard
        this.scoresheetPanel.synchronizeHistory(this.undoStack);
        
        // 5. Broadcast to the UI layer to clean house
        // --- THE SWING CACHE SMASHER ---
        // This turned out to be un-necessary but leaving in case it becomes necessary later
        //chessBoard.invalidate(); // Forcefully declare the entire container hierarchy invalid
        //chessBoard.doLayout();   // Tell the layout manager to immediately reposition children based on the new coords
        chessBoard.revalidate();
        chessBoard.repaint();

        afterPositionChange("undo");
    }

    /**
     * Toggle board orientation. Purely a view concern - the domain model stays
     * in logical (file, rank) space regardless of which side is drawn at the bottom.
     */
    public void setFlipped(boolean flipped) {
        layout.setFlipped(flipped);
        gutterBorder.setFlipped(flipped);
        rebuildBoardBackgroundOrder(flipped);
        chessBoard.revalidate();
        chessBoard.repaint();
    }

    private void rebuildBoardBackgroundOrder(boolean flipped) {
        boardBackground.removeAll();
        if (flipped) {
            for (int rank = 0; rank < 8; rank++) {
                for (int file = 7; file > -1; file--) {
                    boardBackground.add(boardSquareMatrix[file][rank]);
                }
            }
        } else {
            for (int rank = 7; rank > -1; rank--) {
                for (int file = 0; file < 8; file++) {
                    boardBackground.add(boardSquareMatrix[file][rank]);
                }
            }
        }
        boardBackground.revalidate();
        boardBackground.repaint();
    }

    public JPanel createControlPanel() {
        Border b = new CompoundBorder(
                new EmptyBorder(0, 4, 4, 4),
                new TitledBorder("Control Panel")
                );
        
        JPanel controlPanel = new JPanel(new BorderLayout());
        controlPanel.setBorder(b);

        Box south = Box.createVerticalBox();

        JPanel undo = createUndoRedoPanel();
        south.add(undo);
        JPanel castling = createCastlingPanel();
        south.add(castling);


        controlPanel.add(scoresheetPanel, BorderLayout.CENTER);
        controlPanel.add(south, BorderLayout.SOUTH);

        return controlPanel;
    }
    
    private JPanel createCastlingPanel() {
        JPanel p = new JPanel();

        whiteKingsideButton = new JButton("K");
        whiteKingsideButton.setBackground(Color.white);
        whiteKingsideButton.setForeground(Color.black);
        whiteKingsideButton.addActionListener(e -> performCastle(true, true));
        p.add(whiteKingsideButton);

        whiteQueensideButton = new JButton("Q");
        whiteQueensideButton.setBackground(Color.white);
        whiteQueensideButton.setForeground(Color.black);
        whiteQueensideButton.addActionListener(e -> performCastle(true, false));
        p.add(whiteQueensideButton);

        blackKingsideButton = new JButton("K");
        blackKingsideButton.setBackground(Color.black);
        blackKingsideButton.setForeground(Color.white);
        blackKingsideButton.addActionListener(e -> performCastle(false, true));
        p.add(blackKingsideButton);

        blackQueensideButton = new JButton("Q");
        blackQueensideButton.setBackground(Color.black);
        blackQueensideButton.setForeground(Color.white);
        blackQueensideButton.addActionListener(e -> performCastle(false, false));
        p.add(blackQueensideButton);

        updateCastlingButtons();

        return p;
    }

    private void performCastle(boolean white, boolean kingside) {
        ChessPiece king = game.getKing(white);
        ChessPiece rook = game.getRook(white, kingside);
        if (king == null || rook == null) {
            return;
        }

        Point kingOrigin = king.getPosition();
        Point rookOrigin = rook.getPosition();

        final Point enPassantBefore = game.getEnPassantVulnerableSquare();
        MoveAnalysis result = game.submitCastle(white, kingside);
        if (!result.isAccepted()) {
            System.out.println("Castle rejected: " + result.getResultType());
            return;
        }

        addPieceToBoard(king, false);
        addPieceToBoard(rook, false);
        chessBoard.revalidate();
        chessBoard.repaint();

        // Castling requires an unmoved king, so this was the king's first move
        MoveEvent event = new MoveEvent(kingOrigin, king.getPosition(), king, null, enPassantBefore, true,
                rook, rookOrigin, rook.getPosition());
        recordMove(event);

        scoresheetPanel.synchronizeHistory(undoStack);
        afterPositionChange("castle");
    }

    /**
     * Housekeeping for every change to the position: bring the castling buttons in
     * line with it and check that the board and the game agree.
     */
    private void afterPositionChange(String what) {
        updateCastlingButtons();

        final List<String> problems = BoardAudit.check(game, chessBoard, layout, viewTokens);
        if (problems.isEmpty()) {
            return;
        }

        final StringBuilder report = new StringBuilder();
        report.append("Board consistency check failed after ").append(what).append(":");
        for (final String problem : problems) {
            report.append("\n  - ").append(problem);
        }
        report.append("\nMoves so far:");
        for (final MoveEvent move : undoStack) {
            report.append(' ').append(move.toAlgebraicNotation().trim());
        }
        System.err.println(report);

        // Once per game: the same fault would otherwise be reported after every move
        if (!boardAuditReported) {
            boardAuditReported = true;
            JOptionPane.showMessageDialog(view, report.toString(), "Board consistency check",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    /** A castle button is usable only for the side to move, and when that castle is available. */
    private void updateCastlingButtons() {
        whiteKingsideButton.setEnabled(game.isWhiteTurn() && game.isCastlingAvailable(true, true));
        whiteQueensideButton.setEnabled(game.isWhiteTurn() && game.isCastlingAvailable(true, false));
        blackKingsideButton.setEnabled(!game.isWhiteTurn() && game.isCastlingAvailable(false, true));
        blackQueensideButton.setEnabled(!game.isWhiteTurn() && game.isCastlingAvailable(false, false));
    }

    public JPanel createUndoRedoPanel() {
        JPanel p = new JPanel();

        JButton btn = new JButton("Undo");
        p.add(btn);
        btn.addActionListener(e -> {
            this.undoLastMove();
        });
        btn = new JButton("Redo");
        p.add(btn);

        btn = new JButton("Restart");
        p.add(btn);
        btn.addActionListener(e -> {
            this.confirmRestart();
        });

        btn = new JButton("Clear Colors");
        btn.setToolTipText("Remove all square colors (push pins are kept)");
        p.add(btn);
        btn.addActionListener(e -> {
            this.clearSquareMarks();
        });

        p.add(new PgnExportButton(undoStack));

        return p;
    }

    /**
     * One grid for all settings, so that every checkbox column starts at the left
     * edge: the board-wide options first, then a column per side for the options
     * chosen separately for White and Black.
     */
    private JPanel createSettingsGrid() {
        JPanel p = new JPanel(new GridBagLayout());

        // Board-wide options span all three columns
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        c.gridwidth = 4;
        c.gridy = 0;
        p.add(options.Chooser.FLIP_BOARD, c);
        c.gridy = 1;
        p.add(options.Chooser.SHOW_CONTROL_BADGES, c);
        c.gridy = 2;
        p.add(options.Chooser.SHOW_SQUARE_STRENGTH, c);
        c.gridy = 3;
        p.add(options.Chooser.AUTO_MARK_KING_SQUARES, c);
        c.gridy = 4;
        p.add(options.Chooser.SHOW_FAVORABLE_TRADES, c);

        c.gridy = 5;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 0, 4, 0);
        p.add(new JSeparator(), c);

        c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, 0, 4);
        c.gridy = 6;
        c.gridx = 0;
        p.add(new JLabel("White"), c);
        c.gridx = 1;
        p.add(new JLabel("Black"), c);

        addSideSettingsRow(p, 7, "X-Ray Badges",
                options.Chooser.SHOW_WHITE_XRAY_BADGES, options.Chooser.SHOW_BLACK_XRAY_BADGES);
        addSideSettingsRow(p, 8, "Ignore King",
                options.Chooser.IGNORE_WHITE_KING, options.Chooser.IGNORE_BLACK_KING);
        addSideSettingsRow(p, 9, "Pin Squares",
                options.Chooser.SHOW_WHITE_PIN_SQUARES, options.Chooser.SHOW_BLACK_PIN_SQUARES);

        return p;
    }

    private void addSideSettingsRow(JPanel p, int row, String label, JCheckBox white, JCheckBox black) {
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, 0, 4);
        c.gridy = row;

        // The tooltips stand in for the text these checkboxes do not have
        white.setToolTipText(label + " (White)");
        black.setToolTipText(label + " (Black)");
        c.gridx = 0;
        p.add(white, c);
        c.gridx = 1;
        p.add(black, c);
        c.gridx = 2;
        p.add(new JLabel(label), c);
        c.gridx = 3;
        c.insets = new Insets(0, 4, 0, 0);
        p.add(createToggleBothLink(label, white, black), c);
    }

    /**
     * A button styled as a web link that flips each of a row's two checkboxes to
     * its opposite value.
     */
    private JButton createToggleBothLink(String label, JCheckBox white, JCheckBox black) {
        final JButton link = new JButton("<html><u>Toggle Both</u></html>");
        link.setToolTipText("Toggle " + label + " for White and Black");
        link.setBorder(new EmptyBorder(0, 0, 0, 0));
        link.setContentAreaFilled(false);
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        link.setFont(link.getFont().deriveFont(link.getFont().getSize2D() - 1.0f));

        // Not every look and feel defines a link color
        final Color linkColor = UIManager.getColor("Component.linkColor");
        link.setForeground(linkColor != null ? linkColor : new Color(0, 102, 204));

        // doClick, unlike setSelected, also runs each checkbox's own listeners
        link.addActionListener(e -> {
            white.doClick(0);
            black.doClick(0);
        });
        return link;
    }

    public JPanel createSettings() {
        Border b = new CompoundBorder(
            new EmptyBorder(0, 4, 4, 4),
            new TitledBorder("Settings")
        );

        JPanel settings = new JPanel(new BorderLayout());
        settings.setBorder(b);

        JPanel container = new JPanel(new BorderLayout());
        settings.add(container, BorderLayout.CENTER);

        this.options.Chooser.FLIP_BOARD.addActionListener(e -> {
            this.setFlipped(this.options.isFlipped());
        });

        // The overlay reads the badge settings as it paints, so a repaint is all they need
        this.options.Chooser.SHOW_CONTROL_BADGES.addActionListener(e -> {
            chessBoard.repaint();
        });

        this.options.Chooser.SHOW_SQUARE_STRENGTH.addActionListener(e -> {
            for (BoardSquare[] squares : boardSquareMatrix) {
                for (BoardSquare square : squares) {
                    square.setDrawControlIndicators(this.options.showSquareStrength());
                }
            }
            chessBoard.repaint();
        });

        this.options.Chooser.AUTO_MARK_KING_SQUARES.addActionListener(e -> {
            chessBoard.repaint();
        });

        this.options.Chooser.SHOW_FAVORABLE_TRADES.addActionListener(e -> {
            chessBoard.repaint();
        });

        this.options.Chooser.SHOW_WHITE_XRAY_BADGES.addActionListener(e -> {
            chessBoard.repaint();
        });

        this.options.Chooser.SHOW_BLACK_XRAY_BADGES.addActionListener(e -> {
            chessBoard.repaint();
        });

        this.options.Chooser.SHOW_WHITE_PIN_SQUARES.addActionListener(e -> {
            chessBoard.repaint();
        });

        this.options.Chooser.SHOW_BLACK_PIN_SQUARES.addActionListener(e -> {
            chessBoard.repaint();
        });

        this.options.Chooser.IGNORE_WHITE_KING.addActionListener(e -> {
            game.setExcludeKingFromControl(true, this.options.ignoreWhiteKing());
            chessBoard.repaint();
        });

        this.options.Chooser.IGNORE_BLACK_KING.addActionListener(e -> {
            game.setExcludeKingFromControl(false, this.options.ignoreBlackKing());
            chessBoard.repaint();
        });

        container.add(createSettingsGrid(), BorderLayout.WEST);

        return settings;
    }

}
