package com.example.demo.generator;

import com.example.demo.models.Board;
import com.example.demo.models.Ladder;
import com.example.demo.models.Player;
import com.example.demo.models.Snake;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.example.demo.common.RandomUtils.randomInRange;

public class BoardDataGenerator {
    private static final String[] PLAYER_NAMES = { "Alice", "Bob", "Charlie", "David", "Eve", "Frank", "Grace", "Henry",
            "Ivy", "Jack" };

    public static Board generateBoard(int rows, int cols) {
        int totalCells = rows * cols;
        Set<Integer> occupiedCells = new HashSet<>();
         
        occupiedCells.add(1);
        occupiedCells.add(totalCells);

         
         
        int maxItems = Math.max(2, Math.min(8, totalCells / 12));
        int minItems = Math.max(1, maxItems - 2);

        int numSnakes = randomInRange(minItems, maxItems);
        List<Snake> snakes = generateSnakes(numSnakes, totalCells, occupiedCells, cols);

        int numLadders = randomInRange(minItems, maxItems);
        List<Ladder> ladders = generateLadders(numLadders, totalCells, occupiedCells, cols);

        return new Board(rows, cols, snakes, ladders);
    }

    private static List<Snake> generateSnakes(int count, int totalCells, Set<Integer> occupiedCells, int cols) {
        List<Snake> snakes = new ArrayList<>();
        int maxAttempts = 1000;  

        for (int i = 0; i < count; i++) {
            int start, end;
            int attempts = 0;
            boolean found = false;

            while (attempts < maxAttempts) {
                attempts++;
                 
                start = randomInRange(cols + 1, totalCells - 1);

                 
                int startRow = (start - 1) / cols;
                int maxEndRow = startRow - 1;
                if (maxEndRow < 0) {
                    continue;  
                }

                int maxEndCell = (maxEndRow + 1) * cols;
                end = randomInRange(1, maxEndCell);

                if (!occupiedCells.contains(start) && !occupiedCells.contains(end) && start != end) {
                    occupiedCells.add(start);
                    occupiedCells.add(end);
                    Snake snake = new Snake();
                    snake.setStart(start);
                    snake.setEnd(end);
                    snakes.add(snake);
                    found = true;
                    break;  
                }
            }

            if (!found) {
                break;  
            }
        }
        return snakes;
    }

    private static List<Ladder> generateLadders(int count, int totalCells, Set<Integer> occupiedCells, int cols) {
        List<Ladder> ladders = new ArrayList<>();
        int rows = totalCells / cols;
        int maxAttempts = 1000;  

        for (int i = 0; i < count; i++) {
            int start, end;
            int attempts = 0;
            boolean found = false;

            while (attempts < maxAttempts) {
                attempts++;
                 
                start = randomInRange(2, totalCells - cols);

                 
                int startRow = (start - 1) / cols;
                int minEndRow = startRow + 1;
                if (minEndRow >= rows) {
                    continue;  
                }

                int minEndCell = minEndRow * cols + 1;
                end = randomInRange(minEndCell, totalCells - 1);

                if (!occupiedCells.contains(start) && !occupiedCells.contains(end) && start != end) {
                    occupiedCells.add(start);
                    occupiedCells.add(end);
                    Ladder ladder = new Ladder();
                    ladder.setStart(start);
                    ladder.setEnd(end);
                    ladders.add(ladder);
                    found = true;
                    break;  
                }
            }

            if (!found) {
                break;  
            }
        }
        return ladders;
    }

    public static List<Player> generatePlayers(int numPlayers) {
        if (numPlayers < 1 || numPlayers > PLAYER_NAMES.length) {
            throw new IllegalArgumentException("Number of players must be between 1 and " + PLAYER_NAMES.length);
        }

        return IntStream.range(0, numPlayers).mapToObj(i -> {
            Player player = new Player();
            player.setName(PLAYER_NAMES[i]);
            player.setPosition(1);
            return player;
        }).collect(Collectors.toList());
    }
}
