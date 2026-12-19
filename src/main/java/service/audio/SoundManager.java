package service.audio;

import javafx.scene.media.AudioClip;

import java.net.URL;

public class SoundManager {
    private final AudioClip alertSound;
    private final AudioClip keyPickupSound;
    private final AudioClip doorOpenSound;
    private final AudioClip heartbeatSound;
    private final AudioClip trapSnapSound;

    private double heartbeatTimer = 0.0;
    private double heartbeatPulse = 0.0;

    public SoundManager() {
        this.alertSound = loadClip("/sounds/stalker_alert.wav", 0.9);
        this.keyPickupSound = loadClip("/sounds/pickup_key.wav", 0.80);
        this.doorOpenSound = loadClip("/sounds/door_open.wav", 0.7);
        this.heartbeatSound = loadClip("/sounds/heartbeat.wav", 1.0);
        this.trapSnapSound = loadClip("/sounds/bear_trap.wav", 0.90);
    }
    private AudioClip loadClip(String resourcePath, double volume) {
        URL url = getClass().getResource(resourcePath);
        if (url != null) {
            AudioClip clip = new AudioClip(url.toExternalForm());
            clip.setVolume(volume);
            return clip;
        }
        System.err.println("Could not load sound: " + resourcePath);
        return null;
    }
    public void updateHeartbeat(double deltaTime, double nearestStalkerDist) {

        heartbeatPulse = Math.max(0.0, heartbeatPulse - (deltaTime / 0.35));

        // Strictly silent & reset outside 6.0 tiles
        if (heartbeatSound == null || nearestStalkerDist > config.GameConstants.HEARTBEAT_MAX_RANGE) {
            heartbeatTimer = 0.0;
            if (heartbeatSound != null && heartbeatSound.isPlaying()) {
                heartbeatSound.stop();
            }
            return;
        }

        // Normalize distance from 0.0 (at 6.0 tiles) to 1.0 (at <= 1.2 tiles)
        double span = config.GameConstants.HEARTBEAT_MAX_RANGE - config.GameConstants.HEARTBEAT_MIN_RANGE;
        double clampedDist = Math.max(config.GameConstants.HEARTBEAT_MIN_RANGE, nearestStalkerDist);
        double intensity = 1.0 - ((clampedDist - config.GameConstants.HEARTBEAT_MIN_RANGE) / span);

        // Faster tempo and louder volume as intensity approaches 1.0
        double interval = config.GameConstants.HEARTBEAT_SLOW_INTERVAL
                - intensity * (config.GameConstants.HEARTBEAT_SLOW_INTERVAL - config.GameConstants.HEARTBEAT_FAST_INTERVAL);
        double volume = 0.25 + (0.75 * intensity); // 25% volume at 6 tiles -> 100% up close

        heartbeatTimer -= deltaTime;
        if (heartbeatTimer <= 0.0) {
            heartbeatSound.stop(); // Prevents overlapping audio if heartbeat.wav is longer than the interval
            heartbeatSound.play(volume);
            heartbeatPulse = 1.0;
            heartbeatTimer = interval;
        }
    }
    public double getHeartbeatPulse() {
        return heartbeatPulse;
    }
    public void playStalkerSpot() {
        if (alertSound != null && !alertSound.isPlaying()) {
            alertSound.play();
        }
    }
    public void playStalkerHear() {
        if (alertSound != null && !alertSound.isPlaying()) {
            alertSound.play();
        }
    }
    public void playKeyPickup() {
        if (keyPickupSound != null) {
            keyPickupSound.play(); // Allows rapid overlapping pickups if two keys are close
        }
    }
    public void playDoorOpen() {
        if (doorOpenSound != null && !doorOpenSound.isPlaying()) {
            doorOpenSound.play();
        }
    }
    public void playTrapSnap() {
        if (trapSnapSound != null) {
            trapSnapSound.stop();
            trapSnapSound.play();
        }
    }
    public void stopAllSounds() {
        heartbeatTimer = 0.0;
        heartbeatPulse = 0.0;
        if (heartbeatSound != null) heartbeatSound.stop();
        if (alertSound != null) alertSound.stop();
        if (keyPickupSound != null) keyPickupSound.stop();
        if (doorOpenSound != null) doorOpenSound.stop();
        if (trapSnapSound != null) trapSnapSound.stop();
    }

}
