package ui;

import config.GameConstants;
import domain.enums.StalkerState;
import domain.enums.TileType;
import domain.model.*;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.ArcType;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;


import java.io.InputStream;
import java.util.List;

public class GameRenderer {
    private final Canvas canvas;
    private final GraphicsContext gc;
    private final Image stalkerImage;
    private final Image keyImage;
    private final Image closedDoorImage;
    private final Image openDoorImage;
    private final Image wardrobeImage;
    private final Image trapImage;

    public GameRenderer(Canvas canvas) {
        this.canvas = canvas;
        this.gc = canvas.getGraphicsContext2D();
        this.stalkerImage = loadImage("/images/stalker.png");
        this.keyImage = loadImage("/images/key.png");
        this.closedDoorImage = loadImage("/images/closed_door.png");
        this.openDoorImage = loadImage("/images/open_door.png");
        this.wardrobeImage = loadImage("/images/wardrobe.png");
        this.trapImage = loadImage("/images/trap.png");
    }
    private Image loadImage(String resourcePath) {
        try (InputStream stream = getClass().getResourceAsStream(resourcePath)) {
            if (stream != null) {
                return new Image(stream);
            }
        } catch (Exception e) {
            System.err.println("Could not load image: " + resourcePath);
        }
        return null;
    }

