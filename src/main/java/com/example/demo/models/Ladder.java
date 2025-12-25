package com.example.demo.models;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Ladder {
    private int start;
    private int end;

    public Ladder() {
    }

    public Ladder(int start, int end) {
        this.start = start;
        this.end = end;
    }
}
