/*
 * Copyright (C) 2013-2026 Byron 3D Games Studio (www.b3dgs.com) Pierre-Alexandre (contact@b3dgs.com)
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.b3dgs.snowcracy.painting;

import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.panorama.Panorama;

/**
 * Paints the trees of the forest seen on a picture or on a part of it, from far to near. From close, each tree has its
 * branches; from far, a few strokes.
 */
final class ForestPainter
{
    // CHECKSTYLE OFF: MagicNumber (what a tree covers around its foot, each read once beside what it does)

    /** The view. */
    private final Panorama panorama;
    /** Tells whether snow covers the trees. */
    private final boolean snowy;
    /** The trees. */
    private final Forest forest;
    /** Paints the trees from far. */
    private final TreePainter trees;
    /** Paints the trees from close. */
    private final ConiferPainter conifers;

    /**
     * Create the painter.
     * 
     * @param subject What is painted.
     * @param forest The trees.
     * @param canvas The picture.
     */
    ForestPainter(Subject subject, Forest forest, Canvas canvas)
    {
        super();
        panorama = subject.panorama();
        snowy = subject.snowy();
        this.forest = forest;
        trees = new TreePainter(subject, canvas);
        conifers = new ConiferPainter(canvas, subject.getShadowSide());
    }

    /**
     * Paint the forest.
     * 
     * @param pause Cuts the painting: a part seen from close holds thousands of trees.
     */
    void paint(Pause pause)
    {
        final double zoom = panorama.getZoom();
        for (int i = 0; i < forest.size(); i++)
        {
            final double x = forest.getX(i) * zoom - panorama.getLeft();
            final double y = forest.getY(i) * zoom - panorama.getTop();
            final double height = forest.getSize(i) * panorama.getScale(forest.getV(i)) / 270;
            if (x > -height && x < panorama.getWidth() + height && y > -height * 0.3
                && y < panorama.getHeight() + height * 1.1)
            {
                pause.take();
                paint(i, x, y, height);
            }
        }
    }

    /**
     * Paint a tree.
     * 
     * @param tree The index of the tree.
     * @param x The column of its foot.
     * @param y The line of its foot.
     * @param height Its height, in pixels.
     */
    private void paint(int tree, double x, double y, double height)
    {
        final float tone = forest.getTone(tree);
        trees.setTone(tone > 0, Math.abs(tone), forest.getDry(tree), forest.getV(tree));
        if (panorama.getZoom() > 1)
        {
            conifers.setColors(trees.getDark(), trees.getBright(), tone > 0);
            conifers.paint(x, y, height, forest.getLook(tree), snowy);
        }
        else
        {
            trees.paint((int) x, (int) y, height, forest.getLook(tree), snowy);
        }
    }
}
