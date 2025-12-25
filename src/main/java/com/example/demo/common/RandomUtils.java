package com.example.demo.common;

import java.util.Random;

public class RandomUtils {
    private static Random random = new Random();

    public static void setSeed(long seed) {
        random = new Random(seed);
    }


    public static int randomInRange(int min, int max) {
        if (min > max) {
            throw new IllegalArgumentException("max must be greater than or equal to min");
        }
        return random.nextInt((max - min) + 1) + min;
    }

    public static int randomInRange(int max) {
        return randomInRange(0, max);
    }

}