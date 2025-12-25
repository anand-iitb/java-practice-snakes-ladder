package com.example.demo;

import com.example.demo.common.RandomUtils;
import com.example.demo.generator.BoardDataGenerator;
import com.example.demo.models.*;
import javafx.animation.*;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.*;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import javafx.scene.transform.Rotate;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import javafx.scene.control.Slider;


public class SnakeLadderUI extends Application {
    private static final int TILE_SIZE = 60;
    private static final int ANIMATION_DURATION_MS = 300;
    private static final int DICE_ANIMATION_FRAMES = 10;
    private static final int DICE_FRAME_DURATION_MS = 80;
    private static final int TURN_DELAY_MS = 700;
    private static final int PLAYER_PIECE_RADIUS = 12;
    private static final int PLAYER_OFFSET = 12;
    private static final int DEFAULT_PLAYER_COUNT = 4;
    private static final double DICE_SIZE = 80.0;

     
    private int rows = 10;  
    private int cols = 10;  

    private Board board;
    private List<Player> players;
    private int currentPlayerIndex = 0;
    private SnakeLadderService gameService;
    private Label statusLabel;
    private Pane boardPane;
    private final Map<Integer, Node> playerPieces = new HashMap<>();
    private VBox leaderboardBox;
    private Button automationButton;
    private boolean isPaused = true;
    private boolean gameStarted = false;
    private boolean useTwoDice = false;
    private DiceUI diceUI;
    private DiceUI diceUI2;
    private javafx.scene.control.CheckBox twoDiceCheckbox;
    private double speedMultiplier = 1.0;
    private Slider speedSlider;
    private Slider playerCountSlider;

    private Path currentTrail;

     
    private final List<Map<Integer, Integer>> turnHistory = new ArrayList<>();
    private int historyIndex = -1;
    private Button prevButton;
    private Button nextButton;
    private final List<Integer> finishOrder = new ArrayList<>();

    private static final String SNAKE_HEAD_PATH = "M 0 0 Q 14 -10 20 0 Q 14 10 0 0 Z";

     
    public void setBoardDimensions(int rows, int cols) {
        if (rows < 2 || cols < 2) {
            throw new IllegalArgumentException("Board dimensions must be at least 2x2");
        }
        this.rows = rows;
        this.cols = cols;
    }

    @Override
    public void start(Stage primaryStage) {
        RandomUtils.setSeed(System.currentTimeMillis());
        board = BoardDataGenerator.generateBoard(rows, cols);
        players = BoardDataGenerator.generatePlayers(DEFAULT_PLAYER_COUNT);
        gameService = new SnakeLadderService();

        BorderPane root = new BorderPane();
        root.getStyleClass().add("root");

        HBox topBar = createTopBar();
        root.setTop(topBar);

        boardPane = new Pane();
        GridPane boardGrid = createBoard();
        boardGrid.setLayoutX(40);
        boardGrid.setLayoutY(20);
        boardPane.getChildren().add(boardGrid);
        root.setCenter(boardPane);

        drawSnakesAndLadders();

        Pane controlPanel = createControlPanel();
        root.setRight(controlPanel);
        BorderPane.setMargin(controlPanel, new Insets(20));

        statusLabel = new Label("Game Started! Player 1's turn");
        statusLabel.getStyleClass().add("status-label");
        HBox statusBox = new HBox(statusLabel);
        statusBox.setAlignment(Pos.CENTER);
        statusBox.setPadding(new Insets(0, 0, 20, 0));
        root.setBottom(statusBox);

        Scene scene = new Scene(root, 1150, 800, true, SceneAntialiasing.BALANCED);
        URL cssUrl = getClass().getResource("/styles.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        } else {
            System.err.println("Warning: Could not find stylesheet /styles.css");
        }

        primaryStage.setTitle("Snake & Ladder - Ultimate");
        primaryStage.setScene(scene);
        primaryStage.show();

        updateBoard();
        updateLeaderboard();
        saveHistoryState();  
    }

