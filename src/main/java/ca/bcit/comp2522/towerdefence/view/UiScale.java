package ca.bcit.comp2522.towerdefence.view;

import javafx.beans.value.ChangeListener;
import javafx.scene.layout.Region;

import java.util.Locale;
import java.util.Objects;
import java.util.function.DoubleConsumer;

/**
 * Works out how much to enlarge a screen's text and panels for the size of
 * the window it is in.
 *
 * <p>The screens are designed for a {@value #BASE_WIDTH} by
 * {@value #BASE_HEIGHT} window. In a bigger window the scale is how many times
 * bigger it is, taking whichever of the width or the height has grown least so
 * nothing overflows. It never goes below 1, because the window can't be made
 * smaller than the design.
 *
 * <p>The stylesheets size text, padding and corners in {@code em}, so setting
 * the root's font size with {@link #fontStyle(double)} scales all of them at
 * once.
 *
 * @author Fawaz
 * @version 2026
 */
final class UiScale {

    /** The window width the screens are designed for, in pixels. */
    static final double BASE_WIDTH = 900;

    /** The window height the screens are designed for, in pixels. */
    static final double BASE_HEIGHT = 600;

    /** The font size the stylesheets' {@code em} sizes are measured against, in pixels. */
    static final double BASE_FONT_SIZE = 13;

    /** Changes smaller than this are ignored, so tiny resizes don't rebuild anything. */
    private static final double MIN_CHANGE = 0.01;

    private UiScale() {
    }


    /**
     * Calls the given action with the scale now and whenever the region's
     * size changes the scale.
     *
     * @param region   the screen's root; must not be null
     * @param onChange receives the new scale, always at least 1; must not be null
     * @throws NullPointerException if region or onChange is null
     */
    static void track(final Region region, final DoubleConsumer onChange) {
        Objects.requireNonNull(region, "region must not be null");
        Objects.requireNonNull(onChange, "onChange must not be null");
        final double[] last = {1.0};
        final ChangeListener<Number> listener = (observable, oldValue, newValue) -> {
            final double scale = of(region.getWidth(), region.getHeight());
            if (Math.abs(scale - last[0]) >= MIN_CHANGE) {
                last[0] = scale;
                onChange.accept(scale);
            }
        };
        region.widthProperty().addListener(listener);
        region.heightProperty().addListener(listener);
        onChange.accept(last[0]);
    }


    /**
     * Returns the scale for a window of the given size.
     *
     * @param width  the window's width, in pixels
     * @param height the window's height, in pixels
     * @return how many times bigger than the design the window is, at least 1
     */
    static double of(final double width, final double height) {
        if (width <= 0 || height <= 0) {
            return 1.0;
        }
        return Math.max(1.0, Math.min(width / BASE_WIDTH, height / BASE_HEIGHT));
    }


    /**
     * Returns the inline style that sets a root's font size for a scale.
     *
     * @param scale the scale
     * @return a style such as {@code -fx-font-size: 19.5px;}
     */
    static String fontStyle(final double scale) {
        return String.format(Locale.ROOT, "-fx-font-size: %.2fpx;", BASE_FONT_SIZE * scale);
    }
}