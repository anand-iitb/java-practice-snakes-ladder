package com.example.demo.models;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Player {
    private String name;
    private int position;
    private int turns;  

    public Player() {
    }

    public Player(String name, int position) {
        this.name = name;
        this.position = position;
        this.turns = 0;
    }

    public void incrementTurns() {
        this.turns++;
    }
}
