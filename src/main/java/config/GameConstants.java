package config;

public final class GameConstants {
    private GameConstants() {}

    public static final int TILE_SIZE = 32;
    public static final int SCREEN_WIDTH = 1280;
    public static final int SCREEN_HEIGHT = 720;

    //Player settings
    public static final double PLAYER_WALK_SPEED = 4.2;   // tiles per second
    public static final double PLAYER_SPRINT_SPEED = 8.0; // tiles per second
    public static final double PLAYER_RADIUS = 0.28;      // hitbox radius in tiles
    public static final double EXHAUSTION_DELAY_SECONDS = 2.5;

    // Stalker settings
    public static final double STALKER_RADIUS = 0.32;
    public static final double STALKER_PATROL_SPEED = 2.6;
    public static final double STALKER_INVESTIGATE_SPEED = 3.8;
    public static final double STALKER_HUNT_SPEED = 5.1;      // Faster than walking, slower than sprinting
    public static final double STALKER_VISION_RANGE = 11.0;   // Tiles
    public static final double SPRINT_NOISE_RADIUS = 13.0;    // Tiles

    // Stalker escalation per collected key card
    public static final double STALKER_BASE_SPEED_MULTIPLIER = 0.50; // Starts at 50% speed with 0 keys
    public static final double STALKER_MAX_SPEED_MULTIPLIER = 1.50;
    public static final double STALKER_SPEED_BOOST_PER_KEY = 0.10;  // +10% speed per key
    public static final double STALKER_VISION_BOOST_PER_KEY = 1.5;  // +1.5 tiles vision range per key
    public static final double STALKER_HEARING_BOOST_PER_KEY = 1.5; // +1.5 tiles hearing range per key

    // Camera zoom settings
    public static final double DEFAULT_ZOOM = 1.0;
    public static final double MIN_ZOOM = 0.75;   // Zoom out slightly to scout hallways
    public static final double MAX_ZOOM = 1.50;   // Zoom in closer
    public static final double ZOOM_STEP = 0.08;  // Zoom change per scroll notch

    // Proximity heartbeat settings
    public static final double HEARTBEAT_MAX_RANGE = 6.0;    // Distance (in tiles) where heartbeat starts
    public static final double HEARTBEAT_MIN_RANGE = 1.5;     // Distance (in tiles) at max panic speed/volume
    public static final double HEARTBEAT_SLOW_INTERVAL = 1.0; // Seconds between beats at edge of range
    public static final double HEARTBEAT_FAST_INTERVAL = 0.3; // Seconds between beats when right next to you

    // Shared button bounds so GameRenderer and BunkerHorrorApp use exact same coordinates
    public static final double PAUSE_BTN_WIDTH = 280;
    public static final double PAUSE_BTN_HEIGHT = 48;
    public static final double RESUME_BTN_Y = 330;
    public static final double EXIT_MENU_BTN_Y = 396;

    // Stalker trap settings
    public static final int MIN_TRAP_LEVEL = 5;              // Stalkers place traps on Floor 5+
    public static final int MAX_ACTIVE_TRAPS = 10;            // Max 5 traps on the floor at once
    public static final double TRAP_RADIUS = 0.35;           // Trigger radius in tiles
    public static final double TRAP_PLACE_MIN_COOLDOWN = 10.0; // Min seconds between trap drops
    public static final double TRAP_PLACE_MAX_COOLDOWN = 30.0; // Max seconds between trap drops
    public static final int TRAP_TAPS_TO_ESCAPE = 8;         // Number of SPACE taps needed to break free
}
