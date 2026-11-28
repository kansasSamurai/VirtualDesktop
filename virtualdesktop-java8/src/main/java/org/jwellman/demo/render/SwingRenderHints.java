package org.jwellman.demo.render;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

public final class SwingRenderHints {

    private static final Map<RenderingHints.Key, Object> UI_SURFACE_HINTS = Map.of(RenderingHints.KEY_ANTIALIASING,
            RenderingHints.VALUE_ANTIALIAS_ON, RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY,
            RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_NORMALIZE);

    private static final Map<RenderingHints.Key, Object> CRISP_GEOMETRY_HINTS = Map.of(RenderingHints.KEY_ANTIALIASING,
            RenderingHints.VALUE_ANTIALIAS_OFF, RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED,
            RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

    private static final Map<RenderingHints.Key, Object> TEXT_HINTS = Map.of(RenderingHints.KEY_TEXT_ANTIALIASING,
            RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB, RenderingHints.KEY_FRACTIONALMETRICS,
            RenderingHints.VALUE_FRACTIONALMETRICS_ON);

    private SwingRenderHints() {
    }

    /**
     * Applies preferred hints directly to an existing Graphics2D instance. Prefer
     * scoped helpers when drawing inside shared paint pipelines.
     */
    public static void applyUiSurfaceHints(Graphics2D g2) {
        Objects.requireNonNull(g2, "g2");
        g2.addRenderingHints(UI_SURFACE_HINTS);
    }

    public static void applyCrispGeometryHints(Graphics2D g2) {
        Objects.requireNonNull(g2, "g2");
        g2.addRenderingHints(CRISP_GEOMETRY_HINTS);
    }

    public static void applyTextHints(Graphics2D g2) {
        Objects.requireNonNull(g2, "g2");
        g2.addRenderingHints(TEXT_HINTS);
    }

    /**
     * Creates a scratch Graphics2D copy with UI surface hints applied and
     * automatically disposes the copy at the end of a try-with-resources block.
     */
    public static ScratchGraphics openUiSurfaceScope(Graphics g) {
        return openScope(g, UI_SURFACE_HINTS);
    }

    public static ScratchGraphics openCrispGeometryScope(Graphics g) {
        return openScope(g, CRISP_GEOMETRY_HINTS);
    }

    public static ScratchGraphics openScope(Graphics g, Map<RenderingHints.Key, Object> hints) {
        Objects.requireNonNull(g, "g");
        Objects.requireNonNull(hints, "hints");
        if (!(g instanceof Graphics2D base)) {
            throw new IllegalArgumentException("Expected Graphics2D, got: " + g.getClass().getName());
        }
        Graphics2D copy = (Graphics2D) base.create();
        copy.addRenderingHints(hints);
        return new ScratchGraphics(copy);
    }

    /**
     * Runs a painting block inside an isolated Graphics2D copy with UI surface
     * hints.
     */
    public static void withUiSurfaceHints(Graphics g, Consumer<Graphics2D> painter) {
        Objects.requireNonNull(painter, "painter");
        try (ScratchGraphics scope = openUiSurfaceScope(g)) {
            painter.accept(scope.g2());
        }
    }

    /**
     * Runs a painting block inside an isolated Graphics2D copy with crisp geometry
     * hints.
     */
    public static void withCrispGeometryHints(Graphics g, Consumer<Graphics2D> painter) {
        Objects.requireNonNull(painter, "painter");
        try (ScratchGraphics scope = openCrispGeometryScope(g)) {
            painter.accept(scope.g2());
        }
    }

    /**
     * Computes a value while painting inside an isolated Graphics2D copy.
     */
    public static <T> T computeWithHints(Graphics g, Map<RenderingHints.Key, Object> hints,
            Function<Graphics2D, T> fn) {
        Objects.requireNonNull(fn, "fn");
        try (ScratchGraphics scope = openScope(g, hints)) {
            return fn.apply(scope.g2());
        }
    }

    /**
     * AutoCloseable wrapper around a scratch Graphics2D instance.
     */
    public static final class ScratchGraphics implements AutoCloseable {
        private final Graphics2D g2;
        private boolean closed;

        private ScratchGraphics(Graphics2D g2) {
            this.g2 = g2;
        }

        public Graphics2D g2() {
            if (closed) {
                throw new IllegalStateException("ScratchGraphics is already closed");
            }
            return g2;
        }

        @Override
        public void close() {
            if (!closed) {
                closed = true;
                g2.dispose();
            }
        }
    }

}
