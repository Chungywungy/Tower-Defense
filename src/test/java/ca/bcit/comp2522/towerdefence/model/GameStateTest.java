package ca.bcit.comp2522.towerdefence.model;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link GameState}, the read-only view of a {@link Game}.
 *
 * @author Jake
 * @version 2026
 */
class GameStateTest {

    private static final String ADD_LISTENER = "addListener";

    private final GameMap map = GameMap.fromWaypoints(10, 3, new int[]{0, 0}, new int[]{9, 0});
    private final Game game = new Game(map,
            List.of(new Wave(List.of(new SpawnEntry(PersonType.ALLY, Speed.NORMAL, 10, 0)))));

    @Test
    void gameStateOnlyDeclaresGettersAndAddListener() {
        for (final Method method : GameState.class.getDeclaredMethods()) {
            final String name = method.getName();
            assertTrue(name.startsWith("get") || name.startsWith("is") || ADD_LISTENER.equals(name),
                    name + " is not a getter, so it may not belong in a read-only interface");
        }
    }

    @Test
    void aGameSeenAsAGameStateReportsTheSameValues() {
        final GameState state = game;
        game.placeTower(TowerType.SCANNER, map.getTile(2, 1));

        assertEquals(game.getCash(), state.getCash());
        assertEquals(game.getHealth(), state.getHealth());
        assertEquals(game.getWave(), state.getWave());
        assertSame(map, state.getMap());
        assertEquals(game.getEntities(), state.getEntities());
        assertEquals(game.getTowerPrice(TowerType.ATTACKER), state.getTowerPrice(TowerType.ATTACKER));
    }
}
