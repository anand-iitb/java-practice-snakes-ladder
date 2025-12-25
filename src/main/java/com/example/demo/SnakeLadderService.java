package com.example.demo;

import com.example.demo.models.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class SnakeLadderService {
    private final Dice dice = new Dice(6);

     
    public int rollDice() {
        return dice.roll();
    }

    public void playGame(Board board, List<Player> players) {
        System.out.println("\n=== Starting Snake and Ladder Game ===");
        System.out.println("Board size: " + board.lastPos() + " positions");
        System.out.println("Number of players: " + players.size());

        System.out.println("Snakes positions: " + board.snakes().stream()
                .map(snake -> snake.getStart() + " -> " + snake.getEnd()).collect(Collectors.joining(", ")));
        System.out.println("Ladders positions: " + board.ladders().stream()
                .map(ladder -> ladder.getStart() + " -> " + ladder.getEnd()).collect(Collectors.joining(", ")));

        boolean gameOver = false;
        int turn = 0;

        while (!gameOver) {
            Player currentPlayer = players.get(turn % players.size());

             
            if (currentPlayer.getPosition() == board.lastPos()) {
                turn++;
                continue;
            }

            System.out.println("\n" + currentPlayer.getName() + "'s turn:");
            checkAndMove(board, currentPlayer);

             
            if (currentPlayer.getPosition() == board.lastPos()) {
                System.out.println("\n " + currentPlayer.getName() + " has won the game! ");
                gameOver = true;
            }

             
            System.out.println("\nCurrent positions:" + players.stream()
                    .map(p -> p.getName() + ": " + p.getPosition()
                            + (p.getPosition() == board.lastPos() ? " (Winner!)" : ""))
                    .collect(Collectors.joining(", ")));

            turn++;

             
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void checkAndMove(Board board, Player player) {
        if (player.getPosition() > board.lastPos()) {
            throw new IllegalArgumentException(
                    "Player " + player.getName() + " has an invalid position: " + player.getPosition());
        }

        if (player.getPosition() == board.lastPos()) {
            System.out.println("Player " + player.getName() + " has already won!");
            return;
        }

        int diceRoll = dice.roll();
        System.out.println(player.getName() + " rolled a " + diceRoll);

        int nextPos = player.getPosition() + diceRoll;

        if (nextPos > board.lastPos()) {
            System.out.println(
                    "Bad luck! " + player.getName() + " rolled too high and stays at position " + player.getPosition());
            return;
        }

        System.out.println(player.getName() + " moves from " + player.getPosition() + " to " + nextPos);
        moveNext(board, player, nextPos);
    }

    private void moveNext(Board board, Player player, int nextPos) {
        int[] currentPos = { nextPos };

         
        board.snakes().forEach((snake) -> {
            if (snake.getStart() == currentPos[0]) {
                System.out.println("Snake found! You moved from " + currentPos[0] + " to " + snake.getEnd());
                currentPos[0] = snake.getEnd();
                moveNext(board, player, currentPos[0]);
            }
        });

         
        board.ladders().forEach((ladder) -> {
            if (ladder.getStart() == currentPos[0]) {
                System.out.println("Ladder found! You climbed from " + currentPos[0] + " to " + ladder.getEnd());
                currentPos[0] = ladder.getEnd();
                moveNext(board, player, currentPos[0]);
            }
        });

        player.setPosition(currentPos[0]);
    }

     
    public TurnResult playTurn(Board board, Player player) {
        return playTurnWithDice(board, player, rollDice());
    }

     
    public TurnResult playTurnWithDice(Board board, Player player, int diceRoll) {
        return playTurnWithDice(board, player, diceRoll, false);
    }

     
    public TurnResult playTurnWithDice(Board board, Player player, int diceRoll, boolean useTwoDice) {
        if (board == null) {
            throw new IllegalArgumentException("Board cannot be null");
        }
        if (player == null) {
            throw new IllegalArgumentException("Player cannot be null");
        }

        int start = player.getPosition();

         
        if (start < 0 || start > board.lastPos()) {
            throw new IllegalArgumentException(
                    String.format("Invalid player position: %d. Must be between 0 and %d", start, board.lastPos()));
        }

         
        if (start == board.lastPos()) {
            return new TurnResult(0, start, start, true, List.of());
        }

        int intended = start + diceRoll;

         
        if (intended > board.lastPos()) {
            return new TurnResult(diceRoll, start, start, false, List.of());
        }

         
         
        if (useTwoDice && intended == board.lastPos() - 1) {
            return new TurnResult(diceRoll, start, start, false, List.of());
        }

        List<Integer> path = new ArrayList<>();

        for (int p = start + 1; p <= intended; p++) {
            path.add(p);
        }

        int currentPos = intended;
        Set<Integer> visited = new HashSet<>();
        visited.add(currentPos);

        boolean jumped;
        do {
            jumped = false;
             
            for (Snake s : board.snakes()) {
                if (s.getStart() == currentPos) {
                    int dest = s.getEnd();
                    if (!visited.contains(dest)) {
                        path.add(dest);
                        currentPos = dest;
                        visited.add(currentPos);
                        jumped = true;
                    }
                    break;
                }
            }
            if (jumped)
                continue;

            for (Ladder l : board.ladders()) {
                if (l.getStart() == currentPos) {
                    int dest = l.getEnd();
                    if (!visited.contains(dest)) {
                        path.add(dest);  
                        currentPos = dest;
                        visited.add(currentPos);
                        jumped = true;
                    }
                    break;
                }
            }
        } while (jumped);

        player.setPosition(currentPos);
        boolean won = currentPos == board.lastPos();

        return new TurnResult(diceRoll, start, currentPos, won, path);
    }

}
