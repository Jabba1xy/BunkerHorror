package ui;

import javafx.scene.Scene;
import javafx.scene.input.KeyCode;

import java.util.HashSet;
import java.util.Set;

public class InputHandler {
    private final Set<KeyCode> activeKeys = new HashSet<>();
    private double zoom = config.GameConstants.DEFAULT_ZOOM;
    private double mouseX;
    private double mouseY;
    private boolean mouseClicked = false;

    public void attach(Scene scene) {
        scene.setOnKeyPressed(e -> activeKeys.add(e.getCode()));
        scene.setOnKeyReleased(e -> activeKeys.remove(e.getCode()));
        scene.setOnMouseMoved(e -> {
            mouseX = e.getX();
            mouseY = e.getY();
        });
        scene.setOnMouseDragged(e -> {
            mouseX = e.getX();
            mouseY = e.getY();
        });
        scene.setOnScroll(e -> {
            if (e.getDeltaY() > 0) {
                zoom = Math.min(config.GameConstants.MAX_ZOOM, zoom + config.GameConstants.ZOOM_STEP);
            } else if (e.getDeltaY() < 0) {
                zoom = Math.max(config.GameConstants.MIN_ZOOM, zoom - config.GameConstants.ZOOM_STEP);
            }
        });
        scene.setOnMousePressed(e -> {
            if (e.isPrimaryButtonDown()) {
                mouseX = e.getX();
                mouseY = e.getY();
                mouseClicked = true;
            }
        });
    }

    public boolean isPressed(KeyCode code) {
        return activeKeys.contains(code);
    }
    public boolean isUp() {
        return isPressed(KeyCode.W) || isPressed(KeyCode.UP);
    }
    public boolean isDown() {
        return isPressed(KeyCode.S) || isPressed(KeyCode.DOWN);
    }
    public boolean isLeft() {
        return isPressed(KeyCode.A) || isPressed(KeyCode.LEFT);
    }
    public boolean isRight() {
        return isPressed(KeyCode.D) || isPressed(KeyCode.RIGHT);
    }
    public boolean isSprinting() {
        return isPressed(KeyCode.SHIFT);
    }
    public boolean consumeClick() {
        if (mouseClicked) {
            mouseClicked = false;
            return true;
        }
        return false;
    }
    public double getMouseX() { return mouseX; }
    public double getMouseY() { return mouseY; }
    public double getZoom() { return zoom; }

}
