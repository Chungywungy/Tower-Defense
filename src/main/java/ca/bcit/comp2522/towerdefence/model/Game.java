package ca.bcit.comp2522.towerdefence.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * The state and rules of one run of the game.
 *
 * <p>{@code Game} owns the map, the player's cash and health, the stats, the
 * wave spawner, and a single list of every tower, person and projectile. It
 * tells the UI about changes through {@link GameListener} and never uses
 * JavaFX itself.
 *
 * <p>Towers are aimed by hand. The player points an attack tower at a spot
 * with {@link #setAim(Tower, double, double)} and holds its trigger with
 * {@link #setFiring(Tower, boolean)}. Scan towers need no orders: every tick
 * they reveal the people near them before any other tower acts.
 *
 * @author Fawaz
 * @version 2026
 */
public final class Game implements GameState {

    private static final int STARTING_CASH = 100;
    private static final int STARTING_HEALTH = 100;
    private static final int ALLY_REWARD = 20;
    private static final int INTRUDER_DAMAGE = 5;

    private final GameMap map;
    private final WaveSpawner spawner;
    private final List<Entity> entities;
    private final List<GameListener> listeners;

    private int cash;
    private int health;
    private int enemiesKilled;
    private int alliesSaved;
    private int moneyEarned;
    private boolean gameOver;
    private boolean victory;

    /**
     * Constructs a new game on the given map that plays the given waves.
     *
     * @param map   the map the game is played on; must not be null
     * @param waves the waves to play, in order; must not be null or empty
     * @throws IllegalArgumentException if waves is empty
     * @throws NullPointerException     if map, waves, or a wave in it is null
     */
    public Game(final GameMap map, final List<Wave> waves) {
        this.map = Objects.requireNonNull(map, "map must not be null");
        this.spawner = new WaveSpawner(waves, map);
        this.entities = new ArrayList<>();
        this.listeners = new ArrayList<>();
        this.cash = STARTING_CASH;
        this.health = STARTING_HEALTH;
    }

    /**
     * Rebuilds a saved run so it can carry on.
     *
     * <p>The player gets back their cash, health and counts, and the towers
     * are put back where they were, at their saved level and active setting,
     * without being paid for again. They start unaimed. The saved wave
     * restarts from its beginning on the first tick.
     *
     * @param map   the map the run was played on; must not be null
     * @param waves the waves to play, in order; must not be null or empty
     * @param state the saved run; must not be null
     * @return the rebuilt game
     * @throws IllegalArgumentException if the saved run doesn't fit the map or
     *                                  waves: a wave past the last one, or a
     *                                  tower outside the map, on the path, or
     *                                  on the same tile as another
     * @throws NullPointerException     if any argument is null
     */
    public static Game resume(final GameMap map, final List<Wave> waves, final RunState state) {
        Objects.requireNonNull(state, "state must not be null");
        final Game game = new Game(map, waves);
        game.spawner.resumeAt(state.wave());
        game.cash = state.cash();
        game.health = state.health();
        game.enemiesKilled = state.enemiesKilled();
        game.alliesSaved = state.alliesSaved();
        game.moneyEarned = state.moneyEarned();

        for (final RunState.TowerState saved : state.towers()) {
            final Tile tile = map.getTile(saved.x(), saved.y());
            if (!tile.isBuildable()) {
                throw new IllegalArgumentException("a tower is on the path at " + tile);
            }
            if (tile.isOccupied()) {
                throw new IllegalArgumentException("two towers share " + tile);
            }
            final Tower tower = game.createTower(saved.type(), tile);
            for (int level = 1; level < saved.level(); level++) {
                tower.upgrade();
            }
            tower.setActive(saved.active());
            tile.setOccupied(true);
            game.entities.add(tower);
        }
        return game;
    }

    /**
     * Returns the current cash the player holds.
     *
     * @return the current cash the player holds, never negative
     */
    @Override
    public int getCash() {
        return cash;
    }

    /**
     * Returns the current health of the player.
     *
     * @return the current health of the player, never negative
     */
    @Override
    public int getHealth() {
        return health;
    }

    /**
     * Returns the number of allies a player has saved.
     *
     * @return the number of allies a player has saved, never negative
     */
    @Override
    public int getAlliesSaved() {
        return alliesSaved;
    }

    /**
     * Returns the amount of money earned since this game began.
     *
     * @return the total money earned, never negative
     */
    @Override
    public int getMoneyEarned() {
        return moneyEarned;
    }

    /**
     * Returns the number of intruders killed.
     *
     * @return the number of intruders killed, never negative
     */
    @Override
    public int getEnemiesKilled() {
        return enemiesKilled;
    }

    /**
     * Returns whether the game has ended.
     *
     * @return true if the game has ended, whether the player won or lost
     */
    @Override
    public boolean isGameOver() {
        return gameOver;
    }

    /**
     * Returns whether the game has been won.
     *
     * @return true if the game ended because every wave was cleared
     */
    @Override
    public boolean isVictory() {
        return victory;
    }

    /**
     * Returns the number of the wave being played.
     *
     * @return the number of the wave being played, or 0 if no wave has started yet
     */
    @Override
    public int getWave() {
        return spawner.getWaveNumber();
    }

    /**
     * Returns how many waves the game has in total.
     *
     * @return the total number of waves, always positive
     */
    @Override
    public int getWaveCount() {
        return spawner.getWaveCount();
    }

    @Override
    public boolean isBetweenWaves() {
        return false;
    }

    /**
     * Returns the grid of tiles the game is played on.
     *
     * @return the grid of tiles the game is played on
     */
    @Override
    public GameMap getMap() {
        return map;
    }

    /**
     * Registers a listener to be told when the player's cash or health changes
     * or the game ends.
     *
     * @param listener the listener to register; must not be null
     * @throws NullPointerException if listener is null
     */
    @Override
    public void addListener(final GameListener listener) {
        listeners.add(Objects.requireNonNull(listener, "listener must not be null"));
    }

    /**
     * Adds an entity to the game. The entity is updated on every tick from then on.
     *
     * @param entity the tower, person or projectile to add; must not be null
     * @throws NullPointerException if entity is null
     */
    public void addEntity(final Entity entity) {
        entities.add(Objects.requireNonNull(entity, "entity must not be null"));
    }

    /**
     * Returns an unmodifiable view of the entities.
     *
     * @return an unmodifiable view of the entities; it reflects entities added later
     */
    @Override
    public List<Entity> getEntities() {
        return Collections.unmodifiableList(entities);
    }

    /**
     * Returns whether a tower of the given type can be built on a tile, and if
     * not, why not. Nothing changes.
     *
     * <p>The reasons are checked in this order, and the first that applies is
     * returned: the game is over, the tile is not buildable, the tile is
     * occupied, the player cannot afford the tower.
     *
     * @param type the kind of tower to build; must not be null
     * @param tile the tile to build on; only its position is used, so any tile
     *             with the same coordinates as one on the map will do; must not be null
     * @return {@link PlacementResult#OK} if the tower can be built, otherwise
     *         the reason it cannot; never null
     * @throws IllegalArgumentException if the tile is outside the map
     * @throws NullPointerException     if type or tile is null
     */
    public PlacementResult canPlace(final TowerType type, final Tile tile) {
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(tile, "tile must not be null");
        final Tile mapTile = map.getTile(tile.getX(), tile.getY());

        final PlacementResult result;
        if (gameOver) {
            result = PlacementResult.GAME_OVER;
        } else if (!mapTile.isBuildable()) {
            result = PlacementResult.NOT_BUILDABLE;
        } else if (mapTile.isOccupied()) {
            result = PlacementResult.OCCUPIED;
        } else if (cash < getTowerPrice(type)) {
            result = PlacementResult.CANT_AFFORD;
        } else {
            result = PlacementResult.OK;
        }
        return result;
    }

    /**
     * Builds a tower of the given type on a tile, if the player can have it.
     *
     * <p>The tower is built only when {@link #canPlace(TowerType, Tile)}
     * returns {@link PlacementResult#OK}. When it succeeds, the tower's price
     * is taken from the player's cash (without touching the money earned
     * total), the tile becomes occupied, and the tower joins the game. Nothing
     * changes when it fails.
     *
     * @param type the kind of tower to build; must not be null
     * @param tile the tile to build on; only its position is used, so any tile
     *             with the same coordinates as one on the map will do; must not be null
     * @return true if the tower was built, false if the tile is not buildable or is
     *         occupied, the player cannot afford it, or the game is over
     * @throws IllegalArgumentException if the tile is outside the map
     * @throws NullPointerException     if type or tile is null
     */
    public boolean placeTower(final TowerType type, final Tile tile) {
        if (canPlace(type, tile) != PlacementResult.OK) {
            return false;
        }

        final Tile mapTile = map.getTile(tile.getX(), tile.getY());
        final Tower tower = createTower(type, mapTile);
        spend(tower.getPrice());
        mapTile.setOccupied(true);
        entities.add(tower);
        return true;
    }

    /**
     * Returns what a new tower of the given type costs to build.
     *
     * @param type the kind of tower; must not be null
     * @return the tower's price, never negative
     * @throws NullPointerException if type is null
     */
    @Override
    public int getTowerPrice(final TowerType type) {
        Objects.requireNonNull(type, "type must not be null");
        return createTower(type, map.getStartTile()).getPrice();
    }

    /**
     * Upgrades a tower by one level, if the player can pay for it.
     *
     * @param tower the tower to upgrade; must be in this game
     * @return true if the tower was upgraded, false if it is already at its maximum
     *         level, the player cannot afford the upgrade, or the game is over
     * @throws IllegalArgumentException if the tower is not in this game
     * @throws NullPointerException     if tower is null
     */
    public boolean upgradeTower(final Tower tower) {
        requireTowerInGame(tower);
        if (gameOver || !tower.canUpgrade()) {
            return false;
        }

        final int price = tower.getUpgradePrice();
        if (cash < price) {
            return false;
        }

        spend(price);
        tower.upgrade();
        return true;
    }

    /**
     * Points a tower at a spot on the map.
     *
     * @param tower the tower to aim; must be in this game
     * @param x     the aim point's x position, in tile units; must be finite
     * @param y     the aim point's y position, in tile units; must be finite
     * @throws IllegalArgumentException if the tower is not in this game, or x or y is not finite
     * @throws NullPointerException     if tower is null
     */
    public void setAim(final Tower tower, final double x, final double y) {
        requireTowerInGame(tower);
        tower.setAim(x, y);
    }

    /**
     * Holds or releases a tower's trigger.
     *
     * @param tower  the tower; must be in this game
     * @param firing true to hold the trigger, false to release it
     * @throws IllegalArgumentException if the tower is not in this game
     * @throws NullPointerException     if tower is null
     */
    public void setFiring(final Tower tower, final boolean firing) {
        requireTowerInGame(tower);
        tower.setFiring(firing);
    }

    /**
     * Turns a tower's firing on or off.
     *
     * @param tower  the tower to switch; must be in this game
     * @param active true to let the tower act, false to hold it
     * @throws IllegalArgumentException if the tower is not in this game
     * @throws NullPointerException     if tower is null
     */
    public void setActive(final Tower tower, final boolean active) {
        requireTowerInGame(tower);
        tower.setActive(active);
    }

    /**
     * Advances the game by the given amount of time.
     *
     * <p>Every tower and projectile is first given the people currently on the
     * map, and then every scan tower marks the people it can see (the scan
     * step), so the other towers act on up-to-date identities. People spawned
     * by the wave spawner and entities created by other entities (such as
     * shells) are added after every entity has been updated, never during the
     * loop. Afterwards it reports the tick's shots to the listeners, removes
     * people who have died or reached the end and applies their rewards and
     * damage, and removes shells that have exploded, reporting each
     * explosion. Then it starts the next wave when the current one is
     * cleared, and ends the game when health hits zero or every wave is
     * cleared. Does nothing once the game is over.
     *
     * @param deltaTime the time since the last tick, in seconds; must not be negative
     * @throws IllegalArgumentException if deltaTime is negative or not a finite number
     */
    public void tick(final double deltaTime) {
        if (gameOver) {
            return;
        }
        final List<Person> spawned = spawner.update(deltaTime);
        givePeopleToEntities();
        scanPeople();

        final List<Entity> created = new ArrayList<>();
        for (final Entity entity : entities) {
            created.addAll(entity.update(deltaTime));
        }

        entities.addAll(spawned);
        entities.addAll(created);
        reportShots();
        resolvePeople();
        removeFinishedProjectiles();

        if (health <= 0) {
            endGame(false);
        } else {
            advanceWaves();
        }
    }

    private List<Person> people() {
        return entities.stream()
                .filter(Person.class::isInstance)
                .map(Person.class::cast)
                .toList();
    }

    private void givePeopleToEntities() {
        final List<Person> people = people();
        for (final Entity entity : entities) {
            if (entity instanceof Tower tower) {
                tower.setTargets(people);
            } else if (entity instanceof Projectile projectile) {
                projectile.setPeople(people);
            }
        }
    }

    /**
     * The scan step: every scan tower marks the people it can see, before any
     * tower acts, so a tower can act on someone the tick they are first seen.
     */
    private void scanPeople() {
        final List<Person> people = people();
        for (final Entity entity : entities) {
            if (entity instanceof ScanTower scanner) {
                scanner.scan(people);
            }
        }
    }

    /**
     * Passes every precision shot fired this tick on to the listeners.
     */
    private void reportShots() {
        final List<Shot> shots = new ArrayList<>();
        for (final Entity entity : entities) {
            if (entity instanceof AttackTower tower) {
                shots.addAll(tower.takeShots());
            }
        }
        for (final Shot shot : shots) {
            notifyListeners(listener -> listener.onShot(shot));
        }
    }

    /**
     * Removes the shells that exploded this tick, reporting each explosion to the listeners.
     */
    private void removeFinishedProjectiles() {
        final List<Projectile> exploded = entities.stream()
                .filter(Projectile.class::isInstance)
                .map(Projectile.class::cast)
                .filter(Projectile::isDone)
                .toList();
        entities.removeAll(exploded);
        for (final Projectile shell : exploded) {
            final Explosion explosion = new Explosion(shell.getX(), shell.getY(), shell.getBlastRadius());
            notifyListeners(listener -> listener.onExplosion(explosion));
        }
    }

    private void advanceWaves() {
        if (spawner.getWaveNumber() > 0 && !spawner.isWaveFullySpawned()) {
            return;
        }
        if (!people().isEmpty()) {
            return;
        }
        if (spawner.hasMoreWaves()) {
            spawner.startNextWave();
            final int wave = spawner.getWaveNumber();
            notifyListeners(listener -> listener.onWaveStarted(wave));
        } else {
            endGame(true);
        }
    }

    private void endGame(final boolean won) {
        gameOver = true;
        victory = won;
        notifyListeners(GameListener::onGameOver);
    }

    private void resolvePeople() {
        final List<Person> finished = people().stream()
                .filter(person -> person.isDead() || person.hasReachedEnd())
                .toList();

        for (final Person person : finished) {
            if (person.isDead()) {
                handleDeath(person);
            } else {
                handleArrival(person);
            }
        }
        entities.removeAll(finished);
    }

    private void handleArrival(final Person person) {
        if (person.getType() == PersonType.ALLY) {
            alliesSaved++;
            earn(ALLY_REWARD);
        } else {
            loseHealth(INTRUDER_DAMAGE);
        }
    }

    private void handleDeath(final Person person) {
        if (person.getType() == PersonType.INTRUDER) {
            enemiesKilled++;
        }
    }

    private void loseHealth(final int amount) {
        health = Math.max(0, health - amount);
        notifyListeners(listener -> listener.onHealthChanged(health));
    }

    private void earn(final int amount) {
        cash += amount;
        moneyEarned += amount;
        notifyListeners(listener -> listener.onCashChanged(cash));
    }

    private void spend(final int amount) {
        cash -= amount;
        notifyListeners(listener -> listener.onCashChanged(cash));
    }

    private void notifyListeners(final Consumer<GameListener> action) {
        for (final GameListener listener : List.copyOf(listeners)) {
            action.accept(listener);
        }
    }

    private Tower createTower(final TowerType type, final Tile tile) {
        return switch (type) {
            case ATTACKER -> new AttackTower(tile);
            case SCANNER -> new ScanTower(tile);
        };
    }

    private void requireTowerInGame(final Tower tower) {
        Objects.requireNonNull(tower, "tower must not be null");
        if (!entities.contains(tower)) {
            throw new IllegalArgumentException("That tower is not in this game.");
        }
    }
}