package ca.bcit.comp2522.towerdefence.controller;

import javafx.animation.AnimationTimer;

import java.util.Objects;
import java.util.function.LongConsumer;

/**
 * The JavaFX timer that drives the game loop, passing each frame's time on.
 *
 * <p>This is the only JavaFX class the controller uses. Keeping it separate
 * means {@link GameController} can be loaded and tested without JavaFX.
 *
 * @author Jake
 * @version 2026
 */
final class FrameTimer extends AnimationTimer {

    private final LongConsumer onFrame;


    /**
     * Constructs a timer that calls the given action once per frame.
     * This needs the JavaFX toolkit to be running.
     *
     * @param onFrame receives the time of each frame, in nanoseconds; must not be null
     * @throws NullPointerException if onFrame is null
     */
    FrameTimer(final LongConsumer onFrame) {
        super();
        this.onFrame = Objects.requireNonNull(onFrame, "onFrame must not be null");
    }


    /**
     * Passes the frame's time on.
     *
     * @param now the time of this frame, in nanoseconds
     */
    @Override
    public void handle(final long now) {
        onFrame.accept(now);
    }
}