    public void render(BunkerMap map, Player player, List<Stalker> stalkers,
                       int currentLevel, boolean gameWon, double zoom,
                       double nearestStalkerDist, double heartbeatPulse) {
        double width = canvas.getWidth();
        double height = canvas.getHeight();
        double tileSize = GameConstants.TILE_SIZE * zoom;

        // Clear background
        gc.setFill(Color.rgb(10, 12, 15));
        gc.fillRect(0, 0, width, height);

        // Camera offset keeps player centered in the viewport
        double cameraOffsetX = (width / 2.0) - (player.getX() * tileSize);
        double cameraOffsetY = (height / 2.0) - (player.getY() * tileSize);

        // Cull off-screen tiles for high FPS on larger floors
        int startCol = Math.max(0, (int) Math.floor(-cameraOffsetX / tileSize) - 1);
        int endCol = Math.min(map.getWidth() - 1, (int) Math.ceil((width - cameraOffsetX) / tileSize) + 1);
        int startRow = Math.max(0, (int) Math.floor(-cameraOffsetY / tileSize) - 1);
        int endRow = Math.min(map.getHeight() - 1, (int) Math.ceil((height - cameraOffsetY) / tileSize) + 1);

        boolean allKeysCollected = player.getKeysCollected() >= map.getKeys().size();

        for (int tx = startCol; tx <= endCol; tx++) {
            for (int ty = startRow; ty <= endRow; ty++) {
                TileType tile = map.getTile(tx, ty);
                if (tile == TileType.VOID) continue;

                double screenX = tx * tileSize + cameraOffsetX;
                double screenY = ty * tileSize + cameraOffsetY;

                switch (tile) {
                    case FLOOR -> {
                        gc.setFill(Color.rgb(36, 40, 46));
                        gc.fillRect(screenX, screenY, tileSize, tileSize);
                        gc.setStroke(Color.rgb(28, 31, 36));
                        gc.strokeRect(screenX, screenY, tileSize, tileSize);
                    }
                    case WALL -> {
                        gc.setFill(Color.rgb(72, 78, 88));
                        gc.fillRect(screenX, screenY, tileSize, tileSize);
                        gc.setStroke(Color.rgb(50, 54, 62));
                        gc.strokeRect(screenX, screenY, tileSize, tileSize);
                    }
                    case EXIT_GATE -> {
                        Image doorToDraw = allKeysCollected ? openDoorImage : closedDoorImage;
                        if (doorToDraw != null) {
                            gc.drawImage(doorToDraw, screenX + 2, screenY + 2, tileSize - 4, tileSize - 4);
                        } else {
                            gc.setFill(allKeysCollected ? Color.rgb(46, 204, 113) : Color.rgb(192, 57, 43));
                            gc.fillRect(screenX + 2, screenY + 2, tileSize - 4, tileSize - 4);
                        }
                    }
                    default -> {}
                }
            }
        }
        // Draw uncollected Keycards
        double maxKeyHeight = 28.0;
        for (KeyItem key : map.getKeys()) {
            if (!key.isCollected()) {
                double kx = key.getX() * tileSize + cameraOffsetX;
                double ky = key.getY() * tileSize + cameraOffsetY;

                if (keyImage != null && keyImage.getHeight() > 0) {
                    double aspectRatio = keyImage.getWidth() / keyImage.getHeight();
                    double drawHeight = maxKeyHeight;
                    double drawWidth = drawHeight * aspectRatio;
                    gc.drawImage(keyImage, kx - drawWidth / 2.0, ky - drawHeight / 2.0, drawWidth, drawHeight);
                } else {
                    // Fallback gold keycard rectangle
                    gc.setFill(Color.GOLD);
                    gc.fillRoundRect(kx - 7, ky - 5, 14, 10, 4, 4);
                    gc.setStroke(Color.WHITE);
                    gc.strokeRoundRect(kx - 7, ky - 5, 14, 10, 4, 4);
                }
            }
        }
        // Draw noise ripple when sprinting
        double px = width / 2.0;
        double py = height / 2.0;
        if (player.isSprinting() || player.isTrapped()) {
            double effectiveNoiseTiles = GameConstants.SPRINT_NOISE_RADIUS
                    + (player.getKeysCollected() * GameConstants.STALKER_HEARING_BOOST_PER_KEY);
            double noisePx = effectiveNoiseTiles * tileSize;
            gc.setStroke(player.isTrapped() ? Color.rgb(255, 50, 50, 0.35) : Color.rgb(255, 165, 0, 0.22));
            gc.setLineWidth(2);
            gc.strokeOval(px - noisePx, py - noisePx, noisePx * 2, noisePx * 2);
            gc.setLineWidth(1);
        }
        // Draw all active Stalkers
        double sr = GameConstants.STALKER_RADIUS * tileSize;
        double diameter = sr * 2.5;

        for (Stalker stalker : stalkers) {
            double sx = stalker.getX() * tileSize + cameraOffsetX;
            double sy = stalker.getY() * tileSize + cameraOffsetY;

            if (stalker.getState() != StalkerState.PATROL) {
                gc.setStroke(stalker.getState() == StalkerState.HUNT ? Color.MAGENTA : Color.ORANGERED);
                gc.setLineWidth(2);
                gc.strokeOval(sx - sr - 2, sy - sr - 2, diameter + 4, diameter + 4);
                gc.setLineWidth(1);
            }

            if (stalkerImage != null) {
                gc.drawImage(stalkerImage, sx - sr, sy - sr, diameter, diameter);
            } else {
                // Fallback circle if stalker.png isn't found
                gc.setFill(Color.CRIMSON);
                gc.fillOval(sx - sr, sy - sr, diameter, diameter);
            }
        }
        // Draw subtle aim cone preview
        double coneRadius = 180.0 * zoom;
        double angleDeg = -Math.toDegrees(player.getFacingAngle());
        gc.setFill(Color.rgb(255, 245, 200, 0.14));
        gc.fillArc(px - coneRadius, py - coneRadius, coneRadius * 2, coneRadius * 2, angleDeg - 28, 56, ArcType.ROUND);

        // Draw Hiding Wardrobes
        double maxWardrobeHeight = 30.0 * zoom;
        HidingSpot nearbySpot = null;

        for (HidingSpot spot : map.getHidingSpots()) {
            double wx = spot.getX() * tileSize + cameraOffsetX;
            double wy = spot.getY() * tileSize + cameraOffsetY;

            if (wardrobeImage != null && wardrobeImage.getHeight() > 0) {
                double aspect = wardrobeImage.getWidth() / wardrobeImage.getHeight();
                double drawH = maxWardrobeHeight;
                double drawW = drawH * aspect;
                gc.drawImage(wardrobeImage, wx - drawW / 2.0, wy - drawH / 2.0, drawW, drawH);
            } else {
                gc.setFill(Color.SADDLEBROWN);
                gc.fillRect(wx - 12 * zoom, wy - 14 * zoom, 24 * zoom, 28 * zoom);
            }

            if (Math.hypot(spot.getX() - player.getX(), spot.getY() - player.getY()) <= 1.4) {
                nearbySpot = spot;
            }
        }
        // Only draw the player's body when NOT inside a wardrobe
        if (!player.isHiding()) {
            double r = GameConstants.PLAYER_RADIUS * tileSize;
            gc.setFill(Color.CORNFLOWERBLUE);
            gc.fillOval(px - r, py - r, r * 2, r * 2);
            gc.setStroke(Color.WHITE);
            gc.strokeOval(px - r, py - r, r * 2, r * 2);
        }
        // Draw interaction prompt when near or inside a wardrobe
        if (player.isHiding() || nearbySpot != null) {
            String prompt = player.isHiding() ? "[LEFT CLICK TO EXIT]" : "[LEFT CLICK TO HIDE]";
            gc.setFill(Color.rgb(0, 0, 0, 0.75));
            gc.fillRoundRect(px - 88, py - 42 * zoom, 176, 22, 6, 6);
            gc.setFill(Color.LIGHTYELLOW);
            gc.setFont(Font.font("Consolas", FontWeight.BOLD, 12));
            gc.fillText(prompt, px - 76, py - 27 * zoom);
        }
        // Draw Stalker Traps
        double maxTrapSize = (GameConstants.TRAP_RADIUS * 2.2) * tileSize;
        for (domain.model.Trap trap : map.getTraps()) {
            double tx = trap.getX() * tileSize + cameraOffsetX;
            double ty = trap.getY() * tileSize + cameraOffsetY;

            if (trapImage != null && trapImage.getHeight() > 0) {
                double aspect = trapImage.getWidth() / trapImage.getHeight();
                double drawH = maxTrapSize;
                double drawW = drawH * aspect;
                gc.drawImage(trapImage, tx - drawW / 2.0, ty - drawH / 2.0, drawW, drawH);
            } else {
                double trapRadiusPx = GameConstants.TRAP_RADIUS * tileSize;
                gc.setFill(trap.isTriggered() ? Color.rgb(200, 40, 40, 0.85) : Color.rgb(55, 60, 68, 0.90));
                gc.fillOval(tx - trapRadiusPx, ty - trapRadiusPx, trapRadiusPx * 2, trapRadiusPx * 2);
                gc.setStroke(trap.isTriggered() ? Color.RED : Color.SILVER);
                gc.strokeOval(tx - trapRadiusPx, ty - trapRadiusPx, trapRadiusPx * 2, trapRadiusPx * 2);
            }
        }
        if (player.isTrapped()) {
            String trapPrompt = "TRAPPED! TAP [SPACE] (" + player.getTapsRemaining() + ")";
            gc.setFill(Color.rgb(120, 0, 0, 0.88));
            gc.fillRoundRect(px - 105, py - 46 * zoom, 210, 24, 6, 6);
            gc.setStroke(Color.RED);
            gc.strokeRoundRect(px - 105, py - 46 * zoom, 210, 24, 6, 6);
            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Consolas", FontWeight.BOLD, 13));
            gc.fillText(trapPrompt, px - 94, py - 30 * zoom);
        }

        renderDangerVignette(width, height, nearestStalkerDist, heartbeatPulse);
        renderHud(map, player, stalkers, currentLevel, gameWon, width, height, allKeysCollected);
    }

