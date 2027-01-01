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
package com.b3dgs.snowcracy.parklife;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.snowpark.Feature;

/**
 * The shape of a feature along the slope, in meters from its start and above the snow. The pictures follow the same
 * figures.
 */
enum Profile
{
    /** The box. */
    BOX(1, 2.2, 8.2, 0.5, 0, 0, 0),
    /** The rail like a rainbow. */
    RAINBOW(1, 2, 8.5, 0.4, 1.1, 0, 0),
    /** The straight rail. */
    RAIL(1, 2.5, 12.5, 0.7, 0, 0, 0),
    /** The rail with bends. */
    KINK(1, 2.5, 12.5, 0.7, 0.6, 0, 0),
    /** The small jump. */
    JUMP_SMALL(2, 6, 10, 1.2, 0.5, 0.8, 17),
    /** The jump. */
    JUMP_MEDIUM(3, 9, 17, 2.2, 1, 1.6, 27),
    /** The big jump. */
    JUMP_BIG(4, 13, 26, 3.4, 1.7, 2.6, 42),
    /** The halfpipe. */
    HALFPIPE(0, 4, 68, 4, 1.8, 0, 0);

    /** The middle of the halfpipe, across the slope. */
    static final double PIPE_MIDDLE = 10;
    /** Half of its flat floor. */
    static final double PIPE_FLOOR = 5;
    /** The width of one of its walls. */
    static final double PIPE_WALL = 2.5;
    /** The features. */
    private static final Profile[] VALUES = values();
    /** How round the kickers are. */
    private static final double ROUND = 1.6;
    /** Where the rail with bends goes up. */
    private static final double RISE = 5.5;
    /** Where it goes down. */
    private static final double FALL = 8.5;

    /** Where the snow starts to rise. */
    final double start;
    /** Where the ramp ends. */
    final double lip;
    /** Where the rail, the table or the pipe ends. */
    final double end;
    /** The height at the end of the ramp. */
    final double high;
    /** How much higher the rail or the flight goes. */
    final double extra;
    /** The height of the table of a jump. */
    private final double table;
    /** Where the landing of a jump ends. */
    final double landing;

    /**
     * Create a shape.
     * 
     * @param start Where the snow starts to rise.
     * @param lip Where the ramp ends.
     * @param end Where the rail, the table or the pipe ends.
     * @param high The height at the end of the ramp.
     * @param extra How much higher the rail or the flight goes.
     * @param table The height of the table of a jump.
     * @param landing Where the landing of a jump ends.
     */
    Profile(double start, double lip, double end, double high, double extra, double table, double landing)
    {
        this.start = start;
        this.lip = lip;
        this.end = end;
        this.high = high;
        this.extra = extra;
        this.table = table;
        this.landing = landing;
    }

    /**
     * Get the shape of a feature.
     * 
     * @param feature The feature.
     * @return Its shape.
     */
    static Profile get(Feature feature)
    {
        return VALUES[feature.ordinal()];
    }

    /**
     * Get the height of what is ridden: the ramp, then the rail, or the table and the landing.
     * 
     * @param x The distance from the start of the feature.
     * @return The height, 0 on the snow around.
     */
    double getHeight(double x)
    {
        final double height;
        if (x <= start || x > Math.max(end, landing))
        {
            height = 0;
        }
        else if (x <= lip)
        {
            final double ramp = (x - start) / (lip - start);
            height = high * (landing > 0 ? Maths.pow(ramp, ROUND) : ramp);
        }
        else if (landing > 0)
        {
            height = x <= end ? table : table * (landing - x) / (landing - end);
        }
        else
        {
            height = high + extra * getShape((x - lip) / (end - lip), x);
        }
        return height;
    }

    /**
     * Get how high a rail is between its ends.
     * 
     * @param share The part of the rail before it.
     * @param x The distance from the start of the feature.
     * @return From 0 for its ends to 1 for the highest.
     */
    private double getShape(double share, double x)
    {
        return switch (this)
        {
            case RAINBOW -> Maths.sin(Math.PI * share);
            case KINK -> Maths.clamp(Math.min((x - RISE) / (FALL - RISE), (end - x) / (end - FALL)), 0, 1);
            default -> 0;
        };
    }

    /**
     * Get the height of the walls of the halfpipe.
     * 
     * @param y The distance from its near side.
     * @return The height.
     */
    double getWall(double y)
    {
        final double beside = (Math.abs(y - PIPE_MIDDLE) - PIPE_FLOOR) / PIPE_WALL;
        final double part = Maths.clamp(beside, 0, 1);
        return high * (1 - Math.sqrt(1 - part * part));
    }
}
