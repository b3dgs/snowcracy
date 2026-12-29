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
package com.b3dgs.snowcracy.daylight;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The colors the light of the hour gives, from 0 to 1, 1 being those of the printed map in the middle of the day: warm
 * when the sun is low, blue in the night, less dark under the moon.
 */
public final class Light
{
    /** The number of colors: red, green and blue. */
    public static final int COLORS = 3;
    /** The height of the sun under which the moon takes its place, in degrees. */
    static final double DUSK = -8;
    // CHECKSTYLE OFF: MagicNumber (tables)
    /** The heights of the sun in the tables, in degrees. */
    private static final double[] HEIGHTS =
    {
        -13, -8, -4, 0, 3, 8, 18
    };
    /** What the sun lights at each height. */
    private static final double[][] SUNNY =
    {
        {
            0.27, 0.34, 0.56
        },
        {
            0.33, 0.39, 0.63
        },
        {
            0.56, 0.50, 0.66
        },
        {
            0.94, 0.66, 0.58
        },
        {
            1, 0.77, 0.57
        },
        {
            1, 0.92, 0.79
        },
        {
            1, 1, 1
        }
    };
    /** What it does not light. */
    private static final double[][] SHADY =
    {
        {
            0.27, 0.34, 0.56
        },
        {
            0.33, 0.39, 0.63
        },
        {
            0.42, 0.45, 0.68
        },
        {
            0.50, 0.53, 0.75
        },
        {
            0.58, 0.62, 0.82
        },
        {
            0.74, 0.79, 0.93
        },
        {
            0.90, 0.93, 0.99
        }
    };
    /** What a full moon adds. */
    private static final double[] MOON =
    {
        0.15, 0.17, 0.18
    };
    // CHECKSTYLE ON: MagicNumber
    /** The least light on what falls. */
    private static final double LEAST = 0.4;
    /** The opacity of a color, before its channels. */
    private static final int OPAQUE = 0xFF;
    /** The bits of a channel of a color. */
    private static final int CHANNEL = 8;
    /** The largest value of a channel. */
    private static final int MOST = 255;
    /** The height of the moon from which it gives all its light, in degrees. */
    private static final double MOON_HEIGHT = 12;
    /** The height of the sun under which only the moon lights, in degrees. */
    private static final double NIGHT = -13;
    /** How much clouds mix what is lit and what is not. */
    private static final double DIFFUSE = 0.85;
    /** The height of the sun from which the whole mountain is lit, in degrees. */
    private static final double WHOLE = 7;
    /** The height of the sun at which its light leaves the summits, in degrees. */
    private static final double NONE = -4;
    /** The share of the mountain under which the last light is, when the sun is gone. */
    private static final double TOP = 1.2;
    /** The same when all of it is lit. */
    private static final double BOTTOM = -0.2;

    /** What is lit. */
    private final double[] lit =
    {
        1, 1, 1
    };
    /** What is not. */
    private final double[] shade =
    {
        1, 1, 1
    };
    /** Where the light comes from. */
    private Body source = new Body();
    /** The share of the mountain in the shadow of the ranges around. */
    private double reach;

    /**
     * Create the light of the middle of the day.
     */
    public Light()
    {
        super();
    }

    /**
     * Take the light of an hour.
     * 
     * @param heavens The sun and the moon.
     * @param clouds The share of the sky under clouds, from 0 to 1.
     * @param depth How much of it is shown, from 0 to 1.
     */
    void set(Heavens heavens, double clouds, double depth)
    {
        final double height = heavens.getSun().getHeight();
        final boolean night = height < DUSK;
        source = night ? heavens.getMoon() : heavens.getSun();
        reach = night ? BOTTOM : Maths.mix(BOTTOM, TOP, Maths.clamp((WHOLE - height) / (WHOLE - NONE), 0, 1));
        final double moon = heavens.getMoonlight()
                            * Maths.smooth(0, MOON_HEIGHT, heavens.getMoon().getHeight())
                            * Maths.smooth(-DUSK, -NIGHT, -height);
        int index = 0;
        while (index < HEIGHTS.length - 2 && height > HEIGHTS[index + 1])
        {
            index++;
        }
        final double share = Maths.clamp((height - HEIGHTS[index]) / (HEIGHTS[index + 1] - HEIGHTS[index]), 0, 1);
        for (int i = 0; i < COLORS; i++)
        {
            final double low = Maths.mix(SHADY[index][i], SHADY[index + 1][i], share) + MOON[i] * moon / 2;
            final double high = Maths.mix(SUNNY[index][i], SUNNY[index + 1][i], share) + MOON[i] * moon * 2;
            final double diffuse = (low + high) / 2;
            lit[i] = Maths.mix(1, Maths.mix(high, diffuse, DIFFUSE * clouds), depth);
            shade[i] = Maths.mix(1, Maths.mix(low, diffuse, DIFFUSE * clouds), depth);
        }
    }

    /**
     * Get the light on what falls in front of the map, never too dark to be seen.
     * 
     * @return The color, opaque.
     */
    public int getTint()
    {
        int tint = OPAQUE;
        for (final double level : lit)
        {
            tint = tint << CHANNEL | (int) Math.round((LEAST + (1 - LEAST) * level) * MOST);
        }
        return tint;
    }

    /**
     * Get what is lit.
     * 
     * @param color The index of the color: red, green, blue.
     * @return The level, from 0 to 1.
     */
    public double getLit(int color)
    {
        return lit[color];
    }

    /**
     * Get what is not lit.
     * 
     * @param color The index of the color: red, green, blue.
     * @return The level, from 0 to 1.
     */
    public double getShade(int color)
    {
        return shade[color];
    }

    /**
     * Get where the light comes from.
     * 
     * @return The sun, or the moon in the night.
     */
    Body getSource()
    {
        return source;
    }

    /**
     * Get how high the shadow of the ranges around is: the last light of the evening is on the summits.
     * 
     * @return The share of the height of the mountain, under 0 when all is lit.
     */
    public double getReach()
    {
        return reach;
    }
}
