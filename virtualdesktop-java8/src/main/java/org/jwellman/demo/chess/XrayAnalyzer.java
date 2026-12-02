package org.jwellman.demo.chess;

import java.awt.Point;

/**
 * Adds the "x-ray" contribution of one sliding piece (rook, bishop or queen) to a
 * {@link SquareControlMatrix}. Direct control is not handled here; this only adds
 * what lies behind the first piece on each line. Lines never pass through enemy
 * pieces.
 *
 * <p><b>Support</b> counts as control, because the rear piece joins an exchange on
 * the square:</p>
 * <ul>
 *   <li>behind a rook or queen on a rank or file, and behind a bishop or queen on a
 *       diagonal, for as far as the line stays open</li>
 *   <li>behind a pawn on its capture diagonal, for the one square the pawn attacks</li>
 * </ul>
 *
 * <p><b>Latent</b> pressure is counted separately: squares along a line that would
 * open if a pawn in the way moved off it, up to and including the first piece of
 * either color. The pawn may face either way along the line.</p>
 * <ul>
 *   <li>on a diagonal or a rank the pawn leaves the line by stepping forward, so a
 *       pawn that cannot step forward adds none</li>
 *   <li>on a file the pawn leaves the line only by capturing, so it adds none
 *       unless it has a capture available now (en passant is not considered)</li>
 * </ul>
 *
 * <p>A knight in the way adds latent pressure on the squares beyond it, up to and
 * including the first piece, provided it has a move available. Every knight move
 * leaves the line, so direction does not matter. A knight does not attack along the
 * line, so it adds no control.</p>
 *
 * <p>The supported pawn capture square can be marked latent as well; see
 * {@code MARK_PAWN_CAPTURE_SQUARE}.</p>
 */
final class XrayAnalyzer {

    /**
     * Whether the square a pawn attacks, when supported from behind, is also
     * marked as latent so that it gets the x-ray indicator. It counts as control
     * either way.
     */
    private static final boolean MARK_PAWN_CAPTURE_SQUARE = true;

    /** Whether to look along a rank, past a pawn that can step off it. */
    private static final boolean XRAY_RANKS = true;

    /** Whether to look along a file, past a pawn that can capture off it. */
    private static final boolean XRAY_FILES = true;

    /** Whether to look past a knight, which opens the line with any move it can make. */
    private static final boolean XRAY_KNIGHTS = true;

    private final ChessGame game;
    private final SquareControlMatrix matrix;

    XrayAnalyzer(ChessGame game, SquareControlMatrix matrix) {
        this.game = game;
        this.matrix = matrix;
    }

    /**
     * @param piece any piece; those that do not slide contribute nothing
     */
    void analyze(ChessPiece piece) {
        if (piece.isStepLimited()) {
            return;
        }

        final Point start = piece.getPosition();
        for (final Point vector : piece.getMovementVectors(ChessMoveValidator.EvaluationContext.CONTROL)) {
            analyzeLine(piece, start, vector);
        }
    }

    private void analyzeLine(ChessPiece piece, Point start, Point vector) {
        final Point square = new Point(start);
        boolean behindBattery = false;

        while (true) {
            square.translate(vector.x, vector.y);
            if (!isOnBoard(square)) {
                return;
            }

            // Squares up to the first piece in the way are direct control, already counted
            if (behindBattery) {
                matrix.incrementControl(square.x, square.y, piece.isWhite());
            }

            final ChessPiece occupant = game.getPieceAt(square);
            if (occupant == null) {
                continue;
            }
            if (occupant.isWhite() != piece.isWhite()) {
                return;
            }
            if (slidesAlong(occupant, vector)) {
                behindBattery = true;
                continue;
            }
            if (occupant.isPawn()) {
                if (isFile(vector)) {
                    if (XRAY_FILES && canCapture(occupant, square)) {
                        markLatent(square, vector, occupant.isWhite());
                    }
                } else if (isDiagonal(vector) || XRAY_RANKS) {
                    analyzeBehindPawn(occupant, square, vector);
                }
            } else if (XRAY_KNIGHTS && occupant.getType() == ChessPiece.Type.KNIGHT && canLeave(occupant)) {
                // Every knight move leaves the line, so any available move opens it
                markLatent(square, vector, occupant.isWhite());
            }
            return;
        }
    }

