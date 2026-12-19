package domain.model;

import config.GameConstants;
import domain.enums.StalkerState;
import service.ai.AStarPathfinder;
import service.audio.SoundManager;
import service.perception.LineOfSight;

import java.util.List;
import java.util.Random;

public class Stalker {
    private double x;
    private double y;
    private StalkerState state = StalkerState.PATROL;
    private List<GridPoint> currentPath = List.of();
    private double repathTimer = 0.0;
    private double searchTimer = 0.0;
    private double alertSoundCooldown = 0.0;
    private double trapCooldown;
    private SoundManager soundManager;


    private final AStarPathfinder pathfinder;
    private final Random random;

    public Stalker(double startX, double startY, AStarPathfinder pathfinder, Random random, SoundManager soundManager) {
        this.x = startX;
        this.y = startY;
        this.pathfinder = pathfinder;
        this.random = random;
        this.soundManager = soundManager;
        this.trapCooldown = random.nextDouble(
                GameConstants.TRAP_PLACE_MIN_COOLDOWN,
                GameConstants.TRAP_PLACE_MAX_COOLDOWN
        );
    }

    public void update(double deltaTime, BunkerMap map, Player player, int currentLevel) {
        repathTimer -= deltaTime;

        int keys = player.getKeysCollected();
        double speedMultiplier = Math.min(
                GameConstants.STALKER_MAX_SPEED_MULTIPLIER,
                GameConstants.STALKER_BASE_SPEED_MULTIPLIER + (keys * GameConstants.STALKER_SPEED_BOOST_PER_KEY)
        );
        double effectiveVision = GameConstants.STALKER_VISION_RANGE + (keys * GameConstants.STALKER_VISION_BOOST_PER_KEY);
        double hearingBonus = keys * GameConstants.STALKER_HEARING_BOOST_PER_KEY;

        boolean rawLineOfSight = LineOfSight.hasLineOfSight(
                map, x, y, player.getX(), player.getY(), effectiveVision
        );
        // Hiding hides you completely, UNLESS the Stalker already had eyes on you in HUNT state
        boolean canSeePlayer = rawLineOfSight && (!player.isHiding() || state == StalkerState.HUNT);

        double distToPlayer = Math.hypot(player.getX() - x, player.getY() - y);

        boolean makingLoudNoise = !player.isHiding() && (player.isSprinting() || player.isTrapped());
        double noiseRadius = makingLoudNoise
                ? GameConstants.SPRINT_NOISE_RADIUS + hearingBonus
                : 0.0;
        boolean hearsPlayer = distToPlayer <= noiseRadius;

        alertSoundCooldown = Math.max(0.0, alertSoundCooldown - deltaTime);
        StalkerState previousState = state;

        // State Transitions
        if (canSeePlayer) {
            state = StalkerState.HUNT;
            searchTimer = 4.0;
            if (previousState != StalkerState.HUNT && alertSoundCooldown <= 0.0) {
                soundManager.playStalkerSpot();
                alertSoundCooldown = 3.0; // Prevents rapid re-triggering around corners
            }
            if (repathTimer <= 0) {
                setPathTo(map, player.getX(), player.getY());
                repathTimer = 0.25;
            }
        } else if (hearsPlayer) {
            // If it was hunting and lost sight, switch to INVESTIGATE (or keep pursuing the sound)
            state = StalkerState.INVESTIGATE;
            searchTimer = 4.0;
            if (previousState == StalkerState.PATROL && alertSoundCooldown <= 0.0) {
                soundManager.playStalkerHear();
                alertSoundCooldown = 3.0;
            }
            if (repathTimer <= 0) {
                setPathTo(map, player.getX(), player.getY());
                repathTimer = 0.35;
            }
        } else if (state == StalkerState.HUNT || state == StalkerState.INVESTIGATE) {
            searchTimer -= deltaTime;
            if (currentPath.isEmpty()) {
                if (searchTimer > 0) {
                    // Pick a random nearby walkable tile within 4 tiles to "check around the corner"
                    int rx = (int) Math.floor(x) + random.nextInt(-4, 5);
                    int ry = (int) Math.floor(y) + random.nextInt(-4, 5);
                    if (map.getTile(rx, ry).isWalkable()) {
                        setPathTo(map, rx + 0.5, ry + 0.5);
                    }
                } else {
                    state = StalkerState.PATROL;
                }
            }
        }

        // Pick a random room to patrol when idle
        if (state == StalkerState.PATROL && currentPath.isEmpty()) {
            List<Room> rooms = map.getRooms();
            Room targetRoom = rooms.get(random.nextInt(rooms.size()));
            setPathTo(map, targetRoom.centerX() + 0.5, targetRoom.centerY() + 0.5);
        }

        // Move along current path (gets 10% faster per collected keycard)
        double baseSpeed = switch (state) {
            case PATROL -> GameConstants.STALKER_PATROL_SPEED;
            case INVESTIGATE -> GameConstants.STALKER_INVESTIGATE_SPEED;
            case HUNT -> GameConstants.STALKER_HUNT_SPEED;
        };
        followPath(deltaTime, baseSpeed * speedMultiplier);

        // Catch check
        if (distToPlayer < (GameConstants.PLAYER_RADIUS + GameConstants.STALKER_RADIUS) * 0.85) {
            player.kill();
        }

        //  Placing trap
        if (currentLevel >= GameConstants.MIN_TRAP_LEVEL) {
            trapCooldown = Math.max(0.0, trapCooldown - deltaTime);
            if (state == StalkerState.PATROL && trapCooldown <= 0.0 && map.canPlaceTrapAt(x, y)) {
                map.addTrap(new Trap(x, y));
                trapCooldown = random.nextDouble(
                        GameConstants.TRAP_PLACE_MIN_COOLDOWN,
                        GameConstants.TRAP_PLACE_MAX_COOLDOWN
                );
            }
        }

    }

    private void setPathTo(BunkerMap map, double targetX, double targetY) {
        GridPoint start = new GridPoint((int) Math.floor(x), (int) Math.floor(y));
        GridPoint goal = new GridPoint((int) Math.floor(targetX), (int) Math.floor(targetY));
        currentPath = pathfinder.findPath(map, start, goal);
    }

    private void followPath(double deltaTime, double speed) {
        if (currentPath.isEmpty()) return;

        GridPoint next = currentPath.get(0);
        double targetX = next.centerX();
        double targetY = next.centerY();

        double dx = targetX - x;
        double dy = targetY - y;
        double dist = Math.hypot(dx, dy);

        if (dist < 0.08) {
            x = targetX;
            y = targetY;
            currentPath = currentPath.subList(1, currentPath.size());
            return;
        }

        double step = Math.min(dist, speed * deltaTime);
        x += (dx / dist) * step;
        y += (dy / dist) * step;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public StalkerState getState() { return state; }
}
