package org.jwellman.virtualdesktop.vapps;

import org.jwellman.demo.chess.ChessStage;
import org.jwellman.demo.chess.ChessUiEngine;

/**
 * VApp that hosts the chess simulator/evaluator inside a VirtualDesktop internal
 * frame. The frame is packed to the preferred size of the game's stage.
 */
public class SpecChess extends VirtualAppSpec {

    public SpecChess() {
        super();
        this.setTitle("Chess");
        this.setContent(new ChessStage(new ChessUiEngine()));
    }

}
