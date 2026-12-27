package org.jwellman.demo.chess;

/**
 * An immutable snapshot of tactical tension across the board.
 * Optimized for lightning-fast UI rendering queries.
 */
public final class SquareControlMatrix {

    // An 8x8 grid storing the exact number of attackers
    private final int[][] whiteControlCount = new int[8][8];
    private final int[][] blackControlCount = new int[8][8];

    // Potential pressure that opens only if a pawn steps out of the way (see XrayAnalyzer)
    private final int[][] whiteLatentCount = new int[8][8];
    private final int[][] blackLatentCount = new int[8][8];

    // Squares where a piece of that side could be pinned to its king (see PinLineAnalyzer)
    private final boolean[][] whitePinLine = new boolean[8][8];
    private final boolean[][] blackPinLine = new boolean[8][8];

    /** Sentinel for "no attacker" in the minimum attacker value grids. */
    public static final int NO_ATTACKER = Integer.MAX_VALUE;

    // Value of the cheapest piece of that side that controls the square (see ChessPiece.getExchangeValue)
    private final int[][] whiteMinAttackerValue = new int[8][8];
    private final int[][] blackMinAttackerValue = new int[8][8];

    public SquareControlMatrix() {
        for (int file = 0; file < 8; file++) {
            for (int rank = 0; rank < 8; rank++) {
                whiteMinAttackerValue[file][rank] = NO_ATTACKER;
                blackMinAttackerValue[file][rank] = NO_ATTACKER;
            }
        }
    }

    // --- Package-Private Mutation Gate (Only the builder/engine writes here) ---
    void markPinLine(int file, int rank, boolean isWhite) {
        if (isWhite) {
            whitePinLine[file][rank] = true;
        } else {
            blackPinLine[file][rank] = true;
        }
    }

    void incrementLatent(int file, int rank, boolean isWhite) {
        if (isWhite) {
            whiteLatentCount[file][rank]++;
        } else {
            blackLatentCount[file][rank]++;
        }
    }

    /**
     * Counts a piece that supports the square from behind another piece on the line (see XrayAnalyzer).
     * It cannot capture first, so it does not affect the cheapest attacker value.
     */
    void incrementControl(int file, int rank, boolean isWhite) {
        if (isWhite) {
            whiteControlCount[file][rank]++;
        } else {
            blackControlCount[file][rank]++;
        }
    }

    /** Counts a direct attacker or defender and tracks the cheapest one per side. */
    void incrementControl(int file, int rank, boolean isWhite, int attackerValue) {
        if (isWhite) {
            whiteControlCount[file][rank]++;
            whiteMinAttackerValue[file][rank] = Math.min(whiteMinAttackerValue[file][rank], attackerValue);
        } else {
            blackControlCount[file][rank]++;
            blackMinAttackerValue[file][rank] = Math.min(blackMinAttackerValue[file][rank], attackerValue);
        }
    }

    // --- Public Fluent API for the UI Components ($O(1)$ Performance) ---
    public int getWhiteAttackerCount(int file, int rank) {
        return whiteControlCount[file][rank];
    }

    public int getBlackAttackerCount(int file, int rank) {
        return blackControlCount[file][rank];
    }

    /** Value of the cheapest white piece controlling the square, or {@link #NO_ATTACKER}. */
    public int getWhiteMinAttackerValue(int file, int rank) {
        return whiteMinAttackerValue[file][rank];
    }

    /** Value of the cheapest black piece controlling the square, or {@link #NO_ATTACKER}. */
    public int getBlackMinAttackerValue(int file, int rank) {
        return blackMinAttackerValue[file][rank];
    }

    public int getWhiteLatentCount(int file, int rank) {
        return whiteLatentCount[file][rank];
    }

    public int getBlackLatentCount(int file, int rank) {
        return blackLatentCount[file][rank];
    }

    public boolean isPinLine(int file, int rank, boolean isWhite) {
        return isWhite ? whitePinLine[file][rank] : blackPinLine[file][rank];
    }

    public boolean isContested(int file, int rank) {
        return whiteControlCount[file][rank] > 0 && blackControlCount[file][rank] > 0;
    }

}
