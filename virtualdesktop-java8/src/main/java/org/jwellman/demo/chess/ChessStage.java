package org.jwellman.demo.chess;

import java.awt.Dimension;

import javax.swing.JComponent;

import org.katacode.appstage.PanelApplicationStage;

/**
 * The application stage that hosts a chess game, both as a desktop tool and
 * standalone.
 *
 * <p>Unlike a plain stage, which has no useful preferred size, this one reports
 * the preferred size of the game so that a host can simply pack around it.</p>
 */
@SuppressWarnings("serial")
public class ChessStage extends PanelApplicationStage {

    private static final String MAIN_CARD = "main";

    private final JComponent gameView;

    /**
     * @param engine the game to show; a game can be shown by only one stage
     */
    public ChessStage(ChessUiEngine engine) {
        super();
        this.gameView = engine.getView();
        addCard(MAIN_CARD, gameView);
        showCard(MAIN_CARD);
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        return gameView.getPreferredSize();
    }

}
