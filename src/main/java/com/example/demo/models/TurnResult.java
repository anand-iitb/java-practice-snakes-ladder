package com.example.demo.models;

import java.util.List;

 
public record TurnResult(int dice, int from, int to, boolean won, List<Integer> path) {
}
