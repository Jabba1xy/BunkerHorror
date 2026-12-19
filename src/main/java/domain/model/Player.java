package domain.model;

import config.GameConstants;
import domain.enums.TileType;
import javafx.scene.input.KeyCode;
import service.audio.SoundManager;
import ui.InputHandler;

public class Player {
    private double x;
    private double y;
    private double facingAngle; // radians
    private double stamina = 1.0; // 0.0 to 1.0
    private double staminaRegenDelayTimer = 0.0;
    private int keysCollected = 0;
    private int tapsRemaining = 0;
    private boolean sprinting = false;
    private boolean exhausted = false;
    private boolean escaped = false;
    private boolean moving = false;
    private boolean alive = true;
    private boolean spaceWasDown = false;
    private HidingSpot activeHidingSpot = null;
    private Trap activeTrap = null;
    private final SoundManager soundManager;

    public Player(double startX, double startY, SoundManager soundManager) {
        this.x = startX;
        this.y = startY;
        this.soundManager = soundManager;
    }

    public void update(double deltaTime, InputHandler input, BunkerMap map, double screenCenterX, double screenCenterY) {

        // Track edge-triggered SPACE press
        boolean spaceDown = input.isPressed(KeyCode.SPACE);
        boolean spaceJustPressed = spaceDown && !spaceWasDown;
        spaceWasDown = spaceDown;

        // Handle Spacebar tapping while caught in a trap
        if (isTrapped()) {
            this.moving = false;
            this.sprinting = false;
            this.facingAngle = Math.atan2(input.getMouseY() - screenCenterY, input.getMouseX() - screenCenterX);

            if (spaceJustPressed) {
                tapsRemaining--;
                if (tapsRemaining <= 0) {
                    map.removeTrap(activeTrap);
                    activeTrap = null;
                }
            }
            return;
        }

        // Handle Left-Click interaction with nearby hiding wardrobes
        if (input.consumeClick()) {
            if (isHiding()) {
                activeHidingSpot.setOccupied(false);
                activeHidingSpot = null;
            } else {
                for (HidingSpot spot : map.getHidingSpots()) {
                    if (Math.hypot(spot.getX() - x, spot.getY() - y) <= 1.4) {
                        activeHidingSpot = spot;
                        spot.setOccupied(true);
                        this.x = spot.getX();
                        this.y = spot.getY();
                        this.moving = false;
                        this.sprinting = false;
                        break;
                    }
                }
            }
        }
        // While hiding inside a wardrobe, stay still and recover stamina
        if (isHiding()) {
            this.moving = false;
            this.sprinting = false;
            if (staminaRegenDelayTimer > 0.0) {
                staminaRegenDelayTimer = Math.max(0.0, staminaRegenDelayTimer - deltaTime);
            } else {
                stamina = Math.min(1.0, stamina + 0.22 * deltaTime);
            }
            return;
        }
        // Normalize diagonal movement so moving diagonally isn't 1.41x faster

        double moveX = 0;
        double moveY = 0;
        if (input.isUp()) moveY -= 1;
        if (input.isDown()) moveY += 1;
        if (input.isLeft()) moveX -= 1;
        if (input.isRight()) moveX += 1;

        double length = Math.hypot(moveX, moveY);
        if (length > 0) {
            moveX /= length;
            moveY /= length;
        }
        this.moving = length > 0;

        // Stamina & sprint management
        boolean wantsSprint = input.isSprinting() && length > 0 && stamina > 0.0 && staminaRegenDelayTimer <= 0.0;
        if (wantsSprint) {
            sprinting = true;
            stamina = Math.max(0.0, stamina - 0.35 * deltaTime);
            if (stamina == 0.0) {
                sprinting = false;
                staminaRegenDelayTimer = GameConstants.EXHAUSTION_DELAY_SECONDS;
            }
        } else {
            sprinting = false;
            if (staminaRegenDelayTimer > 0.0) {
                staminaRegenDelayTimer = Math.max(0.0, staminaRegenDelayTimer - deltaTime);
            } else {
                stamina = Math.min(1.0, stamina + 0.22 * deltaTime);
            }
        }

        double speed = sprinting ? GameConstants.PLAYER_SPRINT_SPEED : GameConstants.PLAYER_WALK_SPEED;
        double dx = moveX * speed * deltaTime;
        double dy = moveY * speed * deltaTime;

        // Resolve X and Y separately for smooth wall-sliding
        if (map.isCircleWalkable(x + dx, y, GameConstants.PLAYER_RADIUS)) {
            x += dx;
        }
        if (map.isCircleWalkable(x, y + dy, GameConstants.PLAYER_RADIUS)) {
            y += dy;
        }

        // Aim toward mouse cursor (player is always centered on screen)
        facingAngle = Math.atan2(input.getMouseY() - screenCenterY, input.getMouseX() - screenCenterX);

        // Check key pickups
        for (KeyItem key : map.getKeys()) {
            if (!key.isCollected() && Math.hypot(key.getX() - x, key.getY() - y) < 0.65) {
                key.collect();
                keysCollected++;
                if (soundManager != null) {
                    soundManager.playKeyPickup();
                    if (keysCollected == map.getKeys().size()) {
                        soundManager.playDoorOpen();
                    }
                }
            }
        }
        // Check if player stepped on an armed trap
        for (Trap trap : map.getTraps()) {
            if (!trap.isTriggered() && Math.hypot(trap.getX() - x, trap.getY() - y) < GameConstants.TRAP_RADIUS) {
                trap.trigger();
                this.activeTrap = trap;
                this.tapsRemaining = GameConstants.TRAP_TAPS_TO_ESCAPE;
                this.x = trap.getX();
                this.y = trap.getY();
                this.moving = false;
                this.sprinting = false;
                if (soundManager != null) {
                    soundManager.playTrapSnap();
                }
                break;
            }
        }
        // Check exit gate win condition
        TileType currentTile = map.getTile((int) Math.floor(x), (int) Math.floor(y));
        if (currentTile == TileType.EXIT_GATE && keysCollected >= map.getKeys().size()) {
            escaped = true;
        }
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getFacingAngle() { return facingAngle; }
    public double getStamina() { return stamina; }
    public int getKeysCollected() { return keysCollected; }
    public boolean isSprinting() { return sprinting; }
    public boolean isExhausted() { return exhausted; }
    public boolean hasEscaped() { return escaped; }
    public boolean isMoving() { return moving; }
    public boolean isAlive() { return alive; }
    public boolean isHiding() {
        return activeHidingSpot != null;
    }
    public boolean isTrapped() { return activeTrap != null; }
    public int getTapsRemaining() { return tapsRemaining; }
    public void kill() { this.alive = false; }
}
