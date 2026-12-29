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
    /** The color of the rain. */
    private static final int RAIN = 0xFF5AB4F5;
    /** The rays of the sun, as the two ends of each one. */
    private static final double[] RAYS =
    {
        0, -0.36, 0, -0.48, 0.25, -0.25, 0.34, -0.34, 0.36, 0, 0.48, 0, 0.25, 0.25, 0.34, 0.34,
        0, 0.36, 0, 0.48, -0.25, 0.25, -0.34, 0.34, -0.36, 0, -0.48, 0, -0.25, -0.25, -0.34, -0.34
    };
    /** The lightning. */
    private static final double[] LIGHTNING =
    {
        0.06, 0.06, -0.1, 0.26, 0.02, 0.26, -0.06, 0.44, 0.14, 0.2, 0.03, 0.2
    };
    /** What falls, as a column and a line for each drop. */
    private static final double[] DROPS =
    {
        -0.24, 0.3, 0, 0.4, 0.24, 0.3
    };
    /** The puffs of a cloud, as a column, a line and a radius for each one. */
    private static final double[] PUFFS =
    {
        -0.24, 0.04, 0.17, 0.02, -0.08, 0.25, 0.28, 0.05, 0.16
    };
    /** The values of a puff. */
    private static final int PUFF = 3;
    /** The first column of the bottom of a cloud. */
    private static final double BOTTOM_X = -0.24;
    /** The first line of the bottom of a cloud. */
    private static final double BOTTOM_Y = 0.03;
    /** The width of the bottom of a cloud. */
    private static final double BOTTOM_WIDTH = 0.52;
    /** The height of the bottom of a cloud. */
    private static final double BOTTOM_HEIGHT = 0.18;
    /** How much higher a cloud is with something under it. */
    private static final double RAISED = 0.12;
    /** The values of a ray. */
    private static final int RAY = 4;
    /** The radius of the sun. */
    private static final double SUN_RADIUS = 0.27;
    /** The width of a line. */
    private static final double LINE = 0.07;
    /** The radius of a snowflake. */
    private static final double FLAKE = 0.065;
    /** Half of the width of a drop of rain. */
    private static final double DROP_WIDTH = 0.04;
    /** Half of the height of a drop of rain. */
    private static final double DROP_HEIGHT = 0.09;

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
     * @param sign Draws its shapes.
     * @param sky What the sky does.
     * @param snow Whether snow falls rather than rain.
     */
    void draw(Sign sign, Sky sky, boolean snow)
    {
        if (sky == Sky.CLEAR)
        {
            drawSun(sign);
        }
        else
        {
            sign.color(sky.isWet() ? DARK : CLOUD);
            drawCloud(sign, sky.isWet() ? -RAISED : 0);
            if (sky.isWet())
            {
                drawFall(sign, snow);
            }
            if (sky == Sky.STORM)
            {
                sign.color(SUN);
                sign.polygon(LIGHTNING, 0, points);
            }
        }
    }

    /**
     * Draw the sun.
     * 
     * @param sign Draws its shapes.
     */
    private static void drawSun(Sign sign)
    {
        sign.color(SUN);
        sign.circle(0, 0, SUN_RADIUS);
        sign.width(LINE);
        for (int i = 0; i < RAYS.length; i += RAY)
        {
            final int end = i + RAY / 2;
            sign.line(RAYS[i], RAYS[i + 1], RAYS[end], RAYS[end + 1]);
        }
    }

    /**
     * Draw a cloud.
     * 
     * @param sign Draws its shapes.
     * @param y The line of its middle.
     */
    private static void drawCloud(Sign sign, double y)
    {
        for (int i = 0; i < PUFFS.length; i += PUFF)
        {
            sign.circle(PUFFS[i], y + PUFFS[i + 1], PUFFS[i + 2]);
        }
        sign.rectangle(BOTTOM_X, y + BOTTOM_Y, BOTTOM_WIDTH, BOTTOM_HEIGHT);
    }

    /**
     * Draw what falls.
     * 
     * @param sign Draws its shapes.
     * @param snow Whether it is snow.
     */
    private static void drawFall(Sign sign, boolean snow)
    {
        sign.color(snow ? Sign.WHITE : RAIN);
        sign.width(LINE);
        for (int i = 0; i < DROPS.length; i += 2)
        {
            final double x = DROPS[i];
            final double y = DROPS[i + 1];
            if (snow)
            {
                sign.circle(x, y, FLAKE);
            }
            else
            {
                sign.line(x + DROP_WIDTH, y - DROP_HEIGHT, x - DROP_WIDTH, y + DROP_HEIGHT);
            }
        }
    }
}
