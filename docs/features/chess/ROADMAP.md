# Chess simulator: roadmap

Code: `virtualdesktop-java8/src/main/java/org/jwellman/demo/chess/`
Working notes: `.cursor/skills/chess-poc/`

## Summary

| Priority | Item | Status |
|---|---|---|
| 1 | [En passant](#1-en-passant-done) | Done |
| 2 | [Castling legality](#2-castling-legality-partly-done) | Partly done |
| 3 | [Check and checkmate](#3-check-and-checkmate) | Not started |
| Later | [PGN import](#pgn) | Not started |

PGN export is done. Until the rules below are in place, an exported game that contains an illegal
move may be rejected by other tools.

## 1. En passant (done)

The capture is offered, made, undone and exported. The pawn that can be taken gets a dashed cyan ring.

- Remaining: `XrayAnalyzer.canCapture` ignores en passant when deciding whether a file can open.
- Not planned: warning before a pawn advances that it could be taken en passant.

## 2. Castling legality (partly done)

Done, in `ChessGame.isCastlingAvailable`, which `submitCastle` and the castle buttons both use:

- King and rook have not moved. Undo restores that for any piece, not only pawns.
- The squares between them are empty, so a castle no longer overwrites a piece.
- A castle button is disabled unless it is that side's turn and the castle is available.

Remaining, and it waits on check detection (item 3):

- The king is not in check, and does not cross or land on an attacked square. The attack counts in
  `SquareControlMatrix` include x-ray support and honor the "Ignore King" settings, so they cannot
  be used for this unchanged.

## Board consistency check

`BoardAudit` compares the game with the board after every move, castle, undo and restart: the piece
count (board plus captured is 32), each piece against its token, and tokens with no piece behind them.
A failure goes to the console with the move list, and a dialog appears once per game.

## 3. Check and checkmate

`ChessMoveValidator.moveIsLegal`, `exposesKingToCheck` and `isKingInCheck` are placeholders.

- Reject moves that leave the mover's own king in check, including moves by pinned pieces.
- Show check, checkmate and stalemate.
- PGN export: add `+` and `#`, set the result, and ignore pinned pieces when deciding whether a
  move must name its origin square.

## PGN

- Import a game.
- Let the player fill in the event, player names and result, which export as unknown today.