    private void analyzeBehindPawn(ChessPiece pawn, Point pawnSquare, Point vector) {
        final int forward = pawn.isWhite() ? 1 : -1;
        final boolean pawnAttacksAlongLine = vector.y == forward;

        final Point square = new Point(pawnSquare.x + vector.x, pawnSquare.y + vector.y);
        if (!isOnBoard(square)) {
            return;
        }

        if (pawnAttacksAlongLine) {
            matrix.incrementControl(square.x, square.y, pawn.isWhite());
            // Before the blocked-pawn check: this support does not need the pawn to move
            if (MARK_PAWN_CAPTURE_SQUARE) {
                matrix.incrementLatent(square.x, square.y, pawn.isWhite());
            }
        }

        final Point ahead = new Point(pawnSquare.x, pawnSquare.y + forward);
        if (!isOnBoard(ahead) || game.getPieceAt(ahead) != null) {
            return; // blocked pawn
        }

        if (pawnAttacksAlongLine) {
            // The attack square is counted above; latent pressure starts past it
            if (game.getPieceAt(square) != null) {
                return;
            }
            square.translate(vector.x, vector.y);
        }

        markLatentFrom(square, vector, pawn.isWhite());
    }

    /** Marks the line beyond a square, not including that square. */
    private void markLatent(Point after, Point vector, boolean isWhite) {
        markLatentFrom(new Point(after.x + vector.x, after.y + vector.y), vector, isWhite);
    }

    /** Marks squares from the given one up to and including the first piece. */
    private void markLatentFrom(Point first, Point vector, boolean isWhite) {
        final Point square = new Point(first);
        while (isOnBoard(square)) {
            matrix.incrementLatent(square.x, square.y, isWhite);
            if (game.getPieceAt(square) != null) {
                return;
            }
            square.translate(vector.x, vector.y);
        }
    }

    /** Whether an enemy piece stands diagonally ahead of the pawn. */
    private boolean canCapture(ChessPiece pawn, Point pawnSquare) {
        final int forward = pawn.isWhite() ? 1 : -1;
        for (int side = -1; side <= 1; side += 2) {
            final Point target = new Point(pawnSquare.x + side, pawnSquare.y + forward);
            if (!isOnBoard(target)) {
                continue;
            }
            final ChessPiece victim = game.getPieceAt(target);
            if (victim != null && victim.isWhite() != pawn.isWhite()) {
                return true;
            }
        }
        return false;
    }

    /** Whether the knight has a destination that is on the board and not held by a friendly piece. */
    private boolean canLeave(ChessPiece knight) {
        final Point start = knight.getPosition();
        for (final Point leap : ChessMoveVectors.KNIGHT_LEAPS) {
            final Point target = new Point(start.x + leap.x, start.y + leap.y);
            if (!isOnBoard(target)) {
                continue;
            }
            final ChessPiece occupant = game.getPieceAt(target);
            if (occupant == null || occupant.isWhite() != knight.isWhite()) {
                return true;
            }
        }
        return false;
    }

    private static boolean slidesAlong(ChessPiece piece, Point vector) {
        switch (piece.getType()) {
            case QUEEN:
                return true;
            case ROOK:
                return !isDiagonal(vector);
            case BISHOP:
                return isDiagonal(vector);
            default:
                return false;
        }
    }

    private static boolean isDiagonal(Point vector) {
        return vector.x != 0 && vector.y != 0;
    }

    private static boolean isFile(Point vector) {
        return vector.x == 0;
    }

    private static boolean isOnBoard(Point square) {
        return square.x >= 0 && square.x < 8 && square.y >= 0 && square.y < 8;
    }

}
