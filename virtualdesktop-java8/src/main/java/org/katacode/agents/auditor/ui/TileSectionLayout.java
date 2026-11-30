package org.katacode.agents.auditor.ui;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;

/**
 * Lays out a section: the first component is a heading across the full width,
 * the rest are equal tiles in four columns, two, or one as the width allows.
 *
 * <p>The preferred height depends on the current width, so the container should
 * sit in a {@code BorderLayout.NORTH} position, which sets the width before
 * asking for the height.</p>
 * 
 * <p>The heading is laid out here, rather than in a wrapper panel, on purpose:
 * BorderLayout sets the width only of its direct child before asking for its
 * height. A tile grid nested one level deeper would report a height based on
 * its previous width.</p>
 * 
 */
class TileSectionLayout implements LayoutManager {

    private final int minTileWidth;
    private final int headingGap;
    private final int tileGap;

    TileSectionLayout(int minTileWidth, int headingGap, int tileGap) {
        this.minTileWidth = minTileWidth;
        this.headingGap = headingGap;
        this.tileGap = tileGap;
    }

    @Override
    public void addLayoutComponent(String name, Component comp) {
        // no constraints
    }

    @Override
    public void removeLayoutComponent(Component comp) {
        // no constraints
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        Insets insets = parent.getInsets();
        int count = parent.getComponentCount();
        if (count == 0) {
            return new Dimension(insets.left + insets.right, insets.top + insets.bottom);
        }

        int tiles = count - 1;
        int columns = columnsFor(parent, tiles);
        int height = parent.getComponent(0).getPreferredSize().height;
        if (tiles > 0) {
            int rows = (tiles + columns - 1) / columns;
            height += headingGap + rows * tileHeight(parent) + (rows - 1) * tileGap;
        }
        int width = columns * minTileWidth + (columns - 1) * tileGap;

        return new Dimension(width + insets.left + insets.right,
                height + insets.top + insets.bottom);
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
        return new Dimension(0, preferredLayoutSize(parent).height);
    }

    @Override
    public void layoutContainer(Container parent) {
        int count = parent.getComponentCount();
        if (count == 0) {
            return;
        }

        Insets insets = parent.getInsets();
        int width = parent.getWidth() - insets.left - insets.right;
        Component heading = parent.getComponent(0);
        int headingHeight = heading.getPreferredSize().height;
        heading.setBounds(insets.left, insets.top, width, headingHeight);

        int tiles = count - 1;
        int columns = columnsFor(parent, tiles);
        int tileHeight = tileHeight(parent);
        int top = insets.top + headingHeight + headingGap;
        int available = width - (columns - 1) * tileGap;

        for (int i = 0; i < tiles; i++) {
            int column = i % columns;
            // Spreads the division remainder so the last column ends flush right
            int left = column * available / columns;
            int right = (column + 1) * available / columns;
            parent.getComponent(i + 1).setBounds(
                    insets.left + left + column * tileGap,
                    top + (i / columns) * (tileHeight + tileGap),
                    right - left,
                    tileHeight);
        }
    }

    private int columnsFor(Container parent, int tiles) {
        Insets insets = parent.getInsets();
        int width = parent.getWidth() - insets.left - insets.right;
        int most = Math.max(1, Math.min(4, tiles));
        if (parent.getWidth() == 0 || width >= most * minTileWidth + (most - 1) * tileGap) {
            return most;
        }

        return width >= 2 * minTileWidth + tileGap ? Math.min(2, most) : 1;
    }

    private int tileHeight(Container parent) {
        int height = 0;
        for (int i = 1; i < parent.getComponentCount(); i++) {
            height = Math.max(height, parent.getComponent(i).getPreferredSize().height);
        }

        return height;
    }
}
