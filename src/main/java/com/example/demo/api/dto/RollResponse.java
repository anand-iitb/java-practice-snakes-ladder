package com.example.demo.api.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

 
@Data
@Builder
public class RollResponse {
    private int dice1;
    private int dice2;
    private int totalRoll;
    private String playerName;
    private int playerIndex;
    private int startPosition;
    private int endPosition;
    private List<Integer> path;
    private boolean won;
    private boolean bonusRoll;
    private boolean gameOver;
    private int currentPlayerIndex;
    private String message;
}
