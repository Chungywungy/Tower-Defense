package ca.bcit.comp2522.towerdefence.controller;

import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Window;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Maps keys to the actions they trigger on the game screen.
 *
 * <p>The bindings are attached to the whole {@link Scene} as an event
 * filter, so a key works wherever focus is, and a bound key is consumed
 * before any control sees it. That stops, for example, a focused button
 * from being pressed by a key the game uses.
 *
 * <p>A key can also be bound as a hold, with one action when it goes down
 * and another when it comes up, such as the fire key. If the window loses
 * focus while a hold key is down, its release action runs then, because the
 * key's release would never arrive.
 *
 * <p>A key can have a separate action with Ctrl held (or the platform's
 * shortcut key, Cmd on a Mac), bound with {@link #bindCtrl(KeyCode, Runnable)}.
 * A plain binding doesn't run while Ctrl is held, so Ctrl+3 never also
 * toggles group 3. Other modifiers, such as Shift, are ignored.
 *
 * @author Jake
 * @version 2026
 */
public final class KeyBindings {

    /** The digit keys, indexed by the digit they type. */
    private static final List<KeyCode> DIGIT_KEYS = List.of(
            KeyCode.DIGIT0, KeyCode.DIGIT1, KeyCode.DIGIT2, KeyCode.DIGIT3, KeyCode.DIGIT4,
            KeyCode.DIGIT5, KeyCode.DIGIT6, KeyCode.DIGIT7, KeyCode.DIGIT8, KeyCode.DIGIT9);

    /** The number pad's digit keys, indexed by the digit they type. */
    private static final List<KeyCode> NUMPAD_KEYS = List.of(
            KeyCode.NUMPAD0, KeyCode.NUMPAD1, KeyCode.NUMPAD2, KeyCode.NUMPAD3, KeyCode.NUMPAD4,
            KeyCode.NUMPAD5, KeyCode.NUMPAD6, KeyCode.NUMPAD7, KeyCode.NUMPAD8, KeyCode.NUMPAD9);

    private final Map<KeyCode, Runnable> bindings = new EnumMap<>(KeyCode.class);
    private final Map<KeyCode, Runnable> ctrlBindings = new EnumMap<>(KeyCode.class);
    private final Map<KeyCode, Runnable> releases = new EnumMap<>(KeyCode.class);
    private final Set<KeyCode> held = EnumSet.noneOf(KeyCode.class);


    /**
     * Returns the game screen's bindings for a controller: P pauses or
     * resumes, Esc clears the selection, and holding Space fires. The number
     * keys 1 to 0 toggle control groups 1 to 10, Ctrl with a number key puts
     * the selected tower in that group, and ~ (the key left of 1) toggles
     * every attack tower. The number pad's digits work the same way.
     *
     * @param controller the controller the keys act on; must not be null
     * @return the bindings, not yet attached to a scene
     * @throws NullPointerException if controller is null
     */
    public static KeyBindings forController(final GameController controller) {
        Objects.requireNonNull(controller, "controller must not be null");
        final KeyBindings keys = new KeyBindings();
        keys.bind(KeyCode.P, controller::togglePause);
        keys.bind(KeyCode.ESCAPE, controller::clearSelection);
        keys.bindHold(KeyCode.SPACE, controller::startFiring, controller::stopFiring);
        keys.bind(KeyCode.BACK_QUOTE, controller::toggleAll);
        for (int group = 1; group <= ControlGroups.GROUP_COUNT; group++) {
            final int number = group;
            final int digit = group % ControlGroups.GROUP_COUNT;
            for (final KeyCode key : List.of(DIGIT_KEYS.get(digit), NUMPAD_KEYS.get(digit))) {
                keys.bind(key, () -> controller.toggleGroup(number));
                keys.bindCtrl(key, () -> controller.assignSelected(number));
            }
        }
        return keys;
    }


    /**
     * Makes a key trigger an action, replacing any action the key had before.
     *
     * @param key    the key; must not be null
     * @param action what pressing the key does; must not be null
     * @throws NullPointerException if key or action is null
     */
    public void bind(final KeyCode key, final Runnable action) {
        bindings.put(Objects.requireNonNull(key, "key must not be null"),
                Objects.requireNonNull(action, "action must not be null"));
        releases.remove(key);
    }


    /**
     * Makes a key trigger an action while Ctrl (or the platform's shortcut
     * key) is held, replacing any Ctrl action the key had before. The key's
     * plain action, if any, is kept.
     *
     * @param key    the key; must not be null
     * @param action what pressing the key with Ctrl does; must not be null
     * @throws NullPointerException if key or action is null
     */
    public void bindCtrl(final KeyCode key, final Runnable action) {
        ctrlBindings.put(Objects.requireNonNull(key, "key must not be null"),
                Objects.requireNonNull(action, "action must not be null"));
    }


    /**
     * Makes a key a hold: one action runs when it goes down and another when
     * it comes up. This replaces any action the key had before.
     *
     * @param key       the key; must not be null
     * @param onPress   what pressing the key does; it may run again while the
     *                  key is held, through key repeat; must not be null
     * @param onRelease what releasing the key does; must not be null
     * @throws NullPointerException if any argument is null
     */
    public void bindHold(final KeyCode key, final Runnable onPress, final Runnable onRelease) {
        bindings.put(Objects.requireNonNull(key, "key must not be null"),
                Objects.requireNonNull(onPress, "onPress must not be null"));
        releases.put(key, Objects.requireNonNull(onRelease, "onRelease must not be null"));
    }


    /**
     * Returns whether a key has an action.
     *
     * @param key the key; must not be null
     * @return true if pressing the key does something
     * @throws NullPointerException if key is null
     */
    public boolean isBound(final KeyCode key) {
        return bindings.containsKey(Objects.requireNonNull(key, "key must not be null"));
    }


    /**
     * Returns whether a key has an action with Ctrl held.
     *
     * @param key the key; must not be null
     * @return true if pressing the key with Ctrl does something
     * @throws NullPointerException if key is null
     */
    public boolean isCtrlBound(final KeyCode key) {
        return ctrlBindings.containsKey(Objects.requireNonNull(key, "key must not be null"));
    }


    /**
     * Runs the action bound to a key pressed on its own, if there is one.
     *
     * @param key the key pressed; must not be null
     * @return true if the key had an action and it ran, false if the key is not bound
     * @throws NullPointerException if key is null
     */
    public boolean handle(final KeyCode key) {
        return handle(key, false);
    }


    /**
     * Runs the action bound to a key, with or without Ctrl held, if there is one.
     *
     * @param key  the key pressed; must not be null
     * @param ctrl true if Ctrl (or the platform's shortcut key) is held
     * @return true if the key had an action for that and it ran, false otherwise
     * @throws NullPointerException if key is null
     */
    public boolean handle(final KeyCode key, final boolean ctrl) {
        Objects.requireNonNull(key, "key must not be null");
        if (ctrl) {
            final Runnable action = ctrlBindings.get(key);
            if (action == null) {
                return false;
            }
            action.run();
            return true;
        }
        final Runnable action = bindings.get(key);
        if (action == null) {
            return false;
        }
        if (releases.containsKey(key)) {
            held.add(key);
        }
        action.run();
        return true;
    }


    /**
     * Runs the release action of a hold key, if it has one.
     *
     * @param key the key released; must not be null
     * @return true if the key is a hold key and its release action ran
     * @throws NullPointerException if key is null
     */
    public boolean handleRelease(final KeyCode key) {
        final Runnable action = releases.get(Objects.requireNonNull(key, "key must not be null"));
        if (action == null) {
            return false;
        }
        held.remove(key);
        action.run();
        return true;
    }


    /**
     * Runs the release action of every hold key that is down, as if they had
     * all been let go.
     */
    public void releaseAll() {
        for (final KeyCode key : Set.copyOf(held)) {
            handleRelease(key);
        }
    }


    /**
     * Listens for key presses and releases anywhere in a scene. Bound keys run
     * their action and are consumed; other keys pass through untouched. If
     * the scene's window loses focus, every held key is released.
     *
     * @param scene the scene to listen to; must not be null
     * @throws NullPointerException if scene is null
     */
    public void attachTo(final Scene scene) {
        Objects.requireNonNull(scene, "scene must not be null");
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (handle(event.getCode(), event.isControlDown() || event.isShortcutDown())) {
                event.consume();
            }
        });
        scene.addEventFilter(KeyEvent.KEY_RELEASED, event -> {
            if (handleRelease(event.getCode())) {
                event.consume();
            }
        });
        if (scene.getWindow() != null) {
            releaseOnFocusLoss(scene, scene.getWindow());
        }
        scene.windowProperty().addListener((observable, oldWindow, newWindow) -> {
            if (newWindow != null) {
                releaseOnFocusLoss(scene, newWindow);
            }
        });
    }


    /**
     * Releases every held key when the window loses focus, while the scene
     * is still the one the window shows.
     */
    private void releaseOnFocusLoss(final Scene scene, final Window window) {
        window.focusedProperty().addListener((observable, wasFocused, focused) -> {
            if (!focused && window.getScene() == scene) {
                releaseAll();
            }
        });
    }
}
