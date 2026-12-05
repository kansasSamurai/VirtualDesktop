package org.jwellman.demo.chess;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;

/**
 * A transparent sheet over the whole board that draws every marker above the
 * pieces: pin line outlines, move targets, control badges, x-ray markers and the en
 * passant ring. Fills that color a whole
 * square belong underneath the pieces, in {@link BoardSquare}.
 *
 * <p>Marker positions are taken from the squares themselves, so board orientation
 * needs no handling here. Mouse events pass through to the pieces below.</p>
 */
@SuppressWarnings("serial")
class BoardOverlay extends JComponent {

    private static final Color TARGET_RING = new Color(180, 180, 180, 180);
    private static final Color TARGET_DOT = new Color(90, 90, 90, 180);
    private static final Color XRAY_BADGE = new Color(126, 58, 212);
    private static final Color XRAY_RING = new Color(224, 64, 251);
    private static final Stroke STROKE_XRAY_RING = new BasicStroke(3.0f);
    /** The numbered x-ray badges are switched off for now in favor of the ring. */
    private static final boolean SHOW_XRAY_COUNT_BADGES = false;
    /** Small white and black dots on the x-ray ring naming the side(s) responsible. */
    private static final boolean SHOW_XRAY_SIDE_DOTS = true;
    private static final int XRAY_DOT_DIAMETER = 14;
    private static final Stroke STROKE_XRAY_DOT = new BasicStroke(1.0f);
    private static final Stroke STROKE_TARGET_RING = new BasicStroke(4.0f);
    private static final Color PUSH_PIN = new Color(255, 170, 0);
    private static final Color PUSH_PIN_RIM = new Color(60, 40, 0);
    private static final Stroke STROKE_PUSH_PIN_RIM = new BasicStroke(1.0f);
    private static final int PUSH_PIN_DIAMETER = 12;
    private static final int PUSH_PIN_MARGIN = 2; // small, to stay clear of the x-ray side dot
    private static final Stroke STROKE_XRAY_RIM = new BasicStroke(2.0f);
    private static final Font BADGE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 10);
    private static final int BADGE_DIAMETER = 14;
    private static final int BADGE_MARGIN = 4; // inset from the square's edges
    private static final Color PIN_LINE_EMPTY = new Color(190, 140, 50, 170);
    private static final Color PIN_LINE_OCCUPIED = new Color(255, 0, 0);
    private static final Stroke STROKE_PIN_LINE = new BasicStroke(3.0f);
    private static final int PIN_LINE_INSET = 7; // from the square's edges
    private static final Color EN_PASSANT_RING = new Color(0, 200, 220);
    private static final Stroke STROKE_EN_PASSANT_RING = new BasicStroke(
            3.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, new float[] { 6.0f, 4.0f }, 0.0f);

    private final ChessGame game;
    private final BoardSquare[][] squares;
    private final Options options;

    /**
     * @param game source of the control counts
     * @param squares the board squares, indexed [file][rank]; read at paint time
     * @param options the user's current display settings
     */
    BoardOverlay(ChessGame game, BoardSquare[][] squares, Options options) {
        this.game = game;
        this.squares = squares;
        this.options = options;
    }

    /**
     * Reports no point as inside, which lets mouse events reach the layers below.
     */
    @Override
    public boolean contains(int x, int y) {
        return false;
    }

    @Override
    protected void paintComponent(Graphics g) {
        for (BoardSquare[] fileOfSquares : squares) {
            for (BoardSquare square : fileOfSquares) {
                final Rectangle area = SwingUtilities.convertRectangle(square.getParent(), square.getBounds(), this);

                // A graphics context local to the square: (0, 0) is its top left corner
                final Graphics2D g2 = (Graphics2D) g.create(area.x, area.y, area.width, area.height);
                try {
                    g2.setFont(BADGE_FONT);
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    paintMarkers(g2, square, area.width, area.height);
                } finally {
                    g2.dispose();
                }
            }
        }
    }

    private void paintMarkers(Graphics2D g2, BoardSquare square, int width, int height) {
        final int file = square.getFile();
        final int rank = square.getRank();
        final SquareControlMatrix matrix = game.getControlMatrix();
        final int left = BADGE_MARGIN;
        final int right = width - BADGE_DIAMETER - BADGE_MARGIN;
        final int top = BADGE_MARGIN;
        final int bottom = height - BADGE_DIAMETER - BADGE_MARGIN;

        // Drawn first so that every other marker stays on top of it
        paintPinLine(g2, matrix, file, rank, width, height);

        // Drawn before the targets and badges so that they stay on top of it
        final boolean whiteXray = options.showWhiteXrayBadges() && matrix.getWhiteLatentCount(file, rank) > 0;
        final boolean blackXray = options.showBlackXrayBadges() && matrix.getBlackLatentCount(file, rank) > 0;
        if (whiteXray || blackXray) {
            paintXrayRing(g2, width);
        }
        // Dashed, so that an x-ray ring underneath still shows through
        if (new Point(file, rank).equals(game.getEnPassantCapturablePawn())) {
            paintEnPassantRing(g2, width);
        }
        // After the rings so that they sit on top of them. White upper left, black upper right
        if (SHOW_XRAY_SIDE_DOTS) {
            if (whiteXray) {
                paintXraySideDot(g2, width, -1, Color.WHITE);
            }
            if (blackXray) {
                paintXraySideDot(g2, width, 1, Color.BLACK);
            }
        }

        if (square.isTargeted()) {
            paintTarget(g2, game.hasPieceAt(file, rank), width);
        }

        // Control badges are a more specific form of square strength, so they need both settings.
        // White lower left, black lower right.
        if (options.showSquareStrength() && options.showControlBadges()) {
            drawControlBadge(g2, matrix.getWhiteAttackerCount(file, rank), left, bottom, Color.WHITE, Color.BLACK);
            drawControlBadge(g2, matrix.getBlackAttackerCount(file, rank), right, bottom, Color.BLACK, Color.WHITE);
        }

        // White upper left, black upper right
        if (SHOW_XRAY_COUNT_BADGES && options.showWhiteXrayBadges()) {
            drawXrayBadge(g2, matrix.getWhiteLatentCount(file, rank), left, top, Color.WHITE);
        }
        if (SHOW_XRAY_COUNT_BADGES && options.showBlackXrayBadges()) {
            drawXrayBadge(g2, matrix.getBlackLatentCount(file, rank), right, top, Color.BLACK);
        }

        if (square.isPushPinned()) {
            paintPushPin(g2, width, height);
        }
    }

    /**
     * A square outline inside a square flagged as a pin line: bright when a piece
     * of the flagged side stands there, muted otherwise. When the square is flagged
     * for both sides, the bright color wins.
     */
    private void paintPinLine(Graphics2D g2, SquareControlMatrix matrix, int file, int rank,
            int width, int height) {
        final boolean white = options.showWhitePinSquares() && matrix.isPinLine(file, rank, true);
        final boolean black = options.showBlackPinSquares() && matrix.isPinLine(file, rank, false);
        if (!white && !black) {
            return;
        }

        final ChessPiece occupant = game.getPieceAt(new Point(file, rank));
        final boolean occupied = occupant != null && (occupant.isWhite() ? white : black);

        g2.setColor(occupied ? PIN_LINE_OCCUPIED : PIN_LINE_EMPTY);
        g2.setStroke(STROKE_PIN_LINE);
        g2.drawRect(PIN_LINE_INSET, PIN_LINE_INSET,
                width - (PIN_LINE_INSET * 2), height - (PIN_LINE_INSET * 2));
    }

    /** Where the push pin sits in its square; change to experiment. */
    private enum PinPosition { CENTER, UPPER_LEFT, UPPER_RIGHT, LOWER_LEFT, LOWER_RIGHT }

    private static final PinPosition PUSH_PIN_POSITION = PinPosition.CENTER;

    /** The user's own mark, placed in the square according to {@link #PUSH_PIN_POSITION}. */
    private void paintPushPin(Graphics2D g2, int width, int height) {
        final int far = PUSH_PIN_MARGIN;
        final int right = width - PUSH_PIN_DIAMETER - PUSH_PIN_MARGIN;
        final int bottom = height - PUSH_PIN_DIAMETER - PUSH_PIN_MARGIN;
        final int centerX = (width - PUSH_PIN_DIAMETER) / 2;
        final int centerY = (height - PUSH_PIN_DIAMETER) / 2;

        final int x;
        final int y;
        switch (PUSH_PIN_POSITION) {
            case UPPER_LEFT:
                x = far;
                y = far;
                break;
            case UPPER_RIGHT:
                x = right;
                y = far;
                break;
            case LOWER_LEFT:
                x = far;
                y = bottom;
                break;
            case LOWER_RIGHT:
                x = right;
                y = bottom;
                break;
            case CENTER:
            default:
                x = centerX;
                y = centerY;
                break;
        }

        g2.setColor(PUSH_PIN);
        g2.fillOval(x, y, PUSH_PIN_DIAMETER, PUSH_PIN_DIAMETER);

        g2.setColor(PUSH_PIN_RIM);
        g2.setStroke(STROKE_PUSH_PIN_RIM);
        g2.drawOval(x, y, PUSH_PIN_DIAMETER, PUSH_PIN_DIAMETER);
    }

    /** Marks the pawn that can be captured en passant, on the same circle as its rim. */
    private void paintEnPassantRing(Graphics2D g2, int width) {
        final int diameter = width - (ChessPieceToken.RIM_INSET * 2);
        g2.setColor(EN_PASSANT_RING);
        g2.setStroke(STROKE_EN_PASSANT_RING);
        g2.drawOval(ChessPieceToken.RIM_INSET, ChessPieceToken.RIM_INSET, diameter, diameter);
    }

    /** The same circle as a piece's rim, so it covers that rim when the square is occupied. */
    private void paintXrayRing(Graphics2D g2, int width) {
        final int diameter = width - (ChessPieceToken.RIM_INSET * 2);
        g2.setColor(XRAY_RING);
        g2.setStroke(STROKE_XRAY_RING);
        g2.drawOval(ChessPieceToken.RIM_INSET, ChessPieceToken.RIM_INSET, diameter, diameter);
    }

    /**
     * A dot centered on the x-ray ring, 45 degrees up from its middle.
     *
     * @param side -1 for the upper left of the ring, 1 for the upper right
     */
    private void paintXraySideDot(Graphics2D g2, int width, int side, Color fill) {
        final int center = width / 2;
        final double radius = center - ChessPieceToken.RIM_INSET;
        final int offset = (int) Math.round(radius * Math.sqrt(0.5));
        final int x = center + (side * offset) - (XRAY_DOT_DIAMETER / 2);
        final int y = center - offset - (XRAY_DOT_DIAMETER / 2);

        g2.setColor(fill);
        g2.fillOval(x, y, XRAY_DOT_DIAMETER, XRAY_DOT_DIAMETER);

        g2.setColor(XRAY_RING);
        g2.setStroke(STROKE_XRAY_DOT);
        g2.drawOval(x, y, XRAY_DOT_DIAMETER, XRAY_DOT_DIAMETER);
    }

    /**
     * A ring around a piece that can be captured, otherwise a dot to move to.
     */
    private void paintTarget(Graphics2D g2, boolean occupied, int width) {
        if (occupied) {
            g2.setColor(TARGET_RING);
            g2.setStroke(STROKE_TARGET_RING);
            // Inset so it sits cleanly inside the square margins
            g2.drawOval(3, 3, width - 6, width - 6);
        } else {
            g2.setColor(TARGET_DOT);
            final int diameter = width / 4;
            final int offset = (width / 2) - (diameter / 2);
            g2.fillOval(offset, offset, diameter, diameter);
        }
    }

    /** Draws nothing for a zero count. */
    private void drawControlBadge(Graphics2D g2, int count, int x, int y, Color fill, Color text) {
        if (count == 0) {
            return;
        }

        g2.setColor(fill);
        g2.fillOval(x, y, BADGE_DIAMETER, BADGE_DIAMETER);

        g2.setColor(text);
        drawCount(g2, count, x, y);
    }

    /**
     * Draws a potential (x-ray) pressure badge; nothing is drawn for a zero count.
     * The rim color identifies the side.
     */
    private void drawXrayBadge(Graphics2D g2, int count, int x, int y, Color sideColor) {
        if (count == 0) {
            return;
        }

        g2.setColor(XRAY_BADGE);
        g2.fillOval(x, y, BADGE_DIAMETER, BADGE_DIAMETER);

        g2.setStroke(STROKE_XRAY_RIM);
        g2.setColor(sideColor);
        g2.drawOval(x, y, BADGE_DIAMETER, BADGE_DIAMETER);

        g2.setColor(Color.WHITE);
        drawCount(g2, count, x, y);
    }

    /** Centers the number within the badge whose top left corner is (x, y). */
    private void drawCount(Graphics2D g2, int count, int x, int y) {
        final String text = String.valueOf(count);
        final FontMetrics metrics = g2.getFontMetrics();

        final int textX = x + (BADGE_DIAMETER - metrics.stringWidth(text)) / 2;
        final int textY = y + ((BADGE_DIAMETER - metrics.getHeight()) / 2) + metrics.getAscent();

        g2.drawString(text, textX, textY);
    }

}
