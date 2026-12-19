package ca.bcit.comp2522.towerdefence.controller;

import ca.bcit.comp2522.towerdefence.model.Entity;
import ca.bcit.comp2522.towerdefence.model.Game;
import ca.bcit.comp2522.towerdefence.model.GameMap;
import ca.bcit.comp2522.towerdefence.model.PersonType;
import ca.bcit.comp2522.towerdefence.model.SpawnEntry;
import ca.bcit.comp2522.towerdefence.model.Speed;
import ca.bcit.comp2522.towerdefence.model.Tower;
import ca.bcit.comp2522.towerdefence.model.TowerType;
import ca.bcit.comp2522.towerdefence.model.Wave;
import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link KeyBindings}. They only use {@link KeyCode}, so they need
 * no running JavaFX toolkit.
 *
 * @author Fawaz
 * @version 2026
 */
class KeyBindingsTest {

    private final KeyBindings keys = new KeyBindings();
    private final List<String> log = new ArrayList<>();


    // ---- plain bindings ----

    @Test
    void aBoundKeyRunsItsAction() {
        keys.bind(KeyCode.P, () -> log.add("p"));

        assertTrue(keys.handle(KeyCode.P));

        assertEquals(List.of("p"), log);
        assertTrue(keys.isBound(KeyCode.P));
    }

    @Test
    void anUnboundKeyDoesNothing() {
        assertFalse(keys.handle(KeyCode.Q));
        assertFalse(keys.isBound(KeyCode.Q));
        assertFalse(keys.handleRelease(KeyCode.Q));
    }

    @Test
    void bindingAKeyAgainReplacesItsAction() {
        keys.bind(KeyCode.P, () -> log.add("old"));
        keys.bind(KeyCode.P, () -> log.add("new"));

        keys.handle(KeyCode.P);

        assertEquals(List.of("new"), log);
    }

    @Test
    void methodsRejectNull() {
        assertThrows(NullPointerException.class, () -> keys.bind(null, () -> { }));
        assertThrows(NullPointerException.class, () -> keys.bind(KeyCode.P, null));
        assertThrows(NullPointerException.class, () -> keys.bindCtrl(KeyCode.P, null));
        assertThrows(NullPointerException.class, () -> keys.bindHold(KeyCode.P, () -> { }, null));
        assertThrows(NullPointerException.class, () -> keys.handle(null));
        assertThrows(NullPointerException.class, () -> keys.handleRelease(null));
        assertThrows(NullPointerException.class, () -> keys.attachTo(null));
        assertThrows(NullPointerException.class, () -> KeyBindings.forController(null));
    }


    // ---- Ctrl bindings ----

    @Test
    void ctrlRunsTheCtrlActionInsteadOfThePlainOne() {
        keys.bind(KeyCode.DIGIT3, () -> log.add("plain"));
        keys.bindCtrl(KeyCode.DIGIT3, () -> log.add("ctrl"));

        keys.handle(KeyCode.DIGIT3, true);
        keys.handle(KeyCode.DIGIT3, false);

        assertEquals(List.of("ctrl", "plain"), log);
        assertTrue(keys.isCtrlBound(KeyCode.DIGIT3));
    }

    @Test
    void aKeyWithNoCtrlActionDoesNothingWithCtrlHeld() {
        keys.bind(KeyCode.P, () -> log.add("p"));

        assertFalse(keys.handle(KeyCode.P, true));

        assertTrue(log.isEmpty());
        assertFalse(keys.isCtrlBound(KeyCode.P));
    }


    // ---- hold keys ----

    @Test
    void aHoldKeyRunsOneActionDownAndAnotherUp() {
        keys.bindHold(KeyCode.SPACE, () -> log.add("down"), () -> log.add("up"));

        keys.handle(KeyCode.SPACE);
        assertTrue(keys.handleRelease(KeyCode.SPACE));

        assertEquals(List.of("down", "up"), log);
    }

    @Test
    void keyRepeatRunsThePressActionAgain() {
        keys.bindHold(KeyCode.SPACE, () -> log.add("down"), () -> log.add("up"));

        keys.handle(KeyCode.SPACE);
        keys.handle(KeyCode.SPACE);
        keys.handleRelease(KeyCode.SPACE);

        assertEquals(List.of("down", "down", "up"), log);
    }

    @Test
    void releaseAllReleasesOnlyTheHoldKeysThatAreDown() {
        keys.bindHold(KeyCode.SPACE, () -> log.add("space down"), () -> log.add("space up"));
        keys.bindHold(KeyCode.F, () -> log.add("f down"), () -> log.add("f up"));
        keys.handle(KeyCode.SPACE);

        keys.releaseAll();
        keys.releaseAll();

        assertEquals(List.of("space down", "space up"), log);
    }

