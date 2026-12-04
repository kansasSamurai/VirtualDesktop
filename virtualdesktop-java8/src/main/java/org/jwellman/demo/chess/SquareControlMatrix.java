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

    void incrementControl(int file, int rank, boolean isWhite) {
        if (isWhite) {
            whiteControlCount[file][rank]++;
        } else {
            blackControlCount[file][rank]++;
        }
    }

    // --- Public Fluent API for the UI Components ($O(1)$ Performance) ---
    public int getWhiteAttackerCount(int file, int rank) {
        return whiteControlCount[file][rank];
    }

    public int getBlackAttackerCount(int file, int rank) {
        return blackControlCount[file][rank];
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
