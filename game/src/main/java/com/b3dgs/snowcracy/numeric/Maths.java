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
package com.b3dgs.snowcracy.numeric;

import com.b3dgs.lionengine.Angles;

/**
 * The functions of the map generator: interpolation, and the functions of angles and powers, each with the same result
 * on every system, since a seed must give the same map everywhere.
 */
public final class Maths
{
    /**
     * Keep a value between two bounds.
     * 
     * @param value The value.
     * @param min The lowest result.
     * @param max The highest result.
     * @return The value, or the nearest bound.
     */
    public static double clamp(double value, double min, double max)
    {
        // Math.clamp is missing on Android and iOS.
        double kept = value;
        if (value < min)
        {
            kept = min;
        }
        else if (value > max)
        {
            kept = max;
        }
        return kept;
    }

    /**
     * Keep an index between two bounds.
     * 
     * @param value The index.
     * @param min The lowest result.
     * @param max The highest result.
     * @return The index, or the nearest bound.
     */
    public static int clamp(int value, int min, int max)
    {
        // Math.clamp is missing on Android and iOS.
        int kept = value;
        if (value < min)
        {
            kept = min;
        }
        else if (value > max)
        {
            kept = max;
        }
        return kept;
    }

    /**
     * Get a smooth step: 0 up to a bound, 1 from the other one on, with a soft start and a soft end between them.
     * 
     * @param from The bound where the result is 0.
     * @param to The bound where the result is 1, lower than the other one for a falling step.
     * @param value The value.
     * @return The step, from 0 to 1.
     */
    public static double smooth(double from, double to, double value)
    {
        return ease(clamp((value - from) / (to - from), 0, 1));
    }

    /**
     * Give a share a soft start and a soft end.
     * 
     * @param share The share, from 0 to 1.
     * @return The eased share, from 0 to 1.
     */
    public static double ease(double share)
    {
        return share * share * (1 + 2 * (1 - share));
    }

    /**
     * Get the value at a share of the way between two others.
     * 
     * @param from The value at 0.
     * @param to The value at 1.
     * @param share The share.
     * @return The value.
     */
    public static double mix(double from, double to, double share)
    {
        return from + (to - from) * share;
    }

    /**
     * Get the length of a vector.
     * 
     * @param x The horizontal part.
     * @param y The vertical part.
     * @return The length.
     */
    public static double length(double x, double y)
    {
        return Math.sqrt(x * x + y * y);
    }

    /**
     * Get a sine.
     * 
     * @param radians The angle, in radians.
     * @return The sine.
     */
    public static double sin(double radians)
    {
        return Angles.sin(Math.toDegrees(radians));
    }

    /**
     * Get a cosine.
     * 
     * @param radians The angle, in radians.
     * @return The cosine.
     */
    public static double cos(double radians)
    {
        return Angles.cos(Math.toDegrees(radians));
    }

    /**
     * Get the angle of a vector.
     * 
     * @param y The vertical part.
     * @param x The horizontal part.
     * @return The angle, in radians.
     */
    public static double angle(double y, double x)
    {
        return StrictMath.atan2(y, x);
    }

    /**
     * Get the angle between two directions, whichever comes first.
     * 
     * @param first The first direction, in radians.
     * @param second The second direction, in radians.
     * @return The angle, in radians, from 0 to half a turn.
     */
    public static double turn(double first, double second)
    {
        final double difference = Math.abs(first - second);
        return Math.min(difference, 2 * Math.PI - difference);
    }

    /**
     * Get a power.
     * 
     * @param value The value, 0 or more.
     * @param exponent The exponent.
     * @return The power.
     */
    public static double pow(double value, double exponent)
    {
        return StrictMath.pow(value, exponent);
    }

    /**
     * Get the exponential.
     * 
     * @param value The value.
     * @return Its exponential.
     */
    public static double exp(double value)
    {
        return StrictMath.exp(value);
    }

    /**
     * Get the logarithm in base 2.
     * 
     * @param value The value, over 0.
     * @return Its logarithm.
     */
    public static double log2(double value)
    {
        return StrictMath.log(value) / StrictMath.log(2);
    }

    /**
     * Get the cubic curve through two values, bent by those around them.
     * 
     * @param before The value before the first one.
     * @param from The first value.
     * @param to The second value.
     * @param after The value after the second one.
     * @param share The share of the way from the first value to the second one.
     * @return The value of the curve.
     */
    public static double bend(double before, double from, double to, double after, double share)
    {
        // CHECKSTYLE OFF: MagicNumber (the coefficients of the Catmull-Rom curve)
        final double third = 3 * (from - to) + after - before;
        final double second = 2 * before - 5 * from + 4 * to - after;
        return from + share * (to - before + share * (second + share * third)) / 2;
        // CHECKSTYLE ON: MagicNumber
    }

    /**
     * Round a value to the single precision, on every system. The JavaScript page computes a cast to float, and what
     * follows from it, with the double precision until it is written in an array: the same area would get another
     * ground there. Call it for a value used before that.
     * 
     * @param value The value.
     * @return The nearest value of the single precision.
     */
    public static float round(double value)
    {
        return Float.intBitsToFloat(Float.floatToIntBits((float) value));
    }

    /**
     * Private constructor.
     */
    private Maths()
    {
        throw new UnsupportedOperationException();
    }
}
