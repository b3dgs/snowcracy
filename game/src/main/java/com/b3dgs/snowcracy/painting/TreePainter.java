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
import com.b3dgs.snowcracy.panorama.Panorama;

/**
 * Paints a conifer: a thin tip that widens in uneven tiers, its shadow on the snow and the snow on its branches.
 */
final class TreePainter
{
    // CHECKSTYLE OFF: MagicNumber (the shape of a tree, each read once beside what it does)

    /** The snow on the side of a tree away from the sun. */
    private static final int SHADED = 0xFF9CD2EC;

    /** The view. */
    private final Panorama panorama;
    /** The picture. */
    private final Canvas canvas;
    /** The side the shadows fall on. */
    private final int shadowSide;
    /** Mixes the colors. */
    private final Tone tone = new Tone();
    /** <code>true</code> when the tree is in the sun. */
    private boolean sunny;
    /** The snow from which the tree is white, from 0 to 1. */
    private double hold;
    /** The color away from the sun. */
    private int dark;
    /** The color towards the sun. */
    private int bright;

    /**
     * Create the painter.
     * 
     * @param subject What is painted.
     * @param canvas The picture.
     */
    TreePainter(Subject subject, Canvas canvas)
    {
        super();
        panorama = subject.panorama();
        shadowSide = subject.getShadowSide();
        this.canvas = canvas;
    }

    /**
     * Set the colors.
     * 
     * @param inSun <code>true</code> for a tree in the sun.
     * @param factor What the channels are multiplied by.
     * @param dry How dry the ground is, from 0 to 1.
     * @param v The place from front to back.
     */
    void setTone(boolean inSun, double factor, double dry, double v)
    {
        sunny = inSun;
        final double body = factor * (inSun ? 1 : 0.82);
        final double olive = (inSun ? 0.62 : 0.2) * dry * 0.7;
        final double haze = Maths.smooth(0.45, 3.1, v) * 0.7;
        dark = tone.set(Ink.TREE)
                   .mix(Ink.TREE_DRY, olive)
                   .tint(body)
                   .mix(Ink.DEEP, inSun ? 0.04 : 0.2)
                   .mix(Ink.HAZE, haze)
                   .getColor();
        bright = tone.set(Ink.TREE)
                     .mix(Ink.TREE_DRY, olive)
                     .tint(body * 1.15)
                     .mix(inSun ? Ink.TREE_LIT : Ink.SHADE, inSun ? 0.5 : 0.22)
                     .mix(Ink.HAZE, haze)
                     .getColor();
    }

    /**
     * Get the color away from the sun.
     * 
     * @return The color.
     */
    int getDark()
    {
        return dark;
    }

    /**
     * Get the color towards the sun.
     * 
     * @return The color.
     */
    int getBright()
    {
        return bright;
    }

    /**
     * Paint a tree.
     * 
     * @param x The column of its foot.
     * @param y The line of its foot.
     * @param height Its height, in pixels.
     * @param look The look of the tree, from 0 to 1.
     * @param snowy <code>true</code> when snow covers the ground.
     */
    void paint(int x, int y, double height, double look, boolean snowy)
    {
        paintShadow(x, y, height);
        hold = 0.12 + 0.5 * (1 - look);
        final int tiers = (int) Math.ceil(height);
        for (int i = 0; i < tiers; i++)
        {
            final int down = tiers - i;
            final double tier = 0.78 + 0.17 * (down % 3);
            final double half = Math.max(0.42, down / (double) tiers * height * 0.23 * tier)
                                * (0.85 + 0.3 * look)
                                * Math.max(0.8, panorama.getSize());
            paintTier(x, y - i, half, i % 2 == 0, snowy ? down % 3 : -1);
        }
        if (snowy && look > 0.7)
        {
            final int snow = sunny ? Ink.SNOW : Ink.SNOW_COOL;
            paintCap(x - shadowSide, (int) (y - height * 0.4), snow, 0.72);
            if (look > 0.88 && height > 5)
            {
                paintCap(x, (int) (y - height * 0.72), snow, 0.6);
            }
        }
    }

    /**
     * Get the color of the snow on a tree.
     * 
     * @param lit <code>true</code> towards the sun.
     * @return The color.
     */
    private int getSnow(boolean lit)
    {
        final int light = sunny ? Ink.SNOW : Ink.SNOW_COOL;
        return lit ? light : SHADED;
    }

    /**
     * Paint the snow that stays the longest on a tree.
     * 
     * @param x The column.
     * @param y The line.
     * @param color The color of the snow.
     * @param share How much it hides the tree, from 0 to 1.
     */
    private void paintCap(int x, int y, int color, double share)
    {
        canvas.blend(x, y, color, share);
        canvas.addTree(x, y, share, hold);
    }

    /**
     * Paint the shadow of a tree on the snow.
     * 
     * @param x The column of its foot.
     * @param y The line of its foot.
     * @param height Its height, in pixels.
     */
    private void paintShadow(int x, int y, double height)
    {
        final int length = (int) Math.round(height * 0.75);
        for (int i = 1; i <= length; i++)
        {
            canvas.blend(x + shadowSide * i, y + i / 4, canvas.getShadow(), 0.4 * (1 - i / (length + 1.0)));
        }
    }

    /**
     * Paint a line of a tree.
     * 
     * @param x The column of its middle.
     * @param y The line.
     * @param half Half of its width, in pixels.
     * @param even <code>true</code> on one line out of two: its middle is in the sun.
     * @param shelf The place in a tier of branches, 0 where they are the widest, -1 without snow.
     */
    private void paintTier(int x, int y, double half, boolean even, int shelf)
    {
        final int reach = (int) Math.ceil(half);
        for (int i = -reach; i <= reach; i++)
        {
            final boolean lit = i * shadowSide < 0 || i == 0 && even && sunny;
            final double share = 0.93 * Maths.clamp(half + 0.5 - Math.abs(i), 0, 1);
            tone.set(lit ? bright : dark);
            if (shelf >= 0)
            {
                tone.mix(getSnow(lit), (lit ? 0.94 : 0.66) - 0.13 * shelf);
                canvas.addTree(x + i, y, share, hold + 0.14 + 0.08 * shelf);
            }
            canvas.blend(x + i, y, tone, share);
        }
    }
}