    @Test
    void aPlainBindingReplacesAHold() {
        keys.bindHold(KeyCode.SPACE, () -> log.add("down"), () -> log.add("up"));
        keys.bind(KeyCode.SPACE, () -> log.add("plain"));

        keys.handle(KeyCode.SPACE);

        assertFalse(keys.handleRelease(KeyCode.SPACE));
        assertEquals(List.of("plain"), log);
    }


    // ---- the game screen's bindings ----

    @Test
    void theGameScreenBindsEveryKeyItDocuments() {
        final GameController controller = controllerForAnIdleGame();
        final KeyBindings game = KeyBindings.forController(controller);

        assertTrue(game.isBound(KeyCode.P));
        assertTrue(game.isBound(KeyCode.ESCAPE));
        assertTrue(game.isBound(KeyCode.SPACE));
        assertTrue(game.isBound(KeyCode.BACK_QUOTE));
        assertTrue(game.isBound(KeyCode.DIGIT1));
        assertTrue(game.isBound(KeyCode.DIGIT0));
        assertTrue(game.isBound(KeyCode.NUMPAD7));
        assertTrue(game.isCtrlBound(KeyCode.DIGIT1));
        assertTrue(game.isCtrlBound(KeyCode.NUMPAD0));
    }

    @Test
    void theGameScreensKeysReachTheController() {
        final GameController controller = controllerForAnIdleGame();
        final KeyBindings game = KeyBindings.forController(controller);

        game.handle(KeyCode.P);
        assertTrue(controller.isPaused());

        game.handle(KeyCode.DIGIT0);
        assertTrue(controller.getGroups().isOn(ControlGroups.GROUP_COUNT));

        game.handle(KeyCode.BACK_QUOTE);
        assertTrue(controller.getGroups().isAllOn());
    }

    @Test
    void ctrlAndANumberPutsTheSelectedTowerInThatGroup() {
        final Game game = idleGame();
        final GameController controller = new GameController(game, new SilentDisplay(), g -> { });
        assertTrue(game.placeTower(TowerType.ATTACKER, game.getMap().getTile(2, 1)));
        controller.handleMapClick(2.5, 1.5, false);
        final KeyBindings bindings = KeyBindings.forController(controller);

        bindings.handle(KeyCode.DIGIT4, true);

        assertEquals(4, controller.getGroups().groupOf(controller.getSelectedTower()));
        assertFalse(controller.getGroups().isOn(4));
    }

    @Test
    void holdingSpaceFiresAndLettingGoStops() {
        final Game game = idleGame();
        final GameController controller = new GameController(game, new SilentDisplay(), g -> { });
        assertTrue(game.placeTower(TowerType.ATTACKER, game.getMap().getTile(2, 1)));
        controller.handleMapClick(2.5, 1.5, false);
        final KeyBindings bindings = KeyBindings.forController(controller);
        final Tower tower = towerIn(game);

        bindings.handle(KeyCode.SPACE);
        assertTrue(tower.isFiring());

        bindings.releaseAll();
        assertFalse(tower.isFiring());
    }


    // ---- helpers ----

    /** A screen that shows nothing. */
    private static final class SilentDisplay implements GameDisplay {
        @Override
        public void showStatus(final String message) {
            // nothing to show
        }

        @Override
        public void showSelectedTower(final Tower tower) {
            // nothing to show
        }

        @Override
        public void clearBuildChoice() {
            // nothing to show
        }

        @Override
        public void showPaused(final boolean paused) {
            // nothing to show
        }

        @Override
        public void showGroups(final ControlGroupsView groups) {
            // nothing to show
        }

        @Override
        public void refresh() {
            // nothing to show
        }
    }

    private static Game idleGame() {
        return new Game(GameMap.fromWaypoints(10, 3, new int[]{0, 0}, new int[]{9, 0}),
                List.of(new Wave(List.of(new SpawnEntry(PersonType.ALLY, Speed.NORMAL, 10, 1_000_000)))));
    }

    private static GameController controllerForAnIdleGame() {
        return new GameController(idleGame(), new SilentDisplay(), g -> { });
    }

    private static Tower towerIn(final Game game) {
        for (final Entity entity : game.getEntities()) {
            if (entity instanceof Tower tower) {
                return tower;
            }
        }
        throw new AssertionError("no tower");
    }
}
