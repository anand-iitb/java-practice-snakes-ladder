package com.example.demo.models;

import com.example.demo.common.RandomUtils;

public class Dice {
    private final int faces;

    public Dice(int faces) {
        if (faces <= 0) {
            throw new IllegalArgumentException("Number of faces must be positive");
        }
        this.faces = faces;
    }

    public int roll() {
        return RandomUtils.randomInRange(1, faces);
    }
}
