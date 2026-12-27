package org.jwellman.demo.chess;

import javax.swing.JPanel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Stroke;

@SuppressWarnings("serial")
public class BoardSquare extends JPanel {

    private ChessGame game;
    private Color baseColor;
    private boolean targeted = false;
    private boolean highlighted = false;
    private boolean pushPinned = false;
    private Color markColor = null;
    private Options options;
    private int rank;
    private int file;

    // Modern tactical tones TODO make themeable
    @SuppressWarnings("unused")
    private static Color lightSquare = new Color(235, 236, 208); 
    private static Color darkSquare  = new Color(119, 149, 86);

    /** Flat fill for a square that neither side controls, while square strength is shown. */
    private static final Color UNCONTROLLED = new Color(155, 155, 155);
    /** False leaves uncontrolled squares showing the checkerboard. */
    private static final boolean FILL_UNCONTROLLED_SQUARES = true;

    // Options (per square, so that each open board keeps its own settings)
    private boolean drawControlIndicators = true;

    /** User color marks (right click / shift+right click). */
    static final Color MARK_RED = new Color(240, 128, 118);
    static final Color MARK_GREEN = new Color(140, 205, 125);

    /** A piece that a cheaper enemy piece can capture (favorable trade); red is reserved for outnumbered pieces. */
    private static final Color TRADE_ORANGE = new Color(255, 140, 0, 160);

    private static final Color HIGHLIGHT =new Color(59, 130, 246, 60);
    private static final Stroke STROKE_TARGETTED = new BasicStroke(4.0f);

    public BoardSquare(ChessGame g, Color baseColor, int rank, int file) {
        this.baseColor = baseColor;
        this.setOpaque(true); // Let Swing optimize background clearing
        this.setBackground(this.baseColor);
        this.rank = rank;
        this.file = file;
        this.game = g;
    }

    /**
     * Returns true if this square represents a light (white) tile,
     * or false if it represents a dark (black) tile.
     */
    public boolean isLightSquare() {
        // If the sum of file and rank is odd, it's a light square
        return (this.file + this.rank) % 2 != 0;
    }
    
    int getFile() {
        return file;
    }

    int getRank() {
        return rank;
    }

    /** Whether this square is a destination of the piece being dragged; drawn by {@link BoardOverlay}. */
    boolean isTargeted() {
        return targeted;
    }

    /**
     * Whether the user has marked this square. Called a "push pin" so as not to be
     * confused with a pinned piece. Drawn by {@link BoardOverlay}.
     */
    boolean isPushPinned() {
        return pushPinned;
    }

    /** The user's color mark for this square, or null if none. Painted under the pieces. */
    Color getMarkColor() {
        return markColor;
    }

    // --- Reactive Setters ---

    /** The display settings, read while painting. Without them no king coloring is done. */
    void setOptions(Options options) {
        this.options = options;
    }

    void setMarkColor(Color markColor) {
        if (this.markColor != markColor) {
            this.markColor = markColor;
            this.repaint();
        }
    }

    void setPushPinned(boolean pushPinned) {
        if (this.pushPinned != pushPinned) {
            this.pushPinned = pushPinned;
            this.repaint();
        }
    }

    public void setTargeted(boolean targeted) {
        if (this.targeted != targeted) {
            this.targeted = targeted;
            this.repaint(); // <-- Instantly schedules an isolated pixel update!
        }
    }

    public void setHighlighted(boolean highlighted) {
        if (this.highlighted != highlighted) {
            this.highlighted = highlighted;
            this.repaint();
        }
    }

    public void setDrawControlIndicators(boolean drawControlIndicators) {
        this.drawControlIndicators = drawControlIndicators;
    }

    /**
     * For a square next to a king that is being ignored (Ignore King ticked): red if the king cannot
     * go there (own piece, or controlled by the opponent), green if it is free.
     * Squares holding an opposing piece are left alone. Returns null for no coloring.
     * Computed while painting, so it always follows the current position and settings.
     */
    private Color kingZoneColor() {
        if (options == null || !options.autoMarkKingSquares()) {
            return null;
        }

        for (boolean whiteKing : new boolean[] { true, false }) {
            if (!options.ignoreKing(whiteKing)) {
                continue; // only done while that king is being ignored
            }
            final ChessPiece king = game.getKing(whiteKing);
            if (king == null) {
                continue;
            }
            final Point kingAt = king.getPosition();
            final int distance = Math.max(Math.abs(kingAt.x - file), Math.abs(kingAt.y - rank));
            if (distance != 1) {
                continue; // not one of the (up to) eight squares around the king
            }

            if (game.hasPieceAt(file, rank)) {
                final boolean ownPiece = game.getPieceAt(new Point(file, rank)).isWhite() == whiteKing;
                return ownPiece ? MARK_RED : null;
            }

            final SquareControlMatrix matrix = game.getControlMatrix();
            final int opponentControl = whiteKing
                    ? matrix.getBlackAttackerCount(file, rank)
                    : matrix.getWhiteAttackerCount(file, rank);
            return opponentControl > 0 ? MARK_RED : MARK_GREEN;
        }
        return null;
    }