    private void renderHud(BunkerMap map, Player player, List<Stalker> stalkers,
                           int currentLevel, boolean gameWon, double width, double height, boolean allKeysCollected) {
        gc.setFill(Color.rgb(0, 0, 0, 0.68));
        gc.fillRoundRect(16, 16, 300, 152, 10, 10);

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Consolas", FontWeight.BOLD, 16));
        gc.fillText("FLOOR: " + currentLevel + " / " + LevelConfig.MAX_LEVEL + "   STALKERS: " + stalkers.size(), 28, 40);
        gc.fillText("KEYCARDS: " + player.getKeysCollected() + " / " + map.getKeys().size(), 28, 62);

        gc.setFont(Font.font("Consolas", FontWeight.NORMAL, 13));
        gc.setFill(allKeysCollected ? Color.LIGHTGREEN : Color.LIGHTGRAY);
        gc.fillText(allKeysCollected
                ? "OBJECTIVE: REACH GREEN EXIT!"
                : "OBJECTIVE: FIND ALL " + map.getKeys().size() + " KEYCARDS", 28, 82);

        // Stamina bar
        gc.setFill(Color.DARKSLATEGRAY);
        gc.fillRect(28, 92, 200, 12);
        Color staminaColor = player.isExhausted()
                ? Color.CRIMSON
                : (player.isSprinting() ? Color.ORANGE : Color.DEEPSKYBLUE);
        gc.setFill(staminaColor);
        gc.fillRect(28, 92, 200 * player.getStamina(), 12);

        // Highest alert state among all active stalkers
        StalkerState highestAlert = StalkerState.PATROL;
        for (Stalker s : stalkers) {
            if (s.getState() == StalkerState.HUNT) {
                highestAlert = StalkerState.HUNT;
                break;
            } else if (s.getState() == StalkerState.INVESTIGATE) {
                highestAlert = StalkerState.INVESTIGATE;
            }
        }

        gc.setFill(switch (highestAlert) {
            case PATROL -> Color.LIGHTGRAY;
            case INVESTIGATE -> Color.ORANGE;
            case HUNT -> Color.RED;
        });
        gc.fillText("ENTITY STATUS: " + highestAlert, 28, 124);

        double currentMultiplier = Math.min(
                GameConstants.STALKER_MAX_SPEED_MULTIPLIER,
                GameConstants.STALKER_BASE_SPEED_MULTIPLIER + (player.getKeysCollected() * GameConstants.STALKER_SPEED_BOOST_PER_KEY)
        );
        int speedPct = (int) Math.round(currentMultiplier * 100);
        gc.setFill(speedPct >= 100 ? Color.ORANGERED : Color.LIGHTGRAY);
        gc.fillText("THREAT SPEED: " + speedPct + "%", 28, 144);

        if (!player.isAlive()) {
            gc.setFill(Color.rgb(40, 0, 0, 0.82));
            gc.fillRect(0, 0, width, height);
            gc.setFill(Color.CRIMSON);
            gc.setFont(Font.font("Consolas", FontWeight.BOLD, 44));
            gc.fillText("IT FOUND YOU ON FLOOR " + currentLevel, width / 2.0 - 265, height / 2.0 - 10);
            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Consolas", FontWeight.NORMAL, 18));
            gc.fillText("Press R to restart from Floor 1", width / 2.0 - 150, height / 2.0 + 30);
        } else if (gameWon) {
            gc.setFill(Color.rgb(0, 0, 0, 0.82));
            gc.fillRect(0, 0, width, height);
            gc.setFill(Color.LIGHTGREEN);
            gc.setFont(Font.font("Consolas", FontWeight.BOLD, 42));
            gc.fillText("ALL 10 FLOORS CLEARED!", width / 2.0 - 220, height / 2.0 - 10);
            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Consolas", FontWeight.NORMAL, 18));
            gc.fillText("Press R to play again from Floor 1", width / 2.0 - 165, height / 2.0 + 30);
        }
    }
    public void renderStartMenu(double timeSeconds) {
        double width = canvas.getWidth();
        double height = canvas.getHeight();

        // Dark atmospheric background
        gc.setFill(Color.rgb(10, 12, 16));
        gc.fillRect(0, 0, width, height);

        // Subtle radial spotlight in the center
        RadialGradient bgGlow = new RadialGradient(
                0, 0, width / 2.0, height / 2.0 - 40, 420, false, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.rgb(65, 15, 20, 0.35)),
                new Stop(1.0, Color.rgb(10, 12, 16, 0.0))
        );
        gc.setFill(bgGlow);
        gc.fillRect(0, 0, width, height);

