package app;

import config.GameConstants;
import domain.enums.GameState;
import domain.model.*;
import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import service.ai.AStarPathfinder;
import service.audio.SoundManager;
import service.generation.BunkerGenerator;
import ui.GameRenderer;
import ui.InputHandler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class BunkerHorrorApp extends Application {
    private BunkerMap bunkerMap;
    private Player player;
    private SoundManager soundManager;
    private GameState gameState = GameState.MENU;
    private List<Stalker> stalkers;
    private int currentLevel = 1;
    private double elapsedMenuSeconds = 0.0;
    private double nearestStalkerDist = Double.POSITIVE_INFINITY;
    private boolean gameWon = false;
    private boolean escWasDown = false;

    @Override
    public void start(Stage stage) {
        Canvas canvas = new Canvas(GameConstants.SCREEN_WIDTH, GameConstants.SCREEN_HEIGHT);
        StackPane root = new StackPane(canvas);
        Scene scene = new Scene(root);

        InputHandler inputHandler = new InputHandler();
        inputHandler.attach(scene);

        GameRenderer renderer = new GameRenderer(canvas);
        BunkerGenerator generator = new BunkerGenerator(new Random());
        soundManager = new SoundManager();
        // Removed loadLevel(generator, 1) from here!

        AnimationTimer gameLoop = new AnimationTimer() {
            private long lastNanoTime = 0;

            @Override
            public void handle(long currentNanoTime) {
                if (lastNanoTime == 0) {
                    lastNanoTime = currentNanoTime;
                    return;
                }
                double deltaTime = Math.min(0.05, (currentNanoTime - lastNanoTime) / 1_000_000_000.0);
                lastNanoTime = currentNanoTime;

                boolean escDown = inputHandler.isPressed(KeyCode.ESCAPE);
                boolean escJustPressed = escDown && !escWasDown;
                escWasDown = escDown;

                // 1. START MENU (Runs first — returns early so nothing updates in the background)
                if (gameState == GameState.MENU) {
                    if (escJustPressed) {
                        Platform.exit();
                        System.exit(0);
                        return;
                    }

                    elapsedMenuSeconds += deltaTime;
                    renderer.renderStartMenu(elapsedMenuSeconds);

                    boolean startTriggered = inputHandler.consumeClick()
                            || inputHandler.isPressed(KeyCode.ENTER)
                            || inputHandler.isPressed(KeyCode.SPACE);
                    if (startTriggered) {
                        loadLevel(generator, 1);
                        gameState = GameState.PLAYING;
                    }
                    return;
                }

                // 2. PAUSE MENU (Runs second — returns early so Stalkers stay frozen)
                if (gameState == GameState.PAUSED) {
                    renderer.render(
                            bunkerMap, player, stalkers, currentLevel, gameWon,
                            inputHandler.getZoom(), nearestStalkerDist, 0.0
                    );
                    renderer.renderPauseMenu(inputHandler.getMouseX(), inputHandler.getMouseY());

                    if (escJustPressed) {
                        inputHandler.consumeClick();
                        gameState = GameState.PLAYING;
                        return;
                    }

                    if (inputHandler.consumeClick()) {
                        double mx = inputHandler.getMouseX();
                        double my = inputHandler.getMouseY();
                        double btnX = canvas.getWidth() / 2.0 - GameConstants.PAUSE_BTN_WIDTH / 2.0;

                        if (GameRenderer.isInsideButton(mx, my, btnX, GameConstants.RESUME_BTN_Y,
                                GameConstants.PAUSE_BTN_WIDTH, GameConstants.PAUSE_BTN_HEIGHT)) {
                            gameState = GameState.PLAYING;
                        } else if (GameRenderer.isInsideButton(mx, my, btnX, GameConstants.EXIT_MENU_BTN_Y,
                                GameConstants.PAUSE_BTN_WIDTH, GameConstants.PAUSE_BTN_HEIGHT)) {
                            soundManager.stopAllSounds();
                            elapsedMenuSeconds = 0.0;
                            gameState = GameState.MENU;
                        }
                    }
                    return;
                }

                // 3. PLAYING STATE (Only reached when not in MENU or PAUSED!)
                if (escJustPressed && player.isAlive() && !gameWon) {
                    inputHandler.consumeClick();
                    soundManager.stopAllSounds();
                    gameState = GameState.PAUSED;
                    return;
                }

                if (inputHandler.isPressed(KeyCode.R)) {
                    soundManager.stopAllSounds();
                    loadLevel(generator, 1);
                }

                nearestStalkerDist = Double.POSITIVE_INFINITY;

                if (player.isAlive() && !gameWon) {
                    player.update(deltaTime, inputHandler, bunkerMap, canvas.getWidth() / 2.0, canvas.getHeight() / 2.0);

                    for (Stalker stalker : stalkers) {
                        stalker.update(deltaTime, bunkerMap, player, currentLevel);
                        double dist = Math.hypot(stalker.getX() - player.getX(), stalker.getY() - player.getY());
                        if (dist < nearestStalkerDist) {
                            nearestStalkerDist = dist;
                        }
                    }
                    soundManager.updateHeartbeat(deltaTime, nearestStalkerDist);

                    if (player.hasEscaped()) {
                        if (currentLevel < LevelConfig.MAX_LEVEL) {
                            soundManager.stopAllSounds();
                            loadLevel(generator, currentLevel + 1);
                        } else {
                            soundManager.stopAllSounds();
                            gameWon = true;
                        }
                    }
                }

                renderer.render(
                        bunkerMap,
                        player,
                        stalkers,
                        currentLevel,
                        gameWon,
                        inputHandler.getZoom(),
                        nearestStalkerDist,
                        soundManager.getHeartbeatPulse()
                );
            }
        };

        stage.setTitle("Bunker Horror");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
        gameLoop.start();
    }

    private void loadLevel(BunkerGenerator generator, int level) {
        this.currentLevel = level;
        this.gameWon = false;

        LevelConfig config = LevelConfig.forLevel(level);
        bunkerMap = generator.generate(config);
        player = new Player(bunkerMap.getSpawnX(), bunkerMap.getSpawnY(), soundManager);

        // Pick distant rooms (excluding spawn room 0) so stalkers don't spawn on top of the player
        List<Room> allRooms = bunkerMap.getRooms();
        List<Room> spawnCandidates = new ArrayList<>(allRooms.subList(Math.max(1, allRooms.size() / 2), allRooms.size()));
        Collections.shuffle(spawnCandidates);

        stalkers = new ArrayList<>();
        for (int i = 0; i < config.stalkerCount(); i++) {
            Room room = spawnCandidates.get(i % spawnCandidates.size());
            stalkers.add(new Stalker(
                    room.centerX() + 0.5,
                    room.centerY() + 0.5,
                    new AStarPathfinder(),
                    new Random(),
                    soundManager
            ));
        }
    }
    public static void main(String[] args) {
        launch(args);
    }
}
