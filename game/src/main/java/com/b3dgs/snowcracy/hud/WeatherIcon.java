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
package com.b3dgs.snowcracy.hud;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.snowcracy.weather.Sky;

/**
 * Draws what the sky does: the sun, a cloud, what falls from it and the lightning of a storm.
 */
final class WeatherIcon
{
    /** The color of the sun and of the lightning. */
    private static final int SUN = 0xFFFFC61E;
    /** The color of a cloud. */
    private static final int CLOUD = 0xFFD5E0F0;
    /** The color of a cloud of bad weather. */
    private static final int DARK = 0xFFA3B4CF;
    /** The color of the snow. */
    private static final int SNOW = 0xFFFFFFFF;
    /** The color of the rain. */
    private static final int RAIN = 0xFF5AB4F5;
    /** The rays of the sun, as the ends of each one. */
    private static final float[] RAYS =
    {
        0, -0.36F, 0, -0.48F, 0.25F, -0.25F, 0.34F, -0.34F, 0.36F, 0, 0.48F, 0, 0.25F, 0.25F, 0.34F, 0.34F,
        0, 0.36F, 0, 0.48F, -0.25F, 0.25F, -0.34F, 0.34F, -0.36F, 0, -0.48F, 0, -0.25F, -0.25F, -0.34F, -0.34F
    };
    /** The lightning. */
    private static final float[] LIGHTNING =
    {
        0.06F, 0.12F, -0.1F, 0.32F, 0.02F, 0.32F, -0.06F, 0.5F, 0.14F, 0.26F, 0.03F, 0.26F
    };
    /** What falls, as a column and a line for each drop. */
    private static final float[] DROPS =
    {
        -0.24F, 0.3F, 0, 0.4F, 0.24F, 0.3F
    };
    /** The puffs of a cloud, as a column, a line and a radius for each one. */
    private static final float[] PUFFS =
    {
        -0.24F, 0.04F, 0.17F, 0.02F, -0.08F, 0.25F, 0.28F, 0.05F, 0.16F
    };
    /** The values of a puff. */
    private static final int PUFF = 3;
    /** The first column of the bottom of a cloud. */
    private static final float BOTTOM_X = -0.24F;
    /** The first line of the bottom of a cloud. */
    private static final float BOTTOM_Y = 0.03F;
    /** The width of the bottom of a cloud. */
    private static final float BOTTOM_WIDTH = 0.52F;
    /** The height of the bottom of a cloud. */
    private static final float BOTTOM_HEIGHT = 0.18F;
    /** How much higher a cloud is with something under it. */
    private static final float RAISED = 0.12F;
    /** The values of a ray. */
    private static final int RAY = 4;
    /** The radius of the sun. */
    private static final float SUN_RADIUS = 0.27F;
    /** The width of a line. */
    private static final float LINE = 0.07F;
    /** The smallest width of a line, in pixels. */
    private static final float MIN_LINE = 1.5F;
    /** The radius of a snowflake. */
    private static final float FLAKE = 0.065F;
    /** Half of the width of a drop of rain. */
    private static final float DROP_WIDTH = 0.04F;
    /** Half of the height of a drop of rain. */
    private static final float DROP_HEIGHT = 0.09F;

    /** The points of the lightning, in pixels, set at each drawing. */
    private final float[] points = new float[LIGHTNING.length];

    /**
     * Create the drawer.
     */
    WeatherIcon()
    {
        super();
    }

    /**
     * Draw a sign.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param sky What the sky does.
     * @param snow Whether snow falls rather than rain.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     * @param size Its size, in pixels.
     */
    void draw(CommandBuffer commands, Shapes shapes, Sky sky, boolean snow, float x, float y, float size)
    {
        if (sky == Sky.CLEAR)
        {
            drawSun(commands, shapes, x, y, size);
        }
        else
        {
            final float top = sky == Sky.CLOUDY ? y : y - RAISED * size;
            drawCloud(commands, shapes, sky == Sky.CLOUDY ? CLOUD : DARK, x, top, size);
            if (sky.isWet())
            {
                drawFall(commands, shapes, snow, x, y, size);
            }
            if (sky == Sky.STORM)
            {
                drawLightning(commands, shapes, x, y - RAISED / 2 * size, size);
            }
        }
    }

    /**
     * Draw the sun.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     * @param size Its size, in pixels.
     */
    private static void drawSun(CommandBuffer commands, Shapes shapes, float x, float y, float size)
    {
        shapes.color(SUN).fillCircle(commands, x, y, SUN_RADIUS * size);
        shapes.width(Math.max(MIN_LINE, LINE * size));
        for (int i = 0; i < RAYS.length; i += RAY)
        {
            final int end = i + RAY / 2;
            shapes.line(commands,
                        x + RAYS[i] * size,
                        y + RAYS[i + 1] * size,
                        x + RAYS[end] * size,
                        y + RAYS[end + 1] * size);
        }
    }

    /**
     * Draw a cloud.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param color Its color.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     * @param size Its size, in pixels.
     */
    private static void drawCloud(CommandBuffer commands, Shapes shapes, int color, float x, float y, float size)
    {
        shapes.color(color);
        for (int i = 0; i < PUFFS.length; i += PUFF)
        {
            shapes.fillCircle(commands, x + PUFFS[i] * size, y + PUFFS[i + 1] * size, PUFFS[i + 2] * size);
        }
        shapes.fillRectangle(commands,
                             x + BOTTOM_X * size,
                             y + BOTTOM_Y * size,
                             BOTTOM_WIDTH * size,
                             BOTTOM_HEIGHT * size);
    }

    /**
     * Draw what falls.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param snow Whether it is snow.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     * @param size The size of the sign, in pixels.
     */
    private static void drawFall(CommandBuffer commands, Shapes shapes, boolean snow, float x, float y, float size)
    {
        shapes.color(snow ? SNOW : RAIN).width(Math.max(MIN_LINE, LINE * size));
        for (int i = 0; i < DROPS.length; i += 2)
        {
            final float column = x + DROPS[i] * size;
            final float line = y + DROPS[i + 1] * size;
            if (snow)
            {
                shapes.fillCircle(commands, column, line, FLAKE * size);
            }
            else
            {
                shapes.line(commands,
                            column + DROP_WIDTH * size,
                            line - DROP_HEIGHT * size,
                            column - DROP_WIDTH * size,
                            line + DROP_HEIGHT * size);
            }
        }
    }

    /**
     * Draw the lightning.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param x The column of its middle, in pixels.
     * @param y The line of the middle of the cloud, in pixels.
     * @param size The size of the sign, in pixels.
     */
    private void drawLightning(CommandBuffer commands, Shapes shapes, float x, float y, float size)
    {
        for (int i = 0; i < points.length; i += 2)
        {
            points[i] = x + LIGHTNING[i] * size;
            points[i + 1] = y + LIGHTNING[i + 1] * size;
        }
        shapes.color(SUN).fillPolygon(commands, points);
    }
}
