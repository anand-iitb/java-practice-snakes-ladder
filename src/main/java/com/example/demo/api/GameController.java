package com.example.demo.api;

import com.example.demo.SnakeLadderService;
import com.example.demo.api.dto.GameStateResponse;
import com.example.demo.api.dto.NewGameRequest;
import com.example.demo.api.dto.RollResponse;
import com.example.demo.generator.BoardDataGenerator;
import com.example.demo.models.Board;
import com.example.demo.models.Player;
import com.example.demo.models.TurnResult;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

 
@RestController
@RequestMapping("/api/game")
@CrossOrigin(origins = "*")
public class GameController {

    private final GameSessionManager sessionManager;
    private final SnakeLadderService gameService;

    public GameController(GameSessionManager sessionManager) {
        this.sessionManager = sessionManager;
        this.gameService = new SnakeLadderService();
    }

     
    @PostMapping("/new")
    public ResponseEntity<GameStateResponse> createGame(@RequestBody(required = false) NewGameRequest request) {
        if (request == null) {
            request = new NewGameRequest();
        }

         
        Board board = BoardDataGenerator.generateBoard(request.getBoardSize(), request.getBoardSize());
        List<Player> players = BoardDataGenerator.generatePlayers(request.getPlayerCount());

         
        GameSession session = new GameSession(board, players, request.isUseTwoDice());
        sessionManager.createSession(session);

        return ResponseEntity.ok(buildGameState(session));
    }

     
    @GetMapping("/{id}")
    public ResponseEntity<GameStateResponse> getGameState(@PathVariable String id) {
        GameSession session = sessionManager.getSession(id);
        if (session == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(buildGameState(session));
    }

     
    @PostMapping("/{id}/roll")
    public ResponseEntity<RollResponse> rollDice(@PathVariable String id) {
        GameSession session = sessionManager.getSession(id);
        if (session == null) {
            return ResponseEntity.notFound().build();
        }

        if (session.isGameOver()) {
            return ResponseEntity.badRequest().body(
                    RollResponse.builder()
                            .message("Game is already over")
                            .gameOver(true)
                            .build());
        }

        Player currentPlayer = session.getCurrentPlayer();
        int playerIndex = session.getCurrentPlayerIndex();
        int startPosition = currentPlayer.getPosition();

         
        if (startPosition >= session.getBoard().lastPos()) {
            session.advanceToNextPlayer();
            return rollDice(id);  
        }

         
        int dice1 = gameService.rollDice();
        int dice2 = session.isUseTwoDice() ? gameService.rollDice() : 0;
        int totalRoll = dice1 + (session.isUseTwoDice() ? dice2 : 0);

        session.setLastDice1(dice1);
        session.setLastDice2(dice2);

         
        boolean bonusRoll = (!session.isUseTwoDice() && dice1 == 6) ||
                (session.isUseTwoDice() && dice1 == 6 && dice2 == 6);

         
        TurnResult result = gameService.playTurnWithDice(
                session.getBoard(), currentPlayer, totalRoll, session.isUseTwoDice());

         
        String message;
        if (session.isUseTwoDice()) {
            message = String.format("%s rolled %d + %d = %d", currentPlayer.getName(), dice1, dice2, totalRoll);
        } else {
            message = String.format("%s rolled %d", currentPlayer.getName(), dice1);
        }

        if (result.path().isEmpty() && !result.won()) {
            int remaining = session.getBoard().lastPos() - currentPlayer.getPosition();
            message += String.format(" - Too high! Need exactly %d", remaining);
        }

        if (result.won()) {
            session.addToFinishOrder(playerIndex);
            message += " - 🎉 WINNER!";
        } else if (bonusRoll) {
            message += " - 🎉 Bonus Roll!";
        }

         
         
        boolean playerAlreadyWon = startPosition >= session.getBoard().lastPos();
        if ((!bonusRoll || result.won()) && !playerAlreadyWon) {
            currentPlayer.incrementTurns();
        }

         
        if (!bonusRoll || result.won()) {
            session.advanceToNextPlayer();
        }

         
        boolean allFinished = session.getPlayers().stream()
                .allMatch(p -> p.getPosition() >= session.getBoard().lastPos());
        if (allFinished) {
            session.setGameOver(true);
        }

        return ResponseEntity.ok(RollResponse.builder()
                .dice1(dice1)
                .dice2(dice2)
                .totalRoll(totalRoll)
                .playerName(currentPlayer.getName())
                .playerIndex(playerIndex)
                .startPosition(startPosition)
                .endPosition(currentPlayer.getPosition())
                .path(result.path())
                .won(result.won())
                .bonusRoll(bonusRoll)
                .gameOver(session.isGameOver())
                .currentPlayerIndex(session.getCurrentPlayerIndex())
                .message(message)
                .build());
    }

     
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGame(@PathVariable String id) {
        sessionManager.removeSession(id);
        return ResponseEntity.ok().build();
    }

    private GameStateResponse buildGameState(GameSession session) {
        Board board = session.getBoard();

        List<GameStateResponse.PlayerState> playerStates = session.getPlayers().stream()
                .map(p -> {
                    int idx = session.getPlayers().indexOf(p);
                    return GameStateResponse.PlayerState.builder()
                            .index(idx)
                            .name(p.getName())
                            .position(p.getPosition())
                            .rank(session.getPlayerRank(idx))
                            .turns(p.getTurns())
                            .build();
                })
                .collect(Collectors.toList());

        List<GameStateResponse.SnakeState> snakeStates = board.snakes().stream()
                .map(s -> GameStateResponse.SnakeState.builder()
                        .start(s.getStart())
                        .end(s.getEnd())
                        .build())
                .collect(Collectors.toList());

        List<GameStateResponse.LadderState> ladderStates = board.ladders().stream()
                .map(l -> GameStateResponse.LadderState.builder()
                        .start(l.getStart())
                        .end(l.getEnd())
                        .build())
                .collect(Collectors.toList());

        return GameStateResponse.builder()
                .gameId(session.getId())
                .rows(board.row())
                .cols(board.col())
                .lastPos(board.lastPos())
                .players(playerStates)
                .snakes(snakeStates)
                .ladders(ladderStates)
                .currentPlayerIndex(session.getCurrentPlayerIndex())
                .finishOrder(session.getFinishOrder())
                .useTwoDice(session.isUseTwoDice())
                .lastDice1(session.getLastDice1())
                .lastDice2(session.getLastDice2())
                .gameOver(session.isGameOver())
                .build();
    }
}