    /** True when the opposing side has more attackers on the square than the piece's side has defenders (the red rule). */
    private static boolean isOutnumbered(boolean pieceIsWhite, int whiteAttackers, int blackAttackers) {
        return pieceIsWhite ? blackAttackers > whiteAttackers : whiteAttackers > blackAttackers;
    }

    /**
     * Whether the piece on this square could be captured by an enemy piece worth less than itself,
     * a favorable trade for the attacker even when the piece is adequately guarded.
     * Does not consider x-rays, pins or whose turn it is; it only flags an imbalance to evaluate.
     */
    private boolean tradeFavorsAttacker(SquareControlMatrix matrix, boolean pieceIsWhite) {
        if (options == null || !options.showFavorableTrades()) {
            return false;
        }

        final ChessPiece piece = game.getPieceAt(new Point(file, rank));
        if (piece == null || piece.getType() == ChessPiece.Type.KING) {
            return false;
        }

        final int cheapestEnemy = pieceIsWhite
                ? matrix.getBlackMinAttackerValue(file, rank)
                : matrix.getWhiteMinAttackerValue(file, rank);
        if (cheapestEnemy == SquareControlMatrix.NO_ATTACKER) {
            return false;
        }
        return cheapestEnemy < piece.getValue();
    }

    @Override
    protected void paintComponent(Graphics g) {

        // Paints the underlying tile background
        super.paintComponent(g); 

        final Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            final boolean pieceOnThisSquare = game.hasPieceAt(this.file, this.rank);
            final boolean pieceIsWhite = pieceOnThisSquare && game.getPieceAt(new Point(file, rank)).isWhite();
            final boolean pieceIsBlack = pieceOnThisSquare && !pieceIsWhite;

            if (highlighted) {
                // If it's the last moved square or a special check context, wash it in a soft glow
                g2.setColor(HIGHLIGHT); // Sleek translucent blue
                g2.fillRect(0, 0, getWidth(), getHeight());
            }

            if (drawControlIndicators) {
                // Reach into the fast, pre-calculated engine cache
                final SquareControlMatrix matrix = game.getControlMatrix();
                final int whiteAttackers = matrix.getWhiteAttackerCount(this.file, this.rank);
                final int blackAttackers = matrix.getBlackAttackerCount(this.file, this.rank);

                // --- Control Indicator ---
                int barHeight = getHeight(); // 12;
                int yOffset = getHeight() - barHeight;

                // Determine semantic color based on majority rules
                if (whiteAttackers > 0 || blackAttackers > 0) {

                    // "normalize" the background between light and dark for visual consistency
//                    if (isLightSquare()) {
//                    }
                      g2.setColor(darkSquare);
//                    if (whiteAttackers > blackAttackers) {
//                        g2.setColor(lightSquare);
//                    } else if (blackAttackers > whiteAttackers) {
//                        g2.setColor(darkSquare);
//                    } else {
//                        g2.setColor(Color.white);  // Blue for contested ties
//                    }
                    // Paint the clean control anchor strip across the bottom floorboard
                    g2.fillRect(0, yOffset, getWidth(), barHeight);

                    // paint the translucent color - old
//                    if (whiteAttackers > blackAttackers) {
//                        if (isLightSquare()) {
//                            g2.setColor(new Color(240, 255, 240, 200)); // Clean, luminous white-blue
////                            g2.setColor(new Color(240, 240, 245, 128)); // Clean, luminous white-blue
//                        } else {
//                            g2.setColor(new Color(240, 240, 245, 128)); // Clean, luminous white-blue
//                        }
//                    } else if (blackAttackers > whiteAttackers) {
//                        if (isLightSquare()) {
//                            g2.setColor(new Color(30, 35, 30, 80));   // Deep, tactical dark charcoal
//                        } else {
//                            g2.setColor(new Color(30, 30, 30, 16));   // Deep, tactical dark charcoal
//                        }
//                    } else {
//                        g2.setColor(new Color(0, 0, 128, 128));  // Mid-tone slate grey for contested ties
//                    }
//                    // Paint the clean control anchor strip across the bottom floorboard
//                    g2.fillRect(0, yOffset, getWidth(), barHeight);

                    
                    // paint the translucent color - new
                    final boolean favorableTrade = pieceOnThisSquare
                            && !isOutnumbered(pieceIsWhite, whiteAttackers, blackAttackers)
                            && tradeFavorsAttacker(matrix, pieceIsWhite);

                    if (favorableTrade) {
                        g2.setColor(TRADE_ORANGE);
                    } else if (whiteAttackers > blackAttackers) {
                        if (pieceOnThisSquare && pieceIsBlack) {
                            g2.setColor(new Color(240, 0, 0, 128)); // red
                        } else {
                            g2.setColor(new Color(240, 240, 245, 128)); // Clean, luminous white-blue
                        }
                    } else if (blackAttackers > whiteAttackers) {
                        if (pieceOnThisSquare && pieceIsWhite) {
                            g2.setColor(new Color(240, 0, 0, 128)); // red
                        } else {
                            g2.setColor(new Color(30, 30, 30, 64));   // Deep, tactical dark charcoal
                        }
                    } else {
                        g2.setColor(new Color(0, 0, 128, 128));  // Blue for contested ties
                    }
                    // Paint the clean control anchor strip across the bottom floorboard
                    g2.fillRect(0, yOffset, getWidth(), barHeight);
                } else if (FILL_UNCONTROLLED_SQUARES) {
                    g2.setColor(UNCONTROLLED);
                    g2.fillRect(0, 0, getWidth(), getHeight());
                }

            }

            // Automatic king-escape coloring sits under the user's own marks
            final Color kingZone = kingZoneColor();
            if (kingZone != null) {
                g2.setColor(kingZone);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }

            // The user's own color mark goes last so the control fills cannot hide it
            if (markColor != null) {
                g2.setColor(markColor);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }

        } finally {
            g2.dispose(); // Guarantee disposal to prevent graphic context memory leaks
        }
    }

    protected void paintComponent_old(Graphics g) {
        // 1. Let the native pipeline handle the default flat background square fill
        super.paintComponent(g); 
        
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // 2. Render web-style target overlays based on active state properties
            if (targeted) {
                // Peek ahead to see if a piece component is currently sitting on top of us
                boolean holdsPiece = (this.getComponentCount() > 0) || game.hasPieceAt(this.file, this.rank);

                if (holdsPiece) {
                    // TARGET CAPTURE: Draw a thick, gorgeous outer ring framing the square
                    // g2.setColor(new Color(34, 197, 94, 180)); // Velvet Emerald Green tint
                    g2.setColor(new Color(180, 180, 180, 180)); 
                    g2.setStroke(STROKE_TARGETTED); // Thick vector ring

                    // Inset it by 3px so it sits cleanly inside the square margins
                    g2.drawOval(3, 3, getWidth() - 6, getHeight() - 6);
                } else {
                    // STANDARD MOVE: Draw the clean, modern center dot
                    // g2.setColor(new Color(34, 197, 94, 180)); // Velvet Emerald Green tint
                    g2.setColor(new Color(180, 180, 180, 180)); 
                    int radius = getWidth() / 4;
                    int center = getWidth() / 2;
                    g2.fillOval(center - (radius / 2), center - (radius / 2), radius, radius);
                }
            }

            if (highlighted) {
                // If it's the last moved square or a special check context, wash it in a soft glow
                g2.setColor(HIGHLIGHT); // Sleek translucent blue
                g2.fillRect(0, 0, getWidth(), getHeight());
            }

            // 3. High-Craft Debugging Overlay: Render Rank & File
            boolean debug = false;
            if (debug) {
                // Using a muted, semi-transparent gray so it's legible on both light and dark squares
                g2.setColor(Color.MAGENTA); //(new Color(128, 128, 128, 140)); 
                g2.setFont(new Font(Font.MONOSPACED, Font.BOLD, 11));
                
                // Format as a clean matrix coordinate, e.g., "(2,3)"
                String debugText = String.format("(%d,%d)", this.file, this.rank);
                
                // Draw in the upper-left corner with a small 6px padding cushion
                g2.drawString(debugText, 6, 16);
            }
            
        } finally {
            g2.dispose();
        }
    }

}
