package ca.bcit.comp2522.towerdefence.model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link Game}.
 *
 * <p>The tests avoid hard-coding the reward, damage and starting values, so
 * they keep passing when those numbers are tuned. They use two small maps and
 * {@link Speed#FAST} people: on the small map a fast person crosses the whole
 * path in one tick of one second.
 *
 * <p>With one-second ticks a game plays out like this: tick 1 starts the first
 * wave, tick 2 spawns its people, and tick 3 is the first tick on which they
 * can move.
 *
 * @author Fawaz
 * @version 2026
 */
class GameTest {

    private static final double TICK = 1.0;

    /** Long enough that no test ever reaches it. */
    private static final int NEVER_MS = 1_000_000;

    private static final int FLOOD_SIZE = 1000;


    // ---- helpers ----

    /** A two-tile path, which a fast person crosses in one one-second tick. */
    private static GameMap smallMap() {
        return GameMap.fromWaypoints(2, 1, new int[]{0, 0}, new int[]{1, 0});
    }

    /**
     * A five-tile path, which a fast person needs two one-second ticks to
     * cross: four tiles of walking, more than one tick covers.
     */
    private static GameMap longMap() {
        return GameMap.fromWaypoints(5, 1, new int[]{0, 0}, new int[]{4, 0});
    }

    private static Wave waveOf(final SpawnEntry... entries) {
        return new Wave(List.of(entries));
    }

    /** A wave whose only person spawns so late that tests never see it. */
    private static Wave idleWave() {
        return waveOf(new SpawnEntry(PersonType.ALLY, Speed.NORMAL, 10, NEVER_MS));
    }

    private static SpawnEntry fastEntry(final PersonType type) {
        return new SpawnEntry(type, Speed.FAST, 10, 0);
    }

    private static Game idleGame() {
        return new Game(smallMap(), List.of(idleWave()));
    }

    private static Person fastPerson(final PersonType type, final GameMap map) {
        return new Person(type, 10, Speed.FAST, map);
    }

    private static void tick(final Game game, final int times) {
        for (int i = 0; i < times; i++) {
            game.tick(TICK);
        }
    }


    /** Records everything the game tells its listeners. */
    private static final class RecordingListener implements GameListener {
        private final List<Integer> cashChanges = new ArrayList<>();
        private final List<Integer> healthChanges = new ArrayList<>();
        private int gameOverCount;

        @Override
        public void onCashChanged(final int cash) {
            cashChanges.add(cash);
        }

        @Override
        public void onHealthChanged(final int health) {
            healthChanges.add(health);
        }

        @Override
        public void onGameOver() {
            gameOverCount++;
        }
    }


    /** Kills a person every time it is updated. */
    private static final class KillerEntity extends Entity {
        private final Person target;

        KillerEntity(final Person target) {
            super(0.0, 0.0);
            this.target = target;
        }

        @Override
        public List<Entity> update(final double deltaTime) {
            target.takeDamage(target.getHp());
            return List.of();
        }
    }


    /** Counts how many times it has been updated. */
    private static final class CountingEntity extends Entity {
        private int updates;

        CountingEntity() {
            super(0.0, 0.0);
        }

        @Override
        public List<Entity> update(final double deltaTime) {
            updates++;
            return List.of();
        }
    }


    /** Creates a child entity the first time it is updated. */
    private static final class ParentEntity extends Entity {
        private final Entity child;
        private boolean created;

        ParentEntity(final Entity child) {
            super(0.0, 0.0);
            this.child = child;
        }

        @Override
        public List<Entity> update(final double deltaTime) {
            if (created) {
                return List.of();
            }
            created = true;
            return List.of(child);
        }
    }


    // ---- construction ----

    @Test
    void constructorRejectsNullMap() {
        assertThrows(NullPointerException.class, () -> new Game(null, List.of(idleWave())));
    }

    @Test
    void constructorRejectsNullWaves() {
        assertThrows(NullPointerException.class, () -> new Game(smallMap(), null));
    }

    @Test
    void constructorRejectsEmptyWaves() {
        assertThrows(IllegalArgumentException.class, () -> new Game(smallMap(), List.of()));
    }

    @Test
    void newGameStartsInACleanState() {
        final Game game = idleGame();

        assertEquals(0, game.getWave());
        assertFalse(game.isGameOver());
        assertFalse(game.isVictory());
        assertTrue(game.getEntities().isEmpty());
        assertEquals(0, game.getEnemiesKilled());
        assertEquals(0, game.getAlliesSaved());
        assertEquals(0, game.getMoneyEarned());
        assertTrue(game.getCash() >= 0);
        assertTrue(game.getHealth() > 0);
    }

    @Test
    void getMapReturnsTheMapTheGameWasBuiltWith() {
        final GameMap map = smallMap();

        assertEquals(map, new Game(map, List.of(idleWave())).getMap());
    }

    @Test
    void addEntityRejectsNull() {
        assertThrows(NullPointerException.class, () -> idleGame().addEntity(null));
    }

    @Test
    void addListenerRejectsNull() {
        assertThrows(NullPointerException.class, () -> idleGame().addListener(null));
    }

    @Test
    void addEntityAddsItToTheEntityList() {
        final Game game = idleGame();
        final Person person = fastPerson(PersonType.ALLY, game.getMap());

        game.addEntity(person);

        assertEquals(List.of(person), game.getEntities());
    }

    @Test
    void entityListCannotBeModifiedFromOutside() {
        final Game game = idleGame();
        final Person person = fastPerson(PersonType.ALLY, game.getMap());

        assertThrows(UnsupportedOperationException.class, () -> game.getEntities().add(person));
    }


    // ---- tick: updating and creating entities ----

    @Test
    void tickRejectsNegativeDeltaTime() {
        assertThrows(IllegalArgumentException.class, () -> idleGame().tick(-1.0));
    }

    @Test
    void tickUpdatesEveryEntity() {
        final Game game = idleGame();
        final CountingEntity first = new CountingEntity();
        final CountingEntity second = new CountingEntity();
        game.addEntity(first);
        game.addEntity(second);

        game.tick(TICK);

        assertEquals(1, first.updates);
        assertEquals(1, second.updates);
    }

    @Test
    void entitiesCreatedDuringAnUpdateAreAddedAfterTheLoop() {
        final Game game = idleGame();
        final CountingEntity child = new CountingEntity();
        game.addEntity(new ParentEntity(child));

        game.tick(TICK);

        assertEquals(2, game.getEntities().size());
        assertTrue(game.getEntities().contains(child));
        assertEquals(0, child.updates);

        game.tick(TICK);

        assertEquals(1, child.updates);
    }

    @Test
    void personWhoIsStillWalkingStaysInTheGame() {
        final Game game = idleGame();
        final Person person = fastPerson(PersonType.ALLY, game.getMap());
        game.addEntity(person);

        game.tick(0.1);

        assertEquals(List.of(person), game.getEntities());
        assertFalse(person.hasReachedEnd());
    }


    // ---- people reaching the end ----

    @Test
    void allyReachingTheEndEarnsCashAndIsSaved() {
        final Game game = idleGame();
        final RecordingListener listener = new RecordingListener();
        game.addListener(listener);
        final int cashBefore = game.getCash();
        final int healthBefore = game.getHealth();
        game.addEntity(fastPerson(PersonType.ALLY, game.getMap()));

        game.tick(TICK);

        assertTrue(game.getCash() > cashBefore);
        assertEquals(game.getCash() - cashBefore, game.getMoneyEarned());
        assertEquals(1, game.getAlliesSaved());
        assertEquals(healthBefore, game.getHealth());
        assertEquals(List.of(game.getCash()), listener.cashChanges);
        assertTrue(listener.healthChanges.isEmpty());
        assertTrue(game.getEntities().isEmpty());
    }

    @Test
    void intruderReachingTheEndCostsHealth() {
        final Game game = idleGame();
        final RecordingListener listener = new RecordingListener();
        game.addListener(listener);
        final int cashBefore = game.getCash();
        final int healthBefore = game.getHealth();
        game.addEntity(fastPerson(PersonType.INTRUDER, game.getMap()));

        game.tick(TICK);

        assertTrue(game.getHealth() < healthBefore);
        assertEquals(List.of(game.getHealth()), listener.healthChanges);
        assertEquals(cashBefore, game.getCash());
        assertEquals(0, game.getMoneyEarned());
        assertEquals(0, game.getAlliesSaved());
        assertEquals(0, game.getEnemiesKilled());
        assertTrue(listener.cashChanges.isEmpty());
        assertTrue(game.getEntities().isEmpty());
    }


    // ---- people dying ----

    @Test
    void killedAllyPaysNothingAndCostsNothing() {
        final Game game = idleGame();
        final RecordingListener listener = new RecordingListener();
        game.addListener(listener);
        final int cashBefore = game.getCash();
        final int healthBefore = game.getHealth();
        final Person ally = fastPerson(PersonType.ALLY, game.getMap());
        game.addEntity(ally);
        ally.takeDamage(ally.getHp());

        game.tick(TICK);

        assertTrue(game.getEntities().isEmpty());
        assertEquals(cashBefore, game.getCash());
        assertEquals(healthBefore, game.getHealth());
        assertEquals(0, game.getMoneyEarned());
        assertEquals(0, game.getAlliesSaved());
        assertEquals(0, game.getEnemiesKilled());
        assertTrue(listener.cashChanges.isEmpty());
        assertTrue(listener.healthChanges.isEmpty());
    }

    @Test
    void killedIntruderCountsAsAKillAndCostsNothing() {
        final Game game = idleGame();
        final RecordingListener listener = new RecordingListener();
        game.addListener(listener);
        final int cashBefore = game.getCash();
        final int healthBefore = game.getHealth();
        final Person intruder = fastPerson(PersonType.INTRUDER, game.getMap());
        game.addEntity(intruder);
        intruder.takeDamage(intruder.getHp());

        game.tick(TICK);

        assertTrue(game.getEntities().isEmpty());
        assertEquals(1, game.getEnemiesKilled());
        assertEquals(cashBefore, game.getCash());
        assertEquals(healthBefore, game.getHealth());
        assertTrue(listener.healthChanges.isEmpty());
    }

    @Test
    void intruderKilledOnTheSameTickItArrivesCountsAsAKillNotAnArrival() {
        final Game game = idleGame();
        final int healthBefore = game.getHealth();
        final Person intruder = fastPerson(PersonType.INTRUDER, game.getMap());
        game.addEntity(intruder);
        game.addEntity(new KillerEntity(intruder));

        game.tick(TICK);

        assertTrue(intruder.isDead());
        assertTrue(intruder.hasReachedEnd());
        assertEquals(1, game.getEnemiesKilled());
        assertEquals(healthBefore, game.getHealth());
    }

    @Test
    void allyKilledOnTheSameTickItArrivesPaysNothing() {
        final Game game = idleGame();
        final int cashBefore = game.getCash();
        final Person ally = fastPerson(PersonType.ALLY, game.getMap());
        game.addEntity(ally);
        game.addEntity(new KillerEntity(ally));

        game.tick(TICK);

        assertEquals(0, game.getAlliesSaved());
        assertEquals(cashBefore, game.getCash());
    }


    // ---- waves ----

    @Test
    void firstTickStartsTheFirstWaveButSpawnsNobody() {
        final Game game = new Game(smallMap(), List.of(waveOf(fastEntry(PersonType.ALLY))));

        game.tick(TICK);

        assertEquals(1, game.getWave());
        assertTrue(game.getEntities().isEmpty());
    }

    @Test
    void secondTickSpawnsThePeopleOfTheFirstWave() {
        final Game game = new Game(smallMap(), List.of(waveOf(fastEntry(PersonType.ALLY))));

        tick(game, 2);

        assertEquals(1, game.getEntities().size());
        assertTrue(game.getEntities().get(0) instanceof Person);
    }

    @Test
    void nextWaveDoesNotStartWhileAPersonIsStillWalking() {
        final Game game = new Game(longMap(),
                List.of(waveOf(fastEntry(PersonType.ALLY)), waveOf(fastEntry(PersonType.ALLY))));

        tick(game, 3);

        assertEquals(1, game.getWave());
        assertEquals(1, game.getEntities().size());
    }

    @Test
    void nextWaveStartsOnceThePreviousWaveIsCleared() {
        final Game game = new Game(longMap(),
                List.of(waveOf(fastEntry(PersonType.ALLY)), waveOf(fastEntry(PersonType.ALLY))));

        tick(game, 4);

        assertEquals(2, game.getWave());
        assertEquals(1, game.getAlliesSaved());
        assertFalse(game.isGameOver());
    }


    // ---- winning ----

    @Test
    void clearingEveryWaveWinsTheGame() {
        final Game game = new Game(smallMap(), List.of(waveOf(fastEntry(PersonType.ALLY))));
        final RecordingListener listener = new RecordingListener();
        game.addListener(listener);

        tick(game, 3);

        assertTrue(game.isGameOver());
        assertTrue(game.isVictory());
        assertEquals(1, game.getAlliesSaved());
        assertEquals(1, listener.gameOverCount);
    }

    @Test
    void gameIsNotWonWhilePeopleAreStillOnTheMap() {
        final Game game = new Game(longMap(), List.of(waveOf(fastEntry(PersonType.ALLY))));

        tick(game, 3);

        assertFalse(game.isGameOver());
        assertFalse(game.isVictory());
    }

    @Test
    void tickingAfterTheGameEndsChangesNothing() {
        final Game game = new Game(smallMap(), List.of(waveOf(fastEntry(PersonType.ALLY))));
        final RecordingListener listener = new RecordingListener();
        game.addListener(listener);
        tick(game, 3);
        final int cash = game.getCash();
        final int earned = game.getMoneyEarned();
        final int saved = game.getAlliesSaved();
        final int cashNotifications = listener.cashChanges.size();

        tick(game, 5);

        assertEquals(cash, game.getCash());
        assertEquals(earned, game.getMoneyEarned());
        assertEquals(saved, game.getAlliesSaved());
        assertEquals(cashNotifications, listener.cashChanges.size());
        assertEquals(1, listener.gameOverCount);
        assertTrue(game.getEntities().isEmpty());
    }


    // ---- losing ----

    @Test
    void healthRunningOutLosesTheGame() {
        final List<SpawnEntry> flood = new ArrayList<>();
        for (int i = 0; i < FLOOD_SIZE; i++) {
            flood.add(fastEntry(PersonType.INTRUDER));
        }
        final Game game = new Game(smallMap(), List.of(new Wave(flood)));
        final RecordingListener listener = new RecordingListener();
        game.addListener(listener);

        tick(game, 3);

        assertTrue(game.isGameOver());
        assertFalse(game.isVictory());
        assertEquals(0, game.getHealth());
        assertEquals(1, listener.gameOverCount);
    }

    @Test
    void healthNeverGoesBelowZero() {
        final List<SpawnEntry> flood = new ArrayList<>();
        for (int i = 0; i < FLOOD_SIZE; i++) {
            flood.add(fastEntry(PersonType.INTRUDER));
        }
        final Game game = new Game(smallMap(), List.of(new Wave(flood)));
        final RecordingListener listener = new RecordingListener();
        game.addListener(listener);

        tick(game, 3);

        for (final int reported : listener.healthChanges) {
            assertTrue(reported >= 0);
        }
    }

    @Test
    void lossTakesPriorityOverVictoryOnTheSameTick() {
        final List<SpawnEntry> flood = new ArrayList<>();
        for (int i = 0; i < FLOOD_SIZE; i++) {
            flood.add(fastEntry(PersonType.INTRUDER));
        }
        final Game game = new Game(smallMap(), List.of(new Wave(flood)));

        tick(game, 3);

        assertTrue(game.getEntities().isEmpty());
        assertFalse(game.isVictory());
    }
}
