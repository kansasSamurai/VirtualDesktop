# Chess simulator: roadmap

Code: `virtualdesktop-java8/src/main/java/org/jwellman/demo/chess/`
Working notes: `.cursor/skills/chess-poc/`

## Summary

| Priority | Item | Status |
|---|---|---|
| 1 | [En passant](#1-en-passant) | Not started |
| 2 | [Castling legality](#2-castling-legality) | Not started |
| 3 | [Check and checkmate](#3-check-and-checkmate) | Not started |
| Later | [PGN import](#pgn) | Not started |

PGN export is done. Until the rules below are in place, an exported game that contains an illegal
move may be rejected by other tools.

## 1. En passant

Played by hand today, because the application never offers the capture.

- `ChessGame.enPassantVulnerableSquare` exists but nothing sets it after a two-square pawn move.
- `submitMove` does not remove the captured pawn, which is not on the destination square.
- `MoveEvent` carries the previous en passant square, but the moves do not pass one in.
- `ChessGame.restoreCapturedPiece` puts a captured piece back on the destination square, which is
  wrong for en passant, so undo needs the captured pawn's own square.
- `XrayAnalyzer.canCapture` ignores en passant when deciding whether a file can open.
- PGN export needs no change if the move records the captured pawn.

## 2. Castling legality

Supports the castling buttons, which today accept a castle in almost any position.
`ChessGame.submitCastle` only checks that the king and rook are on the board.

- King and rook have not moved.
- The squares between them are empty. Today a piece on a castling destination is overwritten.
- The king is not in check, and does not cross or land on an attacked square. The attack counts in
  `SquareControlMatrix` include x-ray support and honor the "Ignore King" settings, so they cannot
  be used for this unchanged.
- Consider disabling a button when its castle is not available.

## 3. Check and checkmate

`ChessMoveValidator.moveIsLegal`, `exposesKingToCheck` and `isKingInCheck` are placeholders.

- Reject moves that leave the mover's own king in check, including moves by pinned pieces.
- Show check, checkmate and stalemate.
- PGN export: add `+` and `#`, set the result, and ignore pinned pieces when deciding whether a
  move must name its origin square.

## PGN

- Import a game.
- Let the player fill in the event, player names and result, which export as unknown today.
