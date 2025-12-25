package com.example.demo.api.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

 
@Data
@Builder
public class GameStateResponse {
    private String gameId;
    private int rows;
    private int cols;
    private int lastPos;
    private List<PlayerState> players;
    private List<SnakeState> snakes;
    private List<LadderState> ladders;
    private int currentPlayerIndex;
    private List<Integer> finishOrder;
    private boolean useTwoDice;
    private int lastDice1;
    private int lastDice2;
    private boolean gameOver;

    @Data
    @Builder
    public static class PlayerState {
        private int index;
        private String name;
        private int position;
        private int rank;  
        private int turns;  
    }

    @Data
    @Builder
    public static class SnakeState {
        private int start;
        private int end;
    }

    @Data
    @Builder
    public static class LadderState {
        private int start;
        private int end;
    }
}
