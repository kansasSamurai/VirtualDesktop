package org.jwellman.demo.chess;

import java.awt.Component;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.JLayeredPane;

import org.jwellman.demo.chess.ChessUiEngine.ChessBoardLayout;

/**
 * A consistency check between the game and the board that draws it.
 *
 * <p>The game keeps every piece in a map and the board keeps a token for each one,
 * and nothing but care keeps the two in step. When they drift apart a piece can
 * appear to vanish, or a token can linger on a square after its piece has gone. The
 * check is meant to run after every change to the position, so that a fault is
 * reported at the move that caused it and not several moves later.</p>
 *
 * <p>It only reads; it never repairs anything.</p>
 */
final class BoardAudit {

    /** Every game has this many pieces, because a promotion swaps a pawn for another piece. */
    private static final int PIECES_IN_PLAY_OR_CAPTURED = 32;

    private BoardAudit() {
    }

    /**
     * @param game the game, which is the authority on where the pieces are
     * @param board the pane holding the piece tokens
     * @param layout the layout of that pane, which remembers where each token belongs
     * @param tokens the token of each piece
     * @return a description of each disagreement found, empty if there is none
     */
    static List<String> check(ChessGame game, JLayeredPane board, ChessBoardLayout layout,
            Map<ChessPiece, ChessPieceToken> tokens) {
        final List<String> problems = new ArrayList<>();

        final Map<Point, ChessPiece> active = game.getActivePieces();
        final int captured = game.getCapturedPieces(true).size() + game.getCapturedPieces(false).size();
        if (active.size() + captured != PIECES_IN_PLAY_OR_CAPTURED) {
            problems.add(active.size() + " pieces on the board plus " + captured + " captured is "
                    + (active.size() + captured) + ", not " + PIECES_IN_PLAY_OR_CAPTURED);
        }

        for (final Map.Entry<Point, ChessPiece> entry : active.entrySet()) {
            checkPiece(problems, board, layout, tokens, entry.getKey(), entry.getValue());
        }

        // A token whose piece is not where the token claims is a ghost: it is drawn, but
        // nothing in the game answers for it
        for (final Component component : board.getComponents()) {
            if (!(component instanceof ChessPieceToken)) {
                continue;
            }
            final ChessPiece piece = ((ChessPieceToken) component).getPiece();
            final Point at = piece.getPosition();
            if (game.getPieceAt(at) != piece) {
                problems.add("a token for the " + describe(piece) + " is drawn at " + name(layout.getCoordinate(component))
                        + " but the game has no such piece on " + name(at));
            }
        }

        return problems;
    }

    private static void checkPiece(List<String> problems, JLayeredPane board, ChessBoardLayout layout,
            Map<ChessPiece, ChessPieceToken> tokens, Point square, ChessPiece piece) {
        final String who = describe(piece) + " on " + name(square);

        final Point believed = piece.getPosition();
        if (!square.equals(believed)) {
            problems.add("the " + who + " believes it is on " + name(believed));
        }

        final ChessPieceToken token = tokens.get(piece);
        if (token == null) {
            problems.add("the " + who + " has no token");
            return;
        }
        if (token.getParent() != board) {
            problems.add("the " + who + " has a token that is not on the board");
            return;
        }

        final Point drawnAt = layout.getCoordinate(token);
        if (!square.equals(drawnAt)) {
            problems.add("the " + who + " is drawn on " + name(drawnAt));
        }
        if (board.getLayer(token) != ChessUiEngine.LAYER_CHESS_PIECES.intValue()) {
            problems.add("the token of the " + who + " is in layer " + board.getLayer(token)
                    + ", so it may be hidden or stuck mid-drag");
        }
    }

    private static String describe(ChessPiece piece) {
        return (piece.isWhite() ? "white " : "black ") + piece.getType().name().toLowerCase();
    }

    private static String name(Point square) {
        if (square == null) {
            return "no square";
        }
        return "" + (char) ('a' + square.x) + (char) ('1' + square.y);
    }

}
