package org.jwellman.demo.chess;

import java.awt.Point;

/**
 * Flags the squares of a {@link SquareControlMatrix} on the open lines out from a
 * king: where a piece of its side is, or would be, exposed to a pin, and where an
 * enemy sliding piece would give check.
 *
 * <p>This is pure geometry, meant to prompt the player to evaluate the square. It
 * does not say that a pin or check exists: the enemy's pieces are not
 * consulted.</p>
 *
 * <p>Each of the eight lines is walked outward from the king up to and including
 * the first piece. Every empty square is flagged, including the one at the edge of
 * the board. The first piece is flagged if it is on the king's side and has a
 * square beyond it, without which there is nowhere for a pinning piece to
 * stand.</p>
 */
final class PinLineAnalyzer {

    private static final Point[] LINES = {
        new Point(0, 1), new Point(1, 1), new Point(1, 0), new Point(1, -1),
        new Point(0, -1), new Point(-1, -1), new Point(-1, 0), new Point(-1, 1)
    };

    private final ChessGame game;
    private final SquareControlMatrix matrix;

    PinLineAnalyzer(ChessGame game, SquareControlMatrix matrix) {
        this.game = game;
        this.matrix = matrix;
    }

    /**
     * @param white the side whose king the lines start from
     */
    void analyze(boolean white) {
        final ChessPiece king = game.getKing(white);

        // Move legality is not enforced yet, so a king can have been captured
        if (king == null || game.getPieceAt(king.getPosition()) != king) {
            return;
        }

        for (final Point vector : LINES) {
            analyzeLine(king, vector);
        }
    }

    private void analyzeLine(ChessPiece king, Point vector) {
        final Point square = new Point(king.getPosition());
        square.translate(vector.x, vector.y);

        while (isOnBoard(square)) {
            final ChessPiece occupant = game.getPieceAt(square);
            if (occupant == null) {
                matrix.markPinLine(square.x, square.y, king.isWhite());
                square.translate(vector.x, vector.y);
                continue;
            }
            // A piece with nothing beyond it cannot be pinned
            final Point beyond = new Point(square.x + vector.x, square.y + vector.y);
            if (occupant.isWhite() == king.isWhite() && isOnBoard(beyond)) {
                matrix.markPinLine(square.x, square.y, king.isWhite());
            }
            return;
        }
    }

    private static boolean isOnBoard(Point square) {
        return square.x >= 0 && square.x < 8 && square.y >= 0 && square.y < 8;
    }

}
