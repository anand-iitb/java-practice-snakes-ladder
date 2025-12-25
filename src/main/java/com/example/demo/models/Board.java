package com.example.demo.models;

import java.util.List;

public record Board(int row, int col, int startPos, int lastPos, int size, List<Snake> snakes, List<Ladder> ladders) {
    public Board(int row, int col, List<Snake> snakes, List<Ladder> ladders) {
        this(row, col, 1, row * col, row * col, snakes, ladders);
    }
}
