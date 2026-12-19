package ca.bcit.comp2522.towerdefence.model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the tower side of {@link Game}: building and upgrading towers,
 * aiming and firing them, and how towers and shells take part in a tick.
 *
 * <p>Most tests use a straight path along row 0, from (0, 0) to (9, 0), with
 * the rows below it buildable. An attack tower on tile (2, 1) stands at
 * (2.5, 1.5), and a person added by hand starts at (0.5, 0.5), about 2.24
 * tiles away and inside the default range of 2.5, so a tower aimed at
 * (0.5, 0.5) hits a newly added person on its first tick. Their single wave spawns so late that no test
 * ever sees it, so the game never ends on its own and people are added by
 * hand. The tests read prices from the towers rather than hard-coding them,
 * so they keep passing when the numbers are tuned.
 *
 * @author Fawaz
 * @version 2026
 */
class GameTowerTest {

    private static final double TICK = 0.1;
    private static final int MAX_TICKS = 100;
    private static final int NEVER_MS = 1_000_000;

    private final GameMap map = GameMap.fromWaypoints(10, 3, new int[]{0, 0}, new int[]{9, 0});
    private final Game game = new Game(map,
            List.of(new Wave(List.of(new SpawnEntry(PersonType.ALLY, Speed.NORMAL, 10, NEVER_MS)))));


    // ---- helpers ----

    /** Records the cash values, shots and explosions the game reports. */
    private static final class CashListener implements GameListener {
        private final List<Integer> cashChanges = new ArrayList<>();
        private final List<Shot> shots = new ArrayList<>();
        private final List<Explosion> explosions = new ArrayList<>();

        @Override
        public void onCashChanged(final int cash) {
            cashChanges.add(cash);
        }

        @Override
        public void onHealthChanged(final int health) {
            // not needed here
        }

        @Override
        public void onGameOver() {
            // not needed here
        }

        @Override
        public void onShot(final Shot shot) {
            shots.add(shot);
        }

        @Override
        public void onExplosion(final Explosion explosion) {
            explosions.add(explosion);
        }
    }

    private Tower towerOn(final int x, final int y) {
        return game.getEntities().stream()
                .filter(Tower.class::isInstance)
                .map(Tower.class::cast)
                .filter(tower -> tower.getX() == GameMap.centerX(map.getTile(x, y))
                        && tower.getY() == GameMap.centerY(map.getTile(x, y)))
                .findFirst()
                .orElseThrow();
    }

    private Tower placeAttacker(final int x, final int y) {
        assertTrue(game.placeTower(TowerType.ATTACKER, map.getTile(x, y)));
        return towerOn(x, y);
    }

    /** Builds attack towers on row 2 until the player can no longer afford one. */
    private void spendAllCash() {
        for (int x = 0; x < map.getWidth(); x++) {
            if (!game.placeTower(TowerType.ATTACKER, map.getTile(x, 2))) {
                return;
            }
        }
    }

    private Person addPerson(final PersonType type, final int hp) {
        final Person person = new Person(type, hp, Speed.NORMAL, map);
        game.addEntity(person);
        return person;
    }

    private long count(final Class<?> type) {
        return game.getEntities().stream().filter(type::isInstance).count();
    }

    /** Builds an attack tower on (2, 1), aims it at the start of the path and holds its trigger. */
    private Tower armedAttacker() {
        final Tower tower = placeAttacker(2, 1);
        game.setAim(tower, 0.5, 0.5);
        game.setFiring(tower, true);
        return tower;
    }

    private void tick(final int times) {
        for (int i = 0; i < times; i++) {
            game.tick(TICK);
        }
    }

    private void tickUntilGone(final Person person) {
        for (int i = 0; i < MAX_TICKS && game.getEntities().contains(person); i++) {
            game.tick(TICK);
        }
    }


    // ---- placing towers ----

    @Test
    void placingATowerSpendsItsPriceAndOccupiesTheTile() {
        final int cashBefore = game.getCash();

        final Tower tower = placeAttacker(2, 1);

        assertEquals(TowerType.ATTACKER, tower.getType());
        assertEquals(cashBefore - tower.getPrice(), game.getCash());
        assertTrue(map.getTile(2, 1).isOccupied());
        assertTrue(game.getEntities().contains(tower));
    }

