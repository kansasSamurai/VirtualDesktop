package org.jwellman.demo.chess;

import java.awt.Point;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jwellman.demo.chess.ChessMoveValidator.EvaluationContext;
import org.jwellman.demo.chess.ChessPiece.Type;

/**
 * Writes a move history as PGN (Portable Game Notation).
 *
 * <p>Moves are written in standard algebraic notation, which depends on where the
 * other pieces stood at the time, so the history is replayed from the opening
 * position on a private board. The game being played is not touched.</p>
 *
 * <p>Limits that come from the rules the application does not yet enforce:</p>
 * <ul>
 *   <li>check and checkmate marks ({@code +}, {@code #}) are not written</li>
 *   <li>a pinned piece still counts when deciding whether a move needs to name
 *       its origin</li>
 *   <li>an illegal move that was allowed on the board is written as played</li>
 * </ul>
 */
final class PgnExporter {

    private static final int MAX_LINE_LENGTH = 79;
    private static final String UNKNOWN_RESULT = "*";

    private PgnExporter() {
    }

    /**
     * @param history moves from the opening position, oldest first, White moving first
     * @param date the date to record for the game
     * @return the complete PGN text for one game
     */
    static String export(List<MoveEvent> history, Date date) {
        final StringBuilder pgn = new StringBuilder();

        // The seven tags every PGN game is expected to have, in their required order
        appendTag(pgn, "Event", "?");
        appendTag(pgn, "Site", "?");
        appendTag(pgn, "Date", new SimpleDateFormat("yyyy.MM.dd").format(date));
        appendTag(pgn, "Round", "?");
        appendTag(pgn, "White", "?");
        appendTag(pgn, "Black", "?");
        appendTag(pgn, "Result", UNKNOWN_RESULT);
        pgn.append('\n');

        appendWrapped(pgn, moveText(history));

        return pgn.toString();
    }

    private static void appendTag(StringBuilder pgn, String name, String value) {
        pgn.append('[').append(name).append(" \"").append(value).append("\"]\n");
    }

    private static List<String> moveText(List<MoveEvent> history) {
        final Map<Point, ChessPiece> board = new HashMap<>(new ChessGame().getActivePieces());
        final List<String> tokens = new ArrayList<>();

        for (int ply = 0; ply < history.size(); ply++) {
            final MoveEvent event = history.get(ply);
            if (ply % 2 == 0) {
                tokens.add(((ply / 2) + 1) + ".");
            }
            tokens.add(notation(board, event));
            apply(board, event);
        }
        tokens.add(UNKNOWN_RESULT);

        return tokens;
    }

    private static void appendWrapped(StringBuilder pgn, List<String> tokens) {
        int lineLength = 0;
        for (final String token : tokens) {
            if (lineLength > 0) {
                if (lineLength + 1 + token.length() > MAX_LINE_LENGTH) {
                    pgn.append('\n');
                    lineLength = 0;
                } else {
                    pgn.append(' ');
                    lineLength++;
                }
            }
            pgn.append(token);
            lineLength += token.length();
        }
        pgn.append('\n');
    }

    /** Standard algebraic notation for a move, given the board as it was before it. */
    private static String notation(Map<Point, ChessPiece> board, MoveEvent event) {
        if (event.getRookMoved() != null) {
            return event.getDestination().x == 6 ? "O-O" : "O-O-O";
        }

        final Point from = event.getOrigin();
        final Point to = event.getDestination();
        final ChessPiece mover = board.get(from);
        final boolean capture = event.getCapturedPiece() != null;

        final StringBuilder move = new StringBuilder();
        if (mover.isPawn()) {
            if (capture) {
                move.append(fileName(from));
            }
        } else {
            move.append(mover.getGlyph());
            move.append(originHint(board, from, to));
        }
        if (capture) {
            move.append('x');
        }
        move.append(fileName(to)).append(rankName(to));
        if (event.getPromotedPiece() != null) {
            move.append('=').append(event.getPromotedPiece().getGlyph());
        }

        return move.toString();
    }

    /**
     * What is needed to tell the moving piece apart from others of its kind that
     * could also have reached the destination: nothing, its file, its rank or both.
     */
    private static String originHint(Map<Point, ChessPiece> board, Point from, Point to) {
        final ChessPiece mover = board.get(from);
        boolean ambiguous = false;
        boolean sharesFile = false;
        boolean sharesRank = false;

        for (final Map.Entry<Point, ChessPiece> entry : board.entrySet()) {
            final Point other = entry.getKey();
            final ChessPiece piece = entry.getValue();
            if (other.equals(from)
                    || piece.getType() != mover.getType()
                    || piece.isWhite() != mover.isWhite()
                    || !canReach(board, other, to)) {
                continue;
            }
            ambiguous = true;
            sharesFile |= other.x == from.x;
            sharesRank |= other.y == from.y;
        }

        if (!ambiguous) {
            return "";
        }
        if (!sharesFile) {
            return String.valueOf(fileName(from));
        }
        if (!sharesRank) {
            return String.valueOf(rankName(from));
        }
        return "" + fileName(from) + rankName(from);
    }

    /** Geometry only, and not for pawns or kings, which never need an origin hint. */
    private static boolean canReach(Map<Point, ChessPiece> board, Point from, Point to) {
        final ChessPiece piece = board.get(from);
        if (piece.getType() == Type.PAWN || piece.getType() == Type.KING) {
            return false;
        }

        final int maxSteps = piece.getStepCount(EvaluationContext.MOVEMENT);
        for (final Point vector : piece.getMovementVectors(EvaluationContext.MOVEMENT)) {
            final Point square = new Point(from);
            for (int step = 0; step < maxSteps; step++) {
                square.translate(vector.x, vector.y);
                if (square.equals(to)) {
                    return true;
                }
                if (square.x < 0 || square.x > 7 || square.y < 0 || square.y > 7 || board.containsKey(square)) {
                    break;
                }
            }
        }
        return false;
    }

    private static void apply(Map<Point, ChessPiece> board, MoveEvent event) {
        final Point to = event.getDestination();
        final ChessPiece mover = board.remove(event.getOrigin());

        if (event.getRookMoved() != null) {
            final ChessPiece rook = board.remove(event.getRookOrigin());
            board.put(event.getRookDestination(), rook);
        }

        // A pawn capture onto an empty square is en passant: the victim is beside the origin
        if (mover.isPawn() && event.getCapturedPiece() != null && !board.containsKey(to)) {
            board.remove(new Point(to.x, event.getOrigin().y));
        }

        if (event.getPromotedPiece() != null) {
            board.put(to, new ChessPiece(event.getPromotedPiece().getType(), mover.isWhite(), to));
        } else {
            board.put(to, mover);
        }
    }

    private static char fileName(Point square) {
        return (char) ('a' + square.x);
    }

    private static char rankName(Point square) {
        return (char) ('1' + square.y);
    }

}