    private HBox createTopBar() {
        HBox top = new HBox();
        top.getStyleClass().add("top-bar");
        top.setSpacing(15);
        Label title = new Label("🐍 Snakes & Ladders");
        title.getStyleClass().add("app-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        top.getChildren().addAll(title, spacer);
        return top;
    }

    private Pane createControlPanel() {
        BorderPane panel = new BorderPane();
        panel.getStyleClass().add("control-card");
        panel.setPrefWidth(280);
        panel.setPadding(new Insets(15));

         
        VBox topControls = new VBox(12);
        topControls.setAlignment(Pos.TOP_CENTER);
        Label controlsTitle = new Label("Controls");
        controlsTitle.getStyleClass().add("card-title");

         
        Label playerCountLabel = new Label("👥 Players");
        playerCountLabel.setStyle("-fx-text-fill: white; -fx-font-size: 13px; -fx-font-weight: bold;");
        playerCountSlider = new Slider(2, 6, DEFAULT_PLAYER_COUNT);
        playerCountSlider.setShowTickLabels(true);
        playerCountSlider.setShowTickMarks(true);
        playerCountSlider.setMajorTickUnit(1.0);
        playerCountSlider.setMinorTickCount(0);
        playerCountSlider.setSnapToTicks(true);
        playerCountSlider.setBlockIncrement(1);
         
        playerCountSlider.setOnMouseReleased(e -> {
            int count = (int) playerCountSlider.getValue();
            if (!gameStarted && count != players.size()) {
                regeneratePlayers(count);
            }
        });
        HBox playerCountBox = new HBox(10, playerCountLabel, playerCountSlider);
        playerCountBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(playerCountSlider, Priority.ALWAYS);

         
        Label boardSizeLabel = new Label("📐 Board");
        boardSizeLabel.setStyle("-fx-text-fill: white; -fx-font-size: 13px; -fx-font-weight: bold;");
        Slider boardSizeSlider = new Slider(5, 15, rows);
        boardSizeSlider.setShowTickLabels(true);
        boardSizeSlider.setShowTickMarks(true);
        boardSizeSlider.setMajorTickUnit(5.0);
        boardSizeSlider.setMinorTickCount(4);
        boardSizeSlider.setSnapToTicks(true);
        boardSizeSlider.setBlockIncrement(1);
         
        boardSizeSlider.setOnMouseReleased(e -> {
            int size = (int) boardSizeSlider.getValue();
            if (!gameStarted && size != rows) {
                regenerateBoard(size);
            }
        });
        HBox boardSizeBox = new HBox(10, boardSizeLabel, boardSizeSlider);
        boardSizeBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(boardSizeSlider, Priority.ALWAYS);

         
        Label speedLabel = new Label("⚡ Speed");
        speedLabel.setStyle("-fx-text-fill: white; -fx-font-size: 13px; -fx-font-weight: bold;");
        speedSlider = new Slider(0.5, 5.0, 1.0);
        speedSlider.setShowTickLabels(true);
        speedSlider.setShowTickMarks(true);
        speedSlider.setMajorTickUnit(1.0);
        speedSlider.setMinorTickCount(1);
        speedSlider.setBlockIncrement(0.5);
        speedSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            speedMultiplier = newVal.doubleValue();
        });
        HBox speedBox = new HBox(10, speedLabel, speedSlider);
        speedBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(speedSlider, Priority.ALWAYS);

         
        Button rollDiceButton = new Button("🎲 Roll Dice");
        rollDiceButton.getStyleClass().addAll("btn", "btn-success");
        rollDiceButton.setMaxWidth(Double.MAX_VALUE);
        rollDiceButton.setStyle(
                "-fx-background-color: linear-gradient(to right, #00b09b, #96c93d); -fx-text-fill: white; -fx-font-weight: bold;");
        rollDiceButton.setOnAction(e -> manualRollDice());

         
        automationButton = new Button("▶ Auto Play");
        automationButton.getStyleClass().addAll("btn", "btn-primary");
        automationButton.setMaxWidth(Double.MAX_VALUE);
        automationButton.setOnAction(e -> toggleAutomation());

        Button restartButton = new Button("🔄 Reset Board");
        restartButton.getStyleClass().addAll("btn", "btn-secondary");
        restartButton.setMaxWidth(Double.MAX_VALUE);
        restartButton.setOnAction(e -> restartGame());

         
        prevButton = new Button("◀ Prev");
        nextButton = new Button("Next ▶");
        prevButton.setOnAction(e -> viewPreviousState());
        nextButton.setOnAction(e -> viewNextState());
        HBox historyBox = new HBox(10, prevButton, nextButton);
        historyBox.setAlignment(Pos.CENTER);
        HBox.setHgrow(prevButton, Priority.ALWAYS);
        HBox.setHgrow(nextButton, Priority.ALWAYS);

        topControls.getChildren().addAll(controlsTitle, playerCountBox, boardSizeBox, speedBox, rollDiceButton,
                automationButton,
                restartButton,
                historyBox);
        panel.setTop(topControls);

         
        VBox centerContent = new VBox(8);
        centerContent.setAlignment(Pos.TOP_CENTER);
        Label lbTitle = new Label("Leaderboard");
        lbTitle.getStyleClass().add("card-title");
        leaderboardBox = new VBox(8);
        centerContent.getChildren().addAll(lbTitle, leaderboardBox);
        panel.setCenter(centerContent);
        BorderPane.setMargin(centerContent, new Insets(15, 0, 15, 0));

         
        VBox diceSection = new VBox(8);
        diceSection.setAlignment(Pos.CENTER);

         
        twoDiceCheckbox = new javafx.scene.control.CheckBox("🎲 Use Two Dice");
        twoDiceCheckbox.setStyle("-fx-text-fill: white; -fx-font-size: 12px;");
        twoDiceCheckbox.selectedProperty().addListener((obs, oldVal, newVal) -> {
            useTwoDice = newVal;
            diceUI2.setVisible(newVal);
        });

         
        HBox diceBox = new HBox(10);
        diceBox.setAlignment(Pos.CENTER);
        diceUI = new DiceUI(DICE_SIZE);
        diceUI2 = new DiceUI(DICE_SIZE);
        diceUI2.setVisible(false);
        diceBox.getChildren().addAll(diceUI, diceUI2);

