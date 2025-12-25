package com.example.demo;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;

import java.util.ArrayList;
import java.util.List;

public class DiceUI extends Group {
    private final Rectangle background;
    private final List<Circle> dots = new ArrayList<>();
    private final double size;

    public DiceUI(double size) {
        this.size = size;
        background = new Rectangle(size, size);
        background.setArcWidth(size / 5);
        background.setArcHeight(size / 5);
        background.setFill(Color.WHITE);
        background.setStroke(Color.BLACK);
        background.setStrokeWidth(2);

        getChildren().add(background);
        showFace(6);  
    }

    public void showFace(int value) {
         
        getChildren().removeAll(dots);
        dots.clear();

        if (value < 1 || value > 6) {
            return;
        }

        double margin = size / 4;
        double center = size / 2;
        double dotRadius = size / 12;

        if (value % 2 == 1) {
            dots.add(createDot(center, center, dotRadius));  
        }
        if (value > 1) {
            dots.add(createDot(margin, margin, dotRadius));  
            dots.add(createDot(size - margin, size - margin, dotRadius));  
        }
        if (value > 3) {
            dots.add(createDot(size - margin, margin, dotRadius));  
            dots.add(createDot(margin, size - margin, dotRadius));  
        }
        if (value == 6) {
             
            dots.add(createDot(margin, center, dotRadius));  
            dots.add(createDot(size - margin, center, dotRadius));  
        }

        getChildren().addAll(dots);
    }

    private Circle createDot(double x, double y, double radius) {
        Circle dot = new Circle(radius);
        dot.setCenterX(x);
        dot.setCenterY(y);
        dot.setFill(Color.BLACK);
        return dot;
    }
}
