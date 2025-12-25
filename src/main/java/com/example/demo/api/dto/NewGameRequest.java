package com.example.demo.api.dto;

import lombok.Data;

 
@Data
public class NewGameRequest {
    private int playerCount = 4;
    private int boardSize = 10;
    private boolean useTwoDice = false;
}
