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
 * <p><b>Latent</b> pressure is counted separately: squares along a diagonal that
 * would open if a pawn in the way stepped forward, up to and including the first
 * piece of either color. A pawn that cannot step forward adds none. The pawn may
 * face either way along the diagonal.</p>
 */
final class XrayAnalyzer {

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
            if (occupant.isPawn() && isDiagonal(vector)) {
                analyzeBehindPawn(occupant, square, vector);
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

        while (isOnBoard(square)) {
            matrix.incrementLatent(square.x, square.y, pawn.isWhite());
            if (game.getPieceAt(square) != null) {
                return;
            }
            square.translate(vector.x, vector.y);
        }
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

    private static boolean isOnBoard(Point square) {
        return square.x >= 0 && square.x < 8 && square.y >= 0 && square.y < 8;
    }

}
