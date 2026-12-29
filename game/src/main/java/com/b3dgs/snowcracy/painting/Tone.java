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
 * A color being mixed, finer than a pixel can hold.
 */
final class Tone
{
    /** The bits of a channel. */
    private static final int BITS = 8;
    /** The place of the red channel. */
    private static final int RED_SHIFT = 2 * BITS;
    /** The highest value of a channel. */
    private static final int MAX = 255;
    /** Rounds a channel to the nearest value. */
    private static final double HALF = 0.5;

    /**
     * Get the mix of two colors.
     * 
     * @param from The first color.
     * @param to The second color.
     * @param share The share of the second color, from 0 to 1.
     * @return The color, opaque.
     */
    static int mix(int from, int to, double share)
    {
        return new Tone().set(from).mix(to, share).getColor();
    }

    /**
     * Get a lighter or darker color.
     * 
     * @param color The color.
     * @param factor What its channels are multiplied by.
     * @return The color, opaque.
     */
    static int tint(int color, double factor)
    {
        return new Tone().set(color).tint(factor).getColor();
    }

    /** The red channel. */
    private double red;
    /** The green channel. */
    private double green;
    /** The blue channel. */
    private double blue;

    /**
     * Create a black tone.
     */
    Tone()
    {
        super();
    }

    /**
     * Start from a color.
     * 
     * @param color The color.
     * @return The tone itself.
     */
    Tone set(int color)
    {
        red = color >> RED_SHIFT & MAX;
        green = color >> BITS & MAX;
        blue = color & MAX;
        return this;
    }

    /**
     * Start from another tone.
     * 
     * @param other The other tone.
     * @return The tone itself.
     */
    Tone set(Tone other)
    {
        red = other.red;
        green = other.green;
        blue = other.blue;
        return this;
    }

    /**
     * Add some of a color.
     * 
     * @param color The color.
     * @param share The share of the color, from 0 to 1.
     * @return The tone itself.
     */
    Tone mix(int color, double share)
    {
        red += ((color >> RED_SHIFT & MAX) - red) * share;
        green += ((color >> BITS & MAX) - green) * share;
        blue += ((color & MAX) - blue) * share;
        return this;
    }

    /**
     * Add some of another tone.
     * 
     * @param other The other tone.
     * @param share The share of the other tone, from 0 to 1.
     * @return The tone itself.
     */
    Tone mix(Tone other, double share)
    {
        red += (other.red - red) * share;
        green += (other.green - green) * share;
        blue += (other.blue - blue) * share;
        return this;
    }

    /**
     * Make it lighter or darker.
     * 
     * @param factor What its channels are multiplied by.
     * @return The tone itself.
     */
    Tone tint(double factor)
    {
        red *= factor;
        green *= factor;
        blue *= factor;
        return this;
    }

    /**
     * Make it lighter or darker by the same amount in each channel.
     * 
     * @param value What is added to its channels.
     * @return The tone itself.
     */
    Tone add(double value)
    {
        red += value;
        green += value;
        blue += value;
        return this;
    }

    /**
     * Get the nearest color.
     * 
     * @return The color, opaque.
     */
    int getColor()
    {
        return MAX << RED_SHIFT + BITS | round(red) << RED_SHIFT | round(green) << BITS | round(blue);
    }

    /**
     * Get the nearest value of a channel.
     * 
     * @param channel The channel.
     * @return The value, from 0 to {@link #MAX}.
     */
    private static int round(double channel)
    {
        return Maths.clamp((int) (channel + HALF), 0, MAX);
    }
}