        // Title
        gc.setFill(Color.CRIMSON);
        gc.setFont(Font.font("Consolas", FontWeight.BOLD, 64));
        gc.fillText("BUNKER HORROR", width / 2.0 - 245, 175);

        gc.setFill(Color.LIGHTGRAY);
        gc.setFont(Font.font("Consolas", FontWeight.NORMAL, 18));
        gc.fillText("SCAVENGE THE KEYCARDS. ESCAPE ALL 10 FLOORS. DO NOT GET CAUGHT.", width / 2.0 - 310, 215);

        // Draw Stalker sprite preview in the center (if loaded)
        if (stalkerImage != null) {
            double previewSize = 76;
            gc.drawImage(stalkerImage, width / 2.0 - previewSize / 2.0, 255, previewSize, previewSize);
        }

        // Controls card
        double boxW = 500;
        double boxH = 165;
        double boxX = width / 2.0 - boxW / 2.0;
        double boxY = 360;

        gc.setFill(Color.rgb(0, 0, 0, 0.65));
        gc.fillRoundRect(boxX, boxY, boxW, boxH, 12, 12);
        gc.setStroke(Color.rgb(80, 88, 100));
        gc.strokeRoundRect(boxX, boxY, boxW, boxH, 12, 12);

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Consolas", FontWeight.BOLD, 16));
        gc.fillText("CONTROLS & SURVIVAL TIPS", boxX + 24, boxY + 32);

        gc.setFill(Color.LIGHTGRAY);
        gc.setFont(Font.font("Consolas", FontWeight.NORMAL, 14));
        gc.fillText("WASD / Arrows  : Move quietly (100% silent)", boxX + 24, boxY + 62);
        gc.fillText("Hold SHIFT     : Sprint (loud orange noise ring)", boxX + 24, boxY + 86);
        gc.fillText("Mouse Scroll   : Zoom camera in / out", boxX + 24, boxY + 110);
        gc.fillText("R / ESC        : Restart run / Return to menu", boxX + 24, boxY + 134);

