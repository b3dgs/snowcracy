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
import com.b3dgs.snowcracy.terrain.Exposure;

/**
 * Where the sun or the moon is, as the viewer of the map sees it: a direction of length 1.
 */
final class Body
{
    /** The degrees of half a turn. */
    private static final double HALF_TURN = 180;
    /** Cosine of the latitude of the area, about the one of the Alps: 45.5 degrees north. */
    private static final double LATITUDE_COS = Maths.cos(Math.toRadians(45.5));
    /** Sine of the latitude of the area. */
    private static final double LATITUDE_SIN = Maths.sin(Math.toRadians(45.5));
    /** Cosine of the lean of the axis of the Earth: 23.44 degrees. */
    private static final double LEAN_COS = Maths.cos(Math.toRadians(23.44));
    /** Sine of the lean of the axis of the Earth. */
    private static final double LEAN_SIN = Maths.sin(Math.toRadians(23.44));

    /** Its part to the right of the viewer. */
    private double x;
    /** Its part away from the viewer. */
    private double y;
    /** Its part up. */
    private double z = 1;

    /**
     * Get how far a body went around the axis of the Earth since the spring.
     * 
     * @param longitude How far it went along the path of the sun, in radians.
     * @return The angle, in radians.
     */
    static double getAscension(double longitude)
    {
        return Maths.angle(LEAN_COS * Maths.sin(longitude), Maths.cos(longitude));
    }

    /**
     * Create the body, straight above.
     */
    Body()
    {
        super();
    }

    /**
     * Place the body.
     * 
     * @param longitude How far it is along the path of the sun among the stars, in radians since the spring.
     * @param hour How far it turned to the west since it was in the south, in radians.
     * @param exposure The direction the main face looks at: the viewer looks the other way.
     */
    void set(double longitude, double hour, Exposure exposure)
    {
        final double high = LEAN_SIN * Maths.sin(longitude);
        final double side = Math.sqrt(1 - high * high);
        final double east = -side * Maths.sin(hour);
        final double north = high * LATITUDE_COS - side * LATITUDE_SIN * Maths.cos(hour);
        x = east * exposure.getNorthY() + north * exposure.getNorthX();
        y = north * exposure.getNorthY() - east * exposure.getNorthX();
        z = high * LATITUDE_SIN + side * LATITUDE_COS * Maths.cos(hour);
    }

    /**
     * Get its part to the right.
     * 
     * @return The part, from -1 to 1.
     */
    double getX()
    {
        return x;
    }

    /**
     * Get its part away from the viewer.
     * 
     * @return The part, from -1 behind the viewer to 1.
     */
    double getY()
    {
        return y;
    }

    /**
     * Get its part up.
     * 
     * @return The part, from -1 to 1.
     */
    double getZ()
    {
        return z;
    }

    /**
     * Get its height.
     * 
     * @return The height over the horizon, in degrees.
     */
    double getHeight()
    {
        return Maths.angle(z, Maths.length(x, y)) * HALF_TURN / Math.PI;
    }

    /**
     * Get its side.
     * 
     * @return The degrees from straight ahead, over 0 to the right.
     */
    double getSide()
    {
        return Maths.angle(x, y) * HALF_TURN / Math.PI;
    }
}
