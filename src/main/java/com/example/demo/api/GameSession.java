package com.example.demo.api;

import com.example.demo.models.Board;
import com.example.demo.models.Player;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

 
@Data
public class GameSession {
    private final String id;
    private Board board;
    private List<Player> players;
    private int currentPlayerIndex;
    private List<Integer> finishOrder;
    private boolean useTwoDice;
    private int lastDice1;
    private int lastDice2;
    private boolean gameOver;

    public GameSession(Board board, List<Player> players, boolean useTwoDice) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.board = board;
        this.players = new ArrayList<>(players);
        this.currentPlayerIndex = 0;
        this.finishOrder = new ArrayList<>();
        this.useTwoDice = useTwoDice;
        this.lastDice1 = 0;
        this.lastDice2 = 0;
        this.gameOver = false;
    }

    public Player getCurrentPlayer() {
        return players.get(currentPlayerIndex);
    }

public void advanceToNextPlayer() {
         
        int startIndex = currentPlayerIndex;
        do {
            currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
            if (players.get(currentPlayerIndex).getPosition() < board.lastPos()) {
                return;
            }
        } while (currentPlayerIndex != startIndex);
        
         
        gameOver = true;
    }

    public void addToFinishOrder(int playerIndex) {
        if (!finishOrder.contains(playerIndex)) {
            finishOrder.add(playerIndex);
        }
    }

    public int getPlayerRank(int playerIndex) {
        return finishOrder.indexOf(playerIndex);
    }
}
