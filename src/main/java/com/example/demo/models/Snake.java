package com.example.demo.models;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Snake {
    private int start;
    private int end;

    public Snake() {
    }

    public Snake(int start, int end) {
        this.start = start;
        this.end = end;
    }
}