        // Pulsing Start Prompt
        double pulseAlpha = 0.55 + 0.45 * Math.sin(timeSeconds * 4.0);
        gc.setFill(Color.rgb(255, 255, 255, pulseAlpha));
        gc.setFont(Font.font("Consolas", FontWeight.BOLD, 24));
        gc.fillText("[ CLICK OR PRESS ENTER TO PLAY ]", width / 2.0 - 215, 595);

        // Smaller Exit Hint below it
        gc.setFill(Color.GRAY);
        gc.setFont(Font.font("Consolas", FontWeight.NORMAL, 15));
        gc.fillText("Press escape to exit", width / 2.0 - 85, 628);
    }
    public void renderPauseMenu(double mouseX, double mouseY) {
        double width = canvas.getWidth();
        double height = canvas.getHeight();
        double btnX = width / 2.0 - GameConstants.PAUSE_BTN_WIDTH / 2.0;

        // Dark translucent overlay over frozen game frame
        gc.setFill(Color.rgb(5, 7, 10, 0.78));
        gc.fillRect(0, 0, width, height);

        // Pause Title
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Consolas", FontWeight.BOLD, 48));
        gc.fillText("PAUSED", width / 2.0 - 80, 265);

        // Button 1: RESUME
        boolean hoverResume = isInsideButton(mouseX, mouseY, btnX, GameConstants.RESUME_BTN_Y, GameConstants.PAUSE_BTN_WIDTH, GameConstants.PAUSE_BTN_HEIGHT);
        drawMenuButton("RESUME  [ESC]", btnX, GameConstants.RESUME_BTN_Y, GameConstants.PAUSE_BTN_WIDTH, GameConstants.PAUSE_BTN_HEIGHT, hoverResume);

        // Button 2: EXIT TO MAIN MENU
        boolean hoverExit = isInsideButton(mouseX, mouseY, btnX, GameConstants.EXIT_MENU_BTN_Y, GameConstants.PAUSE_BTN_WIDTH, GameConstants.PAUSE_BTN_HEIGHT);
        drawMenuButton("EXIT TO MAIN MENU", btnX, GameConstants.EXIT_MENU_BTN_Y, GameConstants.PAUSE_BTN_WIDTH, GameConstants.PAUSE_BTN_HEIGHT, hoverExit);
    }

    private void drawMenuButton(String label, double x, double y, double w, double h, boolean hovered) {
        gc.setFill(hovered ? Color.rgb(180, 30, 45, 0.90) : Color.rgb(24, 28, 35, 0.92));
        gc.fillRoundRect(x, y, w, h, 10, 10);

        gc.setStroke(hovered ? Color.WHITE : Color.rgb(95, 105, 120));
        gc.setLineWidth(hovered ? 2.0 : 1.5);
        gc.strokeRoundRect(x, y, w, h, 10, 10);
        gc.setLineWidth(1.0);

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Consolas", FontWeight.BOLD, 18));
        // Approximate horizontal centering for monospace Consolas font
        double textWidth = label.length() * 10.2;
        gc.fillText(label, x + (w - textWidth) / 2.0, y + 30);
    }

    public static boolean isInsideButton(double mx, double my, double bx, double by, double bw, double bh) {
        return mx >= bx && mx <= bx + bw && my >= by && my <= by + bh;
    }
    private void renderDangerVignette(double width, double height, double nearestStalkerDist, double heartbeatPulse) {
        double dangerRange = 6.0;
        if (nearestStalkerDist >= dangerRange) return;

        // Proximity goes from 0.0 (at 6 tiles) to 1.0 (right on top of player)
        double proximity = 1.0 - (nearestStalkerDist / dangerRange);

        // Combine steady danger glow with the sharp heartbeat thump
        double edgeAlpha = Math.min(0.65, (proximity * 0.25) + (proximity * heartbeatPulse * 0.40));

        double radius = Math.hypot(width / 2.0, height / 2.0);
        RadialGradient vignette = new RadialGradient(
                0, 0,
                width / 2.0, height / 2.0,
                radius,
                false,
                CycleMethod.NO_CYCLE,
                new Stop(0.55, Color.rgb(180, 0, 0, 0.0)),      // Clear center so visibility stays sharp
                new Stop(0.85, Color.rgb(160, 0, 0, edgeAlpha * 0.45)),
                new Stop(1.00, Color.rgb(140, 0, 0, edgeAlpha))
        );
        gc.setFill(vignette);
        gc.fillRect(0, 0, width, height);
    }
}