    @Test
    void getTowerPriceMatchesWhatBuildingTheTowerCosts() {
        final int quoted = game.getTowerPrice(TowerType.SCANNER);
        final int cashBefore = game.getCash();

        assertTrue(game.placeTower(TowerType.SCANNER, map.getTile(2, 1)));

        assertEquals(cashBefore - quoted, game.getCash());
        assertThrows(NullPointerException.class, () -> game.getTowerPrice(null));
    }

    @Test
    void placingATowerDoesNotCountAsMoneyEarned() {
        placeAttacker(2, 1);

        assertEquals(0, game.getMoneyEarned());
    }

    @Test
    void placingATowerTellsListenersTheNewCash() {
        final CashListener listener = new CashListener();
        game.addListener(listener);

        placeAttacker(2, 1);

        assertEquals(List.of(game.getCash()), listener.cashChanges);
    }

    @Test
    void placingAScannerBuildsAScanTower() {
        assertTrue(game.placeTower(TowerType.SCANNER, map.getTile(3, 1)));

        assertTrue(towerOn(3, 1) instanceof ScanTower);
    }

    @Test
    void aTileWithTheSameCoordinatesAsAMapTileWorks() {
        assertTrue(game.placeTower(TowerType.ATTACKER, new Tile(2, 1, true, false)));

        assertTrue(map.getTile(2, 1).isOccupied());
    }

    @Test
    void cannotBuildOnThePath() {
        final int cashBefore = game.getCash();

        assertFalse(game.placeTower(TowerType.ATTACKER, map.getTile(2, 0)));

        assertEquals(cashBefore, game.getCash());
        assertEquals(0, count(Tower.class));
    }

    @Test
    void cannotBuildOnAnOccupiedTile() {
        placeAttacker(2, 1);
        final int cashAfterFirst = game.getCash();

        assertFalse(game.placeTower(TowerType.SCANNER, map.getTile(2, 1)));

        assertEquals(cashAfterFirst, game.getCash());
        assertEquals(1, count(Tower.class));
    }

    @Test
    void cannotBuildATowerThePlayerCannotAfford() {
        spendAllCash();
        final int cashLeft = game.getCash();
        final long towersBuilt = count(Tower.class);

        assertFalse(game.placeTower(TowerType.ATTACKER, map.getTile(5, 1)));

        assertTrue(cashLeft >= 0);
        assertEquals(cashLeft, game.getCash());
        assertEquals(towersBuilt, count(Tower.class));
        assertFalse(map.getTile(5, 1).isOccupied());
    }

    @Test
    void placeTowerRejectsATileOutsideTheMap() {
        assertThrows(IllegalArgumentException.class,
                () -> game.placeTower(TowerType.ATTACKER, new Tile(50, 50, true, false)));
    }

    @Test
    void placeTowerRejectsNullArguments() {
        assertThrows(NullPointerException.class, () -> game.placeTower(null, map.getTile(2, 1)));
        assertThrows(NullPointerException.class, () -> game.placeTower(TowerType.ATTACKER, null));
    }

    @Test
    void cannotBuildOnceTheGameIsOver() {
        final GameMap small = GameMap.fromWaypoints(2, 2, new int[]{0, 0}, new int[]{1, 0});
        final Game finished = new Game(small,
                List.of(new Wave(List.of(new SpawnEntry(PersonType.ALLY, Speed.FAST, 10, 0)))));
        for (int i = 0; i < 3; i++) {
            finished.tick(1.0);
        }
        assertTrue(finished.isGameOver());

        assertFalse(finished.placeTower(TowerType.ATTACKER, small.getTile(0, 1)));
    }


    // ---- upgrading towers ----

    @Test
    void upgradingATowerSpendsTheUpgradePrice() {
        final Tower tower = placeAttacker(2, 1);
        final int price = tower.getUpgradePrice();
        final int cashBefore = game.getCash();
        assertTrue(cashBefore >= price);

        assertTrue(game.upgradeTower(tower));

        assertEquals(2, tower.getLevel());
        assertEquals(cashBefore - price, game.getCash());
        assertEquals(0, game.getMoneyEarned());
    }

    @Test
    void cannotUpgradeATowerThePlayerCannotAfford() {
        final Tower tower = placeAttacker(2, 1);
        spendAllCash();
        final int cashLeft = game.getCash();
        assertTrue(cashLeft < tower.getUpgradePrice());

        assertFalse(game.upgradeTower(tower));

        assertEquals(1, tower.getLevel());
        assertEquals(cashLeft, game.getCash());
    }