        diceSection.getChildren().addAll(twoDiceCheckbox, diceBox);
        panel.setBottom(diceSection);
        BorderPane.setAlignment(diceSection, Pos.CENTER);

        return panel;
    }

    private void regeneratePlayers(int count) {
         
        for (Node piece : playerPieces.values()) {
            boardPane.getChildren().remove(piece);
        }
        playerPieces.clear();

        players = BoardDataGenerator.generatePlayers(count);
        finishOrder.clear();
        currentPlayerIndex = 0;

        updateBoard();
        updateLeaderboard();
        statusLabel.setText("Ready with " + count + " players. Press Start!");
    }

    private void regenerateBoard(int size) {
         
        this.rows = size;
        this.cols = size;

         
        board = BoardDataGenerator.generateBoard(rows, cols);

         
        for (Node piece : playerPieces.values()) {
            boardPane.getChildren().remove(piece);
        }
        playerPieces.clear();

         
        for (Player p : players) {
            p.setPosition(1);
        }
        finishOrder.clear();
        currentPlayerIndex = 0;
        turnHistory.clear();
        historyIndex = -1;

         
        boardPane.getChildren().clear();
        GridPane boardGrid = createBoard();
        boardGrid.setLayoutX(40);
        boardGrid.setLayoutY(20);
        boardPane.getChildren().add(boardGrid);
        drawSnakesAndLadders();

        updateBoard();
        updateLeaderboard();
        updateHistoryButtons();
        statusLabel.setText("New " + size + "x" + size + " board ready! Press Start!");
    }

    private void rollDice() {
        if (historyIndex != -1 && historyIndex < turnHistory.size() - 1) {
            historyIndex = turnHistory.size() - 1;
            loadStateFromHistory(historyIndex);
        }

        if (isPaused)
            return;

        Player currentPlayer = players.get(currentPlayerIndex);

         
        if (currentPlayer.getPosition() >= board.lastPos()) {
            advanceToNextPlayer();
            return;
        }

         
        int dice1 = gameService.rollDice();
        int dice2 = useTwoDice ? gameService.rollDice() : 0;
        int totalRoll = dice1 + dice2;

         
        boolean bonusRoll = (!useTwoDice && dice1 == 6) || (useTwoDice && dice1 == 6 && dice2 == 6);

        TurnResult result = gameService.playTurnWithDice(board, currentPlayer, totalRoll, useTwoDice);

        animateDiceRoll(dice1, dice2, () -> {
            String rollText = useTwoDice
                    ? String.format("%s rolled %d + %d = %d", currentPlayer.getName(), dice1, dice2, totalRoll)
                    : String.format("%s rolled %d", currentPlayer.getName(), dice1);

             
            if (result.path().isEmpty() && !result.won()) {
                int rem = board.lastPos() - currentPlayer.getPosition();
                rollText += String.format(" - Too high! Need exactly %d", rem);
            }

             
            if (bonusRoll && !result.won()) {
                rollText += " 🎉 Bonus Roll!";
            }

            statusLabel.setText(rollText);
            animatePiece(currentPlayerIndex, result.path(), result.won(), bonusRoll, dice1, dice2);
        });
    }

    private void animateDiceRoll(int finalValue1, int finalValue2, Runnable onFinished) {
        SequentialTransition animation = new SequentialTransition();
        double frameDuration = DICE_FRAME_DURATION_MS / speedMultiplier;

        for (int i = 0; i < DICE_ANIMATION_FRAMES; i++) {
            PauseTransition frame = new PauseTransition(Duration.millis(frameDuration));
            int randomFace1 = ThreadLocalRandom.current().nextInt(1, 7);
            int randomFace2 = ThreadLocalRandom.current().nextInt(1, 7);
            frame.setOnFinished(e -> {
                diceUI.showFace(randomFace1);
                if (useTwoDice)
                    diceUI2.showFace(randomFace2);
            });
            animation.getChildren().add(frame);
        }

        PauseTransition finalFrame = new PauseTransition(Duration.millis(frameDuration));
        finalFrame.setOnFinished(e -> {
            diceUI.showFace(finalValue1);
            if (useTwoDice)
                diceUI2.showFace(finalValue2);
        });
        animation.getChildren().add(finalFrame);

        animation.setOnFinished(e -> onFinished.run());
        animation.play();
    }

    private void manualRollDice() {
         
        if (!isPaused) {
            isPaused = true;
            automationButton.setText("▶ Auto Play");
        }

         
        if (!gameStarted) {
            gameStarted = true;
            playerCountSlider.setDisable(true);
        }

         
        if (historyIndex != -1 && historyIndex < turnHistory.size() - 1) {
            historyIndex = turnHistory.size() - 1;
            loadStateFromHistory(historyIndex);
        }

        Player currentPlayer = players.get(currentPlayerIndex);

         
        if (currentPlayer.getPosition() >= board.lastPos()) {
            advanceToNextPlayer();
            return;
        }

         
        int dice1 = gameService.rollDice();
        int dice2 = useTwoDice ? gameService.rollDice() : 0;
        int totalRoll = dice1 + dice2;

         
        boolean bonusRoll = (!useTwoDice && dice1 == 6) || (useTwoDice && dice1 == 6 && dice2 == 6);

        TurnResult result = gameService.playTurnWithDice(board, currentPlayer, totalRoll, useTwoDice);

        animateDiceRoll(dice1, dice2, () -> {
            String rollText = useTwoDice
                    ? String.format("%s rolled %d + %d = %d", currentPlayer.getName(), dice1, dice2, dice1 + dice2)
                    : String.format("%s rolled %d", currentPlayer.getName(), dice1);

             
            if (result.path().isEmpty() && !result.won()) {
                int rem = board.lastPos() - currentPlayer.getPosition();
                rollText += String.format(" - Too high! Need exactly %d", rem);
            }

             
            if (bonusRoll && !result.won()) {
                rollText += " 🎉 Bonus Roll!";
            }

            statusLabel.setText(rollText);
            animatePiece(currentPlayerIndex, result.path(), result.won(), bonusRoll, dice1, dice2);
        });
    }

    private void toggleAutomation() {
        isPaused = !isPaused;
        if (!isPaused) {
            gameStarted = true;
            playerCountSlider.setDisable(true);
            automationButton.setText("⏸ Pause");
            rollDice();
        } else {
            automationButton.setText("▶ Auto Play");
        }
    }

    private void scheduleNextRoll() {
        if (isPaused)
            return;
        double delay = TURN_DELAY_MS / speedMultiplier;
        PauseTransition pause = new PauseTransition(Duration.millis(delay));
        pause.setOnFinished(e -> rollDice());
        pause.play();
    }

    private void advanceToNextPlayer() {
         
        long remainingPlayers = players.stream().filter(p -> p.getPosition() < board.lastPos()).count();
        if (remainingPlayers == 0) {
            statusLabel.setText("All players have finished!");
            automationButton.setDisable(true);
            isPaused = true;
            return;
        }

         
        int attempts = 0;
        do {
            currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
            attempts++;
        } while (players.get(currentPlayerIndex).getPosition() >= board.lastPos() && attempts < players.size());

        if (attempts < players.size()) {
            Player nextPlayer = players.get(currentPlayerIndex);
            statusLabel.setText(String.format("%s's turn", nextPlayer.getName()));
            updateLeaderboard();
            scheduleNextRoll();
        }
    }

    private void saveHistoryState() {
        saveHistoryState(0, 0);
    }

    private void saveHistoryState(int dice1, int dice2) {
        if (historyIndex != -1 && historyIndex < turnHistory.size() - 1) {
            turnHistory.subList(historyIndex + 1, turnHistory.size()).clear();
        }

        Map<Integer, Integer> currentState = new HashMap<>();
        for (int i = 0; i < players.size(); i++) {
            currentState.put(i, players.get(i).getPosition());
        }
         
        currentState.put(-1, currentPlayerIndex);
         
        currentState.put(-2, dice1);
        currentState.put(-3, dice2);
        turnHistory.add(currentState);
        historyIndex = turnHistory.size() - 1;

        updateHistoryButtons();
    }

    private void viewPreviousState() {
        if (historyIndex > 0) {
            historyIndex--;
            loadStateFromHistory(historyIndex);
            if (!isPaused) {
                isPaused = true;
                automationButton.setText("▶ Auto Play");
            }
            automationButton.setDisable(true);
        }
    }

    private void viewNextState() {
        if (historyIndex < turnHistory.size() - 1) {
            historyIndex++;
            loadStateFromHistory(historyIndex);
        }
    }

    private void loadStateFromHistory(int index) {
        Map<Integer, Integer> state = turnHistory.get(index);
        int dice1 = 0, dice2 = 0;

        for (Map.Entry<Integer, Integer> entry : state.entrySet()) {
            int key = entry.getKey();
            if (key == -1) {
                 
                currentPlayerIndex = entry.getValue();
            } else if (key == -2) {
                dice1 = entry.getValue();
            } else if (key == -3) {
                dice2 = entry.getValue();
            } else if (key >= 0 && key < players.size()) {
                players.get(key).setPosition(entry.getValue());
            }
        }

         
        if (dice1 > 0) {
            diceUI.showFace(dice1);
        }
        if (dice2 > 0 && useTwoDice) {
            diceUI2.showFace(dice2);
        }

        updateBoard();
        updateLeaderboard();
        updateHistoryButtons();

        if (index == turnHistory.size() - 1) {
            statusLabel.setText(String.format("%s's turn", players.get(currentPlayerIndex).getName()));
        } else {
             
            String diceText = dice2 > 0 ? String.format("%d + %d = %d", dice1, dice2, dice1 + dice2)
                    : String.valueOf(dice1);
            statusLabel.setText(String.format("Turn %d/%d: Rolled %s", index + 1, turnHistory.size(), diceText));
        }
    }

    private void updateHistoryButtons() {
        prevButton.setDisable(historyIndex <= 0);
        nextButton.setDisable(historyIndex >= turnHistory.size() - 1);

         
        if (historyIndex == turnHistory.size() - 1) {
            automationButton.setDisable(false);
            if (!isPaused) {
                automationButton.setText("⏸ Pause");
            } else {
                automationButton.setText("▶ Auto Play");
            }
        } else {
            automationButton.setDisable(true);
        }
    }

    private GridPane createBoard() {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("board-grid");
        for (int r = 0; r < rows; r++)
            grid.getRowConstraints().add(new RowConstraints(TILE_SIZE));
        for (int c = 0; c < cols; c++)
            grid.getColumnConstraints().add(new ColumnConstraints(TILE_SIZE));

        for (int row = 0; row < rows; row++) {
            boolean leftToRight = (row % 2 == 0);
            for (int col = 0; col < cols; col++) {
                int actualCol = leftToRight ? col : (cols - 1 - col);
                int cellNumber = row * cols + col + 1;
                addCell(grid, row, actualCol, cellNumber);
            }
        }
        return grid;
    }

    private void addCell(GridPane grid, int row, int col, int cellNumber) {
        StackPane cell = new StackPane();
        cell.setPrefSize(TILE_SIZE, TILE_SIZE);
        cell.getStyleClass().add("board-cell");
        if ((row + col) % 2 == 0)
            cell.getStyleClass().add("cell-even");
        else
            cell.getStyleClass().add("cell-odd");

        Label numberLabel = new Label(String.valueOf(cellNumber));
        numberLabel.getStyleClass().add("cell-number");
        StackPane.setAlignment(numberLabel, Pos.TOP_LEFT);
        StackPane.setMargin(numberLabel, new Insets(4, 0, 0, 6));
        cell.getChildren().add(numberLabel);

         
        if (cellNumber == 1) {
            Label startLabel = new Label("START");
            startLabel.setStyle(
                    "-fx-font-weight: bold; -fx-font-size: 11px; -fx-text-fill: #4CAF50; -fx-background-color: rgba(76, 175, 80, 0.2); -fx-padding: 2 4; -fx-background-radius: 3;");
            StackPane.setAlignment(startLabel, Pos.CENTER);
            cell.getChildren().add(startLabel);
        }

         
        if (cellNumber == board.lastPos()) {
            Label endLabel = new Label("END");
            endLabel.setStyle(
                    "-fx-font-weight: bold; -fx-font-size: 11px; -fx-text-fill: #F44336; -fx-background-color: rgba(244, 67, 54, 0.2); -fx-padding: 2 4; -fx-background-radius: 3;");
            StackPane.setAlignment(endLabel, Pos.CENTER);
            cell.getChildren().add(endLabel);
        }

        grid.add(cell, col, rows - 1 - row);
    }

    private void drawSnakesAndLadders() {
        for (Ladder ladder : board.ladders())
            drawRealisticLadder(ladder.getStart(), ladder.getEnd());
        for (Snake snake : board.snakes())
            drawRealisticSnake(snake.getStart(), snake.getEnd());
    }

    private void drawRealisticLadder(int start, int end) {
        double gridOffsetX = 55;  
        double gridOffsetY = 35;  
        int[] s = getCellPosition(start);
        int[] e = getCellPosition(end);

        double sx = s[0] * TILE_SIZE + TILE_SIZE / 2.0 + gridOffsetX;
        double sy = s[1] * TILE_SIZE + TILE_SIZE / 2.0 + gridOffsetY;
        double ex = e[0] * TILE_SIZE + TILE_SIZE / 2.0 + gridOffsetX;
        double ey = e[1] * TILE_SIZE + TILE_SIZE / 2.0 + gridOffsetY;

        Color woodColor = Color.web("#8B4513");

        Line leftRail = new Line(sx - 10, sy, ex - 10, ey);
        leftRail.setStroke(woodColor);
        leftRail.setStrokeWidth(5);
        leftRail.setStrokeLineCap(StrokeLineCap.ROUND);
        leftRail.setEffect(new DropShadow(5, Color.rgb(0, 0, 0, 0.3)));

        Line rightRail = new Line(sx + 10, sy, ex + 10, ey);
        rightRail.setStroke(woodColor);
        rightRail.setStrokeWidth(5);
        rightRail.setStrokeLineCap(StrokeLineCap.ROUND);
        rightRail.setEffect(new DropShadow(5, Color.rgb(0, 0, 0, 0.3)));

        boardPane.getChildren().addAll(leftRail, rightRail);

        int rungs = (int) (Math.sqrt(Math.pow(ex - sx, 2) + Math.pow(ey - sy, 2)) / 20);
        if (rungs < 3)
            rungs = 3;

        double dx = (ex - sx) / rungs;
        double dy = (ey - sy) / rungs;

        for (int i = 1; i < rungs; i++) {
            Line rung = new Line(sx - 10 + dx * i, sy + dy * i, sx + 10 + dx * i, sy + dy * i);
            rung.setStroke(woodColor.darker());
            rung.setStrokeWidth(3);
            boardPane.getChildren().add(rung);
        }
    }

    private void drawRealisticSnake(int start, int end) {
        double gridOffsetX = 55;  
        double gridOffsetY = 35;  
        int[] s = getCellPosition(start);
        int[] e = getCellPosition(end);

        double sx = s[0] * TILE_SIZE + TILE_SIZE / 2.0 + gridOffsetX;
        double sy = s[1] * TILE_SIZE + TILE_SIZE / 2.0 + gridOffsetY;
        double ex = e[0] * TILE_SIZE + TILE_SIZE / 2.0 + gridOffsetX;
        double ey = e[1] * TILE_SIZE + TILE_SIZE / 2.0 + gridOffsetY;

        double midX = (sx + ex) / 2;
        double midY = (sy + ey) / 2;
        double dx = ex - sx;
        double dy = ey - sy;
        double perpX = -dy * 0.4;
        double perpY = dx * 0.4;
        double c1x = midX + perpX;
        double c1y = midY + perpY;
        double c2x = midX - perpX * 0.5;
        double c2y = midY - perpY * 0.5;

        Path body = new Path();
        body.getElements().add(new MoveTo(sx, sy));
        body.getElements().add(new CubicCurveTo(c1x, c1y, c2x, c2y, ex, ey));
        body.setStroke(Color.web("#2E7D32"));
        body.setStrokeWidth(12);
        body.setStrokeLineCap(StrokeLineCap.ROUND);
        body.setEffect(new DropShadow(5, Color.rgb(0, 0, 0, 0.4)));

        Path bodyHighlight = new Path();
        bodyHighlight.getElements().add(new MoveTo(sx, sy));
        bodyHighlight.getElements().add(new CubicCurveTo(c1x, c1y, c2x, c2y, ex, ey));
        bodyHighlight.setStroke(Color.web("#81C784"));
        bodyHighlight.setStrokeWidth(4);
        bodyHighlight.setStrokeLineCap(StrokeLineCap.ROUND);

        Group snakeHeadGroup = new Group();
        SVGPath headShape = new SVGPath();
        headShape.setContent(SNAKE_HEAD_PATH);
        headShape.setFill(Color.web("#1B5E20"));
        headShape.setStroke(Color.web("#43A047"));
        headShape.setScaleX(1.4);
        headShape.setScaleY(1.4);

        Circle eye1 = new Circle(11, -3, 2, Color.YELLOW);
        Circle eye2 = new Circle(11, 3, 2, Color.YELLOW);
        Circle pupil1 = new Circle(11, -3, 0.6, Color.BLACK);
        Circle pupil2 = new Circle(11, 3, 0.6, Color.BLACK);
        snakeHeadGroup.getChildren().addAll(headShape, eye1, eye2, pupil1, pupil2);

        snakeHeadGroup.setLayoutX(sx);
        snakeHeadGroup.setLayoutY(sy);

        double angle = Math.toDegrees(Math.atan2(c1y - sy, c1x - sx));
        Rotate r = new Rotate(angle, 0, 0);
        snakeHeadGroup.getTransforms().add(r);

        boardPane.getChildren().addAll(body, bodyHighlight, snakeHeadGroup);
    }

    private int[] getCellPosition(int cellNumber) {
        if (cellNumber < 1)
            return new int[] { 0, -1 };
        int index = cellNumber - 1;
        int rowFromBottom = index / cols;
        boolean leftToRight = (rowFromBottom % 2 == 0);
        int row = rows - 1 - rowFromBottom;
        int colInRow = index % cols;
        int col = leftToRight ? colInRow : cols - 1 - colInRow;
        return new int[] { col, row };
    }

    private void animatePiece(int playerIndex, List<Integer> movePath, boolean won, boolean bonusRoll, int dice1,
            int dice2) {
        if (movePath == null || movePath.isEmpty()) {
            saveHistoryState(dice1, dice2);
             
            if (bonusRoll && !won) {
                scheduleNextRoll();
            } else {
                advanceToNextPlayer();
            }
            return;
        }

        if (currentTrail != null) {
            boardPane.getChildren().remove(currentTrail);
            currentTrail = null;
        }

        Node piece = playerPieces.get(playerIndex);
        piece.toFront();

        currentTrail = new Path();
        currentTrail.setStroke(Color.DARKGRAY);
        currentTrail.setStrokeWidth(3);
        currentTrail.getStrokeDashArray().addAll(8d, 6d);
        currentTrail.setOpacity(0.7);
        currentTrail.setMouseTransparent(true);

        double gridOffsetX = 55;  
        double gridOffsetY = 35;  
        double offsetX = (playerIndex % 2 == 0) ? -PLAYER_OFFSET : PLAYER_OFFSET;
        double offsetY = (playerIndex < 2) ? -PLAYER_OFFSET : PLAYER_OFFSET;

         
         
        boolean isFirst = true;
        for (Integer cell : movePath) {
            int[] pos = getCellPosition(cell);
            double targetX = pos[0] * TILE_SIZE + TILE_SIZE / 2.0 + gridOffsetX;
            double targetY = pos[1] * TILE_SIZE + TILE_SIZE / 2.0 + gridOffsetY;
            if (isFirst) {
                currentTrail.getElements().add(new MoveTo(targetX, targetY));
                isFirst = false;
            } else {
                currentTrail.getElements().add(new LineTo(targetX, targetY));
            }
        }

        boardPane.getChildren().add(currentTrail);
        piece.toFront();

         
        double startLayoutX = piece.getLayoutX() + PLAYER_PIECE_RADIUS + 2;
        double startLayoutY = piece.getLayoutY() + PLAYER_PIECE_RADIUS + 2;

        SequentialTransition seq = new SequentialTransition();
        piece.setTranslateX(0);
        piece.setTranslateY(0);

        for (Integer cell : movePath) {
            int[] pos = getCellPosition(cell);
            double targetX = pos[0] * TILE_SIZE + TILE_SIZE / 2.0 + gridOffsetX + offsetX;
            double targetY = pos[1] * TILE_SIZE + TILE_SIZE / 2.0 + gridOffsetY + offsetY;

            double destTranslateX = targetX - startLayoutX;
            double destTranslateY = targetY - startLayoutY;

            double animDuration = ANIMATION_DURATION_MS / speedMultiplier;
            TranslateTransition tt = new TranslateTransition(Duration.millis(animDuration), piece);
            tt.setToX(destTranslateX);
            tt.setToY(destTranslateY);
            tt.setInterpolator(Interpolator.LINEAR);
            seq.getChildren().add(tt);
        }

        seq.setOnFinished(ignored -> {
            int finalCell = movePath.getLast();
            players.get(playerIndex).setPosition(finalCell);
            snapToCell(piece, finalCell, offsetX, offsetY);
            piece.setTranslateX(0);
            piece.setTranslateY(0);

            if (won) {
                if (!finishOrder.contains(playerIndex)) {
                    finishOrder.add(playerIndex);
                }
                statusLabel.setText("🎉 " + players.get(playerIndex).getName() + " REACHED " + board.lastPos() + "!");
                updateLeaderboard();
            }
            saveHistoryState(dice1, dice2);

             
            if (bonusRoll && !won) {
                scheduleNextRoll();
            } else {
                advanceToNextPlayer();
            }
        });
        seq.play();
    }

    private void snapToCell(Node piece, int cell, double offsetX, double offsetY) {
        double gridOffsetX = 55;  
        double gridOffsetY = 35;  
        int[] pos = getCellPosition(cell);
        double x = pos[0] * TILE_SIZE + TILE_SIZE / 2.0 + gridOffsetX + offsetX;
        double y = pos[1] * TILE_SIZE + TILE_SIZE / 2.0 + gridOffsetY + offsetY;
         
        piece.setLayoutX(x - PLAYER_PIECE_RADIUS - 2);
        piece.setLayoutY(y - PLAYER_PIECE_RADIUS - 2);
    }

    private void updateLeaderboard() {
        leaderboardBox.getChildren().clear();
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("player-row");

            if (i == currentPlayerIndex && p.getPosition() < board.lastPos()) {
                row.getStyleClass().add("player-row-active");
            }

            Circle dot = new Circle(6, getPlayerColor(i));
            dot.setStroke(Color.WHITE);

            String nameText = p.getName();

            if (p.getPosition() >= board.lastPos()) {
                int rank = finishOrder.indexOf(i);
                if (rank >= 0 && rank < 3) {
                    nameText += switch (rank) {
                        case 0 -> " 🥇";  
                        case 1 -> " 🥈";  
                        case 2 -> " 🥉";  
                        default -> "";
                    };
                }
            }

            Label name = new Label(nameText);
            name.getStyleClass().add("player-label");
            name.setPrefWidth(120);
            Label pos = new Label("" + p.getPosition());
            pos.setStyle("-fx-font-weight:bold; -fx-text-fill:white;");
            row.getChildren().addAll(dot, name, pos);
            leaderboardBox.getChildren().add(row);
        }
    }

    private void updateBoard() {
        double gridOffsetX = 55;  
        double gridOffsetY = 35;  
        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i);
            final int playerIdx = i;
            Node piece = playerPieces.computeIfAbsent(i, idx -> {
                 
                StackPane piecePane = new StackPane();
                Circle circle = new Circle(PLAYER_PIECE_RADIUS + 2, getPlayerColor(idx));
                circle.setStroke(Color.WHITE);
                circle.setStrokeWidth(2);
                circle.setEffect(new DropShadow(6, Color.rgb(0, 0, 0, 0.5)));

                 
                String initial = players.get(playerIdx).getName().substring(0, 1).toUpperCase();
                Label label = new Label(initial);
                label.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: white;");
                label.setEffect(new DropShadow(2, Color.rgb(0, 0, 0, 0.8)));

                piecePane.getChildren().addAll(circle, label);
                piecePane.setMouseTransparent(true);
                boardPane.getChildren().add(piecePane);
                return piecePane;
            });
            double offsetX = (i % 2 == 0) ? -PLAYER_OFFSET : PLAYER_OFFSET;
            double offsetY = (i < 2) ? -PLAYER_OFFSET : PLAYER_OFFSET;
            int position = player.getPosition();
            if (position < 1) {
                double x = gridOffsetX - 30;
                double y = gridOffsetY + rows * TILE_SIZE - 30 + (i * 25);
                piece.setLayoutX(x - PLAYER_PIECE_RADIUS);
                piece.setLayoutY(y - PLAYER_PIECE_RADIUS);
            } else {
                snapToCell(piece, position, offsetX, offsetY);
            }
        }
    }

    private Color getPlayerColor(int index) {
        return switch (index) {
            case 0 -> Color.web("#FF1493");  
            case 1 -> Color.web("#00BFFF");  
            case 2 -> Color.web("#32CD32");  
            case 3 -> Color.web("#FFD700");  
            case 4 -> Color.web("#FF6347");  
            case 5 -> Color.web("#9370DB");  
            default -> Color.web("#FF8C00");  
        };
    }

    private void restartGame() {
         
        isPaused = true;
        gameStarted = false;
        automationButton.setText("▶ Start Game");
        automationButton.setDisable(false);
        playerCountSlider.setDisable(false);

         
        currentPlayerIndex = 0;
        finishOrder.clear();
        turnHistory.clear();
        historyIndex = -1;

         
        if (currentTrail != null) {
            boardPane.getChildren().remove(currentTrail);
            currentTrail = null;
        }

         
        board = BoardDataGenerator.generateBoard(rows, cols);
        for (Player player : players) {
            player.setPosition(1);
        }

         
        boardPane.getChildren().clear();
        GridPane boardGrid = createBoard();
        boardGrid.setLayoutX(40);
        boardGrid.setLayoutY(20);
        boardPane.getChildren().add(boardGrid);
        drawSnakesAndLadders();

         
        playerPieces.clear();

         
        updateBoard();
        updateLeaderboard();
        diceUI.showFace(6);
        statusLabel.setText("Game Restarted! Player 1's turn");
        saveHistoryState();
    }

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void init() {
        Parameters params = getParameters();
        List<String> args = params.getRaw();

        if (args.size() >= 2) {
            try {
                int customRows = Integer.parseInt(args.get(0));
                int customCols = Integer.parseInt(args.get(1));
                setBoardDimensions(customRows, customCols);
                System.out.println("Custom board size: " + customRows + "x" + customCols);
            } catch (NumberFormatException e) {
                System.err.println("Invalid board dimensions. Using default 10x10.");
            } catch (IllegalArgumentException e) {
                System.err.println("Error: " + e.getMessage() + ". Using default 10x10.");
            }
        }
    }
}
