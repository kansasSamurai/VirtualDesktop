package org.jwellman.demo.chess;

import javax.swing.JCheckBox;

public class Options {

    // Chooser - programmatic access to user interface objects 

    public class Chooser {
        public final JCheckBox FLIP_BOARD = new JCheckBox("Flip Board");
        public final JCheckBox SHOW_CONTROL_BADGES = new JCheckBox("Show Control Badges");
        public final JCheckBox SHOW_SQUARE_STRENGTH = new JCheckBox("Show Square Strength");
        // Per-side options have no text: the settings grid supplies the row and column labels
        public final JCheckBox SHOW_WHITE_XRAY_BADGES = new JCheckBox();
        public final JCheckBox SHOW_BLACK_XRAY_BADGES = new JCheckBox();
        public final JCheckBox SHOW_WHITE_PIN_SQUARES = new JCheckBox();
        public final JCheckBox SHOW_BLACK_PIN_SQUARES = new JCheckBox();
        public final JCheckBox IGNORE_WHITE_KING = new JCheckBox();
        public final JCheckBox IGNORE_BLACK_KING = new JCheckBox();
        public final JCheckBox AUTO_MARK_KING_SQUARES = new JCheckBox("Auto-Mark King Squares");
        public final JCheckBox SHOW_FAVORABLE_TRADES = new JCheckBox("Highlight Favorable Trades");
    }

    // ================================================================

    public Chooser Chooser = new Chooser();

    public Options() {
        // Any boolean defaults to true must be set here
        Chooser.SHOW_CONTROL_BADGES.setSelected(true);
        Chooser.SHOW_SQUARE_STRENGTH.setSelected(true);
        Chooser.SHOW_WHITE_XRAY_BADGES.setSelected(true);
        Chooser.SHOW_BLACK_XRAY_BADGES.setSelected(true);
        Chooser.AUTO_MARK_KING_SQUARES.setSelected(true);
        Chooser.SHOW_FAVORABLE_TRADES.setSelected(true);
        Chooser.SHOW_WHITE_PIN_SQUARES.setSelected(true);
        Chooser.SHOW_BLACK_PIN_SQUARES.setSelected(true);
    }

    public boolean showWhitePinSquares() {
        return Chooser.SHOW_WHITE_PIN_SQUARES.isSelected();
    }

    public boolean showBlackPinSquares() {
        return Chooser.SHOW_BLACK_PIN_SQUARES.isSelected();
    }

    /** Whether the squares around a king are colored by availability (only for a king being ignored). */
    public boolean autoMarkKingSquares() {
        return Chooser.AUTO_MARK_KING_SQUARES.isSelected();
    }

    /** Whether a piece that a cheaper enemy piece can capture is highlighted (a favorable trade for the attacker). */
    public boolean showFavorableTrades() {
        return Chooser.SHOW_FAVORABLE_TRADES.isSelected();
    }

    /** True if the king of the given side is excluded from the control counts. */
    public boolean ignoreKing(boolean white) {
        return white ? ignoreWhiteKing() : ignoreBlackKing();
    }

    public boolean showWhiteXrayBadges() {
        return Chooser.SHOW_WHITE_XRAY_BADGES.isSelected();
    }

    public boolean showBlackXrayBadges() {
        return Chooser.SHOW_BLACK_XRAY_BADGES.isSelected();
    }

    public boolean showSquareStrength() {
        return Chooser.SHOW_SQUARE_STRENGTH.isSelected();
    }

    public boolean isFlipped() {
        return Chooser.FLIP_BOARD.isSelected();
    }

    public boolean showControlBadges() {
        return Chooser.SHOW_CONTROL_BADGES.isSelected();
    }

    public boolean ignoreWhiteKing() {
        return Chooser.IGNORE_WHITE_KING.isSelected();
    }

    public boolean ignoreBlackKing() {
        return Chooser.IGNORE_BLACK_KING.isSelected();
    }

}