    @Test
    void cannotUpgradeATowerAtItsMaximumLevel() {
        final Tower tower = new AttackTower(map.getTile(2, 1));
        while (tower.canUpgrade()) {
            tower.upgrade();
        }
        game.addEntity(tower);
        final int cashBefore = game.getCash();

        assertFalse(game.upgradeTower(tower));

        assertEquals(cashBefore, game.getCash());
    }


    // ---- directing towers ----

    @Test
    void setAimSetFiringAndSetActiveReachTheTower() {
        final Tower tower = placeAttacker(2, 1);

        game.setAim(tower, 4.0, 0.5);
        game.setFiring(tower, true);
        game.setActive(tower, false);

        assertTrue(tower.hasAim());
        assertEquals(4.0, tower.getAimX());
        assertTrue(tower.isFiring());
        assertFalse(tower.isActive());
    }

    @Test
    void setAimRejectsAPointThatIsNotFinite() {
        final Tower tower = placeAttacker(2, 1);

        assertThrows(IllegalArgumentException.class, () -> game.setAim(tower, Double.NaN, 0.5));
    }

    @Test
    void towerMethodsRejectATowerThatIsNotInTheGame() {
        final Tower stranger = new AttackTower(map.getTile(2, 1));

        assertThrows(IllegalArgumentException.class, () -> game.upgradeTower(stranger));
        assertThrows(IllegalArgumentException.class, () -> game.setAim(stranger, 1.0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> game.setFiring(stranger, true));
        assertThrows(IllegalArgumentException.class, () -> game.setActive(stranger, true));
    }

    @Test
    void towerMethodsRejectNull() {
        assertThrows(NullPointerException.class, () -> game.upgradeTower(null));
        assertThrows(NullPointerException.class, () -> game.setAim(null, 1.0, 1.0));
        assertThrows(NullPointerException.class, () -> game.setFiring(null, true));
        assertThrows(NullPointerException.class, () -> game.setActive(null, true));
    }


    // ---- towers and shells during a tick ----

    @Test
    void anAimedFiringTowerShootsSomeoneOnItsLine() {
        armedAttacker();
        final Person intruder = addPerson(PersonType.INTRUDER, 1);

        game.tick(TICK);

        assertTrue(intruder.isDead());
        assertFalse(game.getEntities().contains(intruder));
        assertEquals(1, game.getEnemiesKilled());
    }

    @Test
    void aTowerThatIsNotAimedNeverShoots() {
        final Tower tower = placeAttacker(2, 1);
        game.setFiring(tower, true);
        final CashListener listener = new CashListener();
        game.addListener(listener);
        final Person intruder = addPerson(PersonType.INTRUDER, 1);

        tick(10);

        assertFalse(intruder.isDead());
        assertTrue(listener.shots.isEmpty());
    }

    @Test
    void aTowerWhoseTriggerIsNotHeldNeverShoots() {
        final Tower tower = placeAttacker(2, 1);
        game.setAim(tower, 0.5, 0.5);
        final Person intruder = addPerson(PersonType.INTRUDER, 1);

        tick(10);

        assertFalse(intruder.isDead());
    }

    @Test
    void aTowerHeldInactiveNeverShoots() {
        final Tower tower = armedAttacker();
        game.setActive(tower, false);
        final Person intruder = addPerson(PersonType.INTRUDER, 1);

        tick(10);

        assertFalse(intruder.isDead());
    }

    @Test
    void everyPrecisionShotIsReportedToTheListeners() {
        armedAttacker();
        final CashListener listener = new CashListener();
        game.addListener(listener);
        addPerson(PersonType.INTRUDER, 100);

        game.tick(TICK);

        assertEquals(1, listener.shots.size());
        assertTrue(listener.shots.get(0).hit());
    }

    @Test
    void aMissIsReportedToo() {
        armedAttacker();
        final CashListener listener = new CashListener();
        game.addListener(listener);

        game.tick(TICK);

        assertEquals(1, listener.shots.size());
        assertFalse(listener.shots.get(0).hit());
    }

    @Test
    void aShellJoinsTheGameAndIsRemovedWhenItExplodes() {
        final Tower tower = new AttackTower(map.getTile(2, 1), 2.5, DeliveryType.AREA, 0, 10.0, 1, null);
        game.addEntity(tower);
        game.setAim(tower, 0.5, 0.5);
        game.setFiring(tower, true);
        final CashListener listener = new CashListener();
        game.addListener(listener);

        game.tick(TICK);
        assertEquals(1, count(Projectile.class));

        tick(MAX_TICKS / 10);

        assertEquals(0, count(Projectile.class));
        assertEquals(1, listener.explosions.size());
        assertEquals(0.5, listener.explosions.get(0).x(), 1e-9);
        assertEquals(0.5, listener.explosions.get(0).y(), 1e-9);
    }

    @Test
    void aShellHurtsEveryoneNearWhereItLandsAlliesIncluded() {
        final Tower tower = new AttackTower(map.getTile(2, 1), 2.5, DeliveryType.AREA, 0, 10.0, 1, null);
        game.addEntity(tower);
        final Person intruder = new Person(PersonType.INTRUDER, 1, Speed.SLOW, map);
        final Person ally = new Person(PersonType.ALLY, 1, Speed.SLOW, map);
        final Person far = new Person(PersonType.INTRUDER, 1, Speed.SLOW, map);
        far.update(4.0);
        game.addEntity(intruder);
        game.addEntity(ally);
        game.addEntity(far);
        game.setAim(tower, 0.5, 0.5);
        game.setFiring(tower, true);

        tick(MAX_TICKS / 10);

        assertTrue(intruder.isDead());
        assertTrue(ally.isDead());
        assertFalse(far.isDead());
    }

    @Test
    void aScanTowerRevealsPeopleDuringATick() {
        assertTrue(game.placeTower(TowerType.SCANNER, map.getTile(2, 1)));
        final Person person = addPerson(PersonType.INTRUDER, 10);

        game.tick(TICK);

        assertTrue(person.isRevealed());
    }

    @Test
    void aRevealFadesOnceTheScannerStopsSeeingThePerson() {
        assertTrue(game.placeTower(TowerType.SCANNER, map.getTile(2, 1)));
        final Tower scanner = towerOn(2, 1);
        final Person person = addPerson(PersonType.INTRUDER, 10);
        game.tick(TICK);
        game.setActive(scanner, false);

        final int fadeTicks = (int) Math.ceil(
                (Person.IDENTITY_HOLD_SECONDS + ScanTower.DEFAULT_FADE_SECONDS) / TICK) + 1;
        tick(fadeTicks);

        assertFalse(person.isRevealed());
    }

    @Test
    void anInactiveScanTowerRevealsNobody() {
        assertTrue(game.placeTower(TowerType.SCANNER, map.getTile(2, 1)));
        game.setActive(towerOn(2, 1), false);
        final Person person = addPerson(PersonType.INTRUDER, 10);

        game.tick(TICK);

        assertFalse(person.isRevealed());
    }


    // ---- resuming ----

    @Test
    void resumedTowersStartUnaimedWithTheirTriggersReleased() {
        final RunState run = new RunState(1, 50, 100, 0, 0, 0,
                List.of(new RunState.TowerState(TowerType.ATTACKER, 2, 1, 2, true)));

        final Game resumed = Game.resume(map, List.of(new Wave(List.of(
                new SpawnEntry(PersonType.ALLY, Speed.NORMAL, 10, NEVER_MS)))), run);

        final Tower tower = (Tower) resumed.getEntities().get(0);
        assertEquals(2, tower.getLevel());
        assertFalse(tower.hasAim());
        assertFalse(tower.isFiring());
    }


    // ---- acceptance test: the "Tower Killing an Ally" sequence diagram ----

    /**
     * Follows the Milestone 3 sequence diagram with hand aiming: the player
     * aims a tower at an ally and holds the trigger, the shot hits, the ally
     * dies, and the game removes it without paying anything or changing health.
     */
    @Test
    void towerKillingAnAllyFollowsTheSequenceDiagram() {
        final Tower tower = placeAttacker(2, 1);
        assertTrue(tower.isActive());
        final int cashAfterBuilding = game.getCash();
        final int health = game.getHealth();
        final Person ally = addPerson(PersonType.ALLY, 1);

        game.setAim(tower, ally.getX(), ally.getY());
        game.setFiring(tower, true);
        tickUntilGone(ally);

        assertTrue(ally.isDead());
        assertFalse(game.getEntities().contains(ally));
        assertEquals(cashAfterBuilding, game.getCash());
        assertEquals(health, game.getHealth());
        assertEquals(0, game.getAlliesSaved());
        assertEquals(0, game.getEnemiesKilled());
        assertEquals(0, game.getMoneyEarned());
    }
}
