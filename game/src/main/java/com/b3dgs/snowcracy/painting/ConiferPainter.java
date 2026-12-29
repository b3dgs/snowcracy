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

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * Paints a conifer seen from close: tiers of branches that hang down, lit on one side, with snow on them, and its
 * shadow on the ground.
 */
final class ConiferPainter
{
    // CHECKSTYLE OFF: MagicNumber (the shape of a tree, each read once beside what it does)

    /** The color of the trunk. */
    private static final int TRUNK = 0xFF4A3A34;

    /** The picture. */
    private final Canvas canvas;
    /** The side the shadows fall on. */
    private final int shadowSide;
    /** Mixes the colors. */
    private final Tone tone = new Tone();
    /** The color away from the sun. */
    private int dark;
    /** The color towards the sun. */
    private int bright;
    /** <code>true</code> when the tree is in the sun. */
    private boolean sunny;
    /** The column of the foot of the tree. */
    private double x;
    /** The height of the tree, in pixels. */
    private double height;
    /** The half of the width of the tree against its height. */
    private double width;
    /** The tiers of branches. */
    private int tiers;
    /** What makes a tree different from the next one. */
    private int variety;
    /** The snow from which the last pixel is white, from 0 to 1. */
    private double hold;
    /** Tells whether snow covers the tree. */
    private boolean snowy;

    /**
     * Create the painter.
     * 
     * @param canvas The picture.
     * @param shadowSide The side the shadows fall on.
     */
    ConiferPainter(Canvas canvas, int shadowSide)
    {
        super();
        this.canvas = canvas;
        this.shadowSide = shadowSide;
    }

    /**
     * Set the colors.
     * 
     * @param away The color away from the sun.
     * @param towards The color towards the sun.
     * @param inSun <code>true</code> when the tree is in the sun.
     */
    void setColors(int away, int towards, boolean inSun)
    {
        dark = away;
        bright = towards;
        sunny = inSun;
    }

    /**
     * Paint a tree.
     * 
     * @param footX The column of its foot.
     * @param footY The line of its foot.
     * @param size Its height, in pixels.
     * @param look Its look, from 0 to 1.
     * @param inSnow <code>true</code> when snow covers it.
     */
    void paint(double footX, double footY, double size, double look, boolean inSnow)
    {
        x = footX;
        height = size;
        width = 0.235 * (0.85 + 0.3 * look);
        variety = (int) (look * 65536);
        tiers = Math.clamp((int) (size / 4), 3, 9) - variety % 2;
        snowy = inSnow;
        paintShadow(footY);
        final double top = footY - size;
        final int reach = (int) Math.ceil(size * width) + 1;
        final int middle = (int) Math.floor(x);
        final int start = (int) Math.floor(top);
        final int lines = (int) Math.ceil(footY) - start;
        // Counted from the tree: it is the same on two parts of a picture that share it.
        for (int i = 0; i <= lines * (2 * reach + 1); i++)
        {
            final int line = i / (2 * reach + 1);
            final int column = i % (2 * reach + 1) - reach;
            if (canvas.isInside(middle + column, start + line))
            {
                final double down = (start + line + 0.5 - top) / size;
                final double cover = getCover(column, line, middle + column + 0.5 - x, down);
                canvas.blend(middle + column, start + line, tone, cover);
                if (snowy)
                {
                    canvas.addTree(middle + column, start + line, cover, hold);
                }
            }
        }
    }

    /**
     * Paint the shadow of a tree on the ground.
     * 
     * @param y The line of its foot.
     */
    private void paintShadow(double y)
    {
        final double wide = height * width * 0.75;
        final double end = x + shadowSide * height * 0.8;
        canvas.fill(canvas.getShadow(), 0.3, x, y - wide * 0.45, end, y + height * 0.2, x, y + wide * 0.4);
        canvas.fill(canvas.getShadow(), 0.2, x - wide, y, x, y - wide * 0.4, x + wide, y, x, y + wide * 0.4);
    }

    /**
     * Mix the color of a pixel of the tree and get how much it covers.
     * 
     * @param column The column from the trunk.
     * @param line The line from the top.
     * @param away How far it is on the right of the trunk, in pixels.
     * @param down How far it is from the top, from 0 to 1 at the foot.
     * @return The share, from 0 to 1.
     */
    private double getCover(int column, int line, double away, double down)
    {
        final double side = Math.abs(away) / height;
        // The branches hang: far from the trunk, a tier is lower.
        final double along = down / 0.95 - side * 0.42;
        if (along >= 1 || along < 0)
        {
            tone.set(TRUNK);
            hold = 1;
            return along >= 1 && side < 0.022 ? 0.8 : 0;
        }
        final int tier = Math.min(tiers - 1, (int) (along * tiers));
        final double low = along * tiers - tier;
        final double uneven = 0.86 + 0.28 * getChance(tier * 2 + (away > 0 ? 1 : 0), 0);
        final double half = width * Math.sqrt((tier + 0.35 + 0.65 * low) / tiers) * (0.6 + 0.4 * low) * uneven;
        final double needles = (getChance(column, line) - 0.5) * Math.min(1.6, height * 0.05);
        final double cover = Maths.clamp((half - side) * height + 0.5 + needles, 0, 1);
        if (cover > 0)
        {
            final double lit = Maths.smooth(0.3, -0.5, away * shadowSide / Math.max(0.5, half * height));
            tone.set(dark).mix(bright, lit * (0.55 + 0.45 * low)).tint(0.8 + 0.3 * low + 0.16 * needles);
            if (snowy)
            {
                final double shelf = low + 0.35 * getChance(column / 2, line / 2) - 0.2;
                final double white = variety % 97 / 97.0;
                hold = 0.1 + 0.42 * (1 - white) + 0.34 * (1 - Maths.smooth(0.3, 0.8, shelf));
                tone.mix(sunny ? Ink.SNOW : Ink.SNOW_COOL,
                         Maths.smooth(0.05, 0.6, shelf) * (0.5 + 0.42 * lit) * Maths.smooth(4, 12, height));
            }
        }
        return cover * 0.96;
    }

    /**
     * Get a chance of the tree.
     * 
     * @param first A number.
     * @param second Another one.
     * @return The chance, from 0 to 1.
     */
    private double getChance(int first, int second)
    {
        return Brush.getGrain(first + variety, second);
    }
}
