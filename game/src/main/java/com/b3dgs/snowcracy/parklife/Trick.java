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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.snowpark.Feature;

/**
 * What a rider does on a feature: slide on a rail, fly over a jump, or go from a wall of a halfpipe to the other one.
 * Sometimes it falls. The places are in meters from the corner of the feature.
 */
final class Trick
{
    /** The chance to fall. */
    private static final double RISK = 0.05;
    /** How far a rider falls beside a rail, in meters. */
    private static final double BESIDE = 1.2;
    /** The part of a rail after which a fall happens. */
    private static final double MISSED = 0.4;
    /** How long a rider stays in the snow, in meters it would have done. */
    private static final double SITTING = 5;
    /** The length of the fall from the end of a rail, in meters. */
    private static final double DROP = 1.5;
    /** The least part of the landing that is flown over. */
    private static final double LEAST = 0.12;
    /** What is added to it at most. */
    private static final double MORE = 0.35;
    /** The length of a landing, in meters. */
    private static final double BENT = 3;
    /** The table from which a whole turn is not much. */
    private static final double LARGE = 10;
    /** How long it takes to go from a wall to the other one and to fly over it, in seconds. */
    private static final double PERIOD = 2.7;
    /** The part of this time on the snow. */
    private static final double SNOW = 0.52;
    /** The part of the way from a wall to the other one on the walls. */
    private static final double STEEP = 0.32;
    /** The distance in which the turns of a halfpipe grow and shrink, in meters. */
    private static final double GROWTH = 10;
    /** The size of a turn, a bit less than the walls. */
    private static final double SIZE = Profile.PIPE_FLOOR + Profile.PIPE_WALL * 0.98;
    /** The part of a turn done over a wall: half of it. */
    private static final double HALF = 0.5;
    /** Makes the middle of a flight as high as asked. */
    private static final double ARC = 4;
    /** The body turned to the far side. */
    private static final double QUARTER = 0.25;

    /** The random numbers. */
    private final RandomSource random;
    /** The feature. */
    private Feature feature;
    /** Its shape. */
    private Profile profile;
    /** Whether the rider falls. */
    private boolean falling;
    /** Where it lands, in meters. */
    private double landing;
    /** The turns in the air. */
    private int turns;
    /** How high it flies, against the usual height. */
    private double boost;
    /** The picture on a rail. */
    private int slide;
    /** The part done from a wall to the other one. */
    private double phase;
    /** The side it goes to: 1 for the far one, -1 for the near one. */
    private int side;
    /** Whether it flies over a wall this time. */
    private boolean flying;
    /** The place across the feature. */
    private double across;
    /** The height. */
    private double height;
    /** The height of what is under the rider. */
    private double ground;
    /** The picture. */
    private int pose;

    /**
     * Create without a feature.
     * 
     * @param random The random numbers.
     */
    Trick(RandomSource random)
    {
        super();
        this.random = random;
    }

    /**
     * Start a feature.
     * 
     * @param next The feature.
     */
    void start(Feature next)
    {
        feature = next;
        profile = Profile.get(next);
        falling = random.nextDouble() < RISK;
        landing = Maths.mix(profile.end, profile.landing, LEAST + MORE * random.nextDouble());
        turns = random.nextInt(profile.end - profile.lip > LARGE ? 1 : 0, 1) * (random.nextBoolean() ? 1 : -1);
        boost = Maths.mix(1 - QUARTER, 1 + QUARTER, random.nextDouble());
        slide = Pose.SLIDE + random.nextInt(0, 1);
        side = random.nextBoolean() ? 1 : -1;
        phase = SNOW / 2;
        flying = false;
        update(0, 0);
    }

    /**
     * Go on.
     * 
     * @param x The distance from the start of the feature, in meters.
     * @param seconds The time since the last call, in seconds.
     * @return <code>true</code> once the feature is over.
     */
    boolean update(double x, double seconds)
    {
        return switch (feature.getKind())
        {
            case SLIDE -> slide(x);
            case JUMP -> jump(x);
            case PIPE -> pipe(x, seconds);
        };
    }

    /**
     * Slide on a rail.
     * 
     * @param x The distance from the start, in meters.
     * @return <code>true</code> once it is over.
     */
    private boolean slide(double x)
    {
        final double part = (x - profile.lip) / (profile.end - profile.lip);
        across = feature.getRows() * Profile.PIPE_FLOOR / 2;
        ground = profile.getHeight(x);
        height = ground;
        if (falling && part > MISSED)
        {
            across -= BESIDE;
            ground = 0;
            height = 0;
            pose = Pose.FALLEN;
        }
        else if (part < 0)
        {
            pose = Pose.CROUCH;
        }
        else if (part < 1)
        {
            pose = slide;
        }
        else
        {
            final double fallen = Maths.clamp((x - profile.end) / DROP, 0, 1);
            height = profile.high * (1 - fallen * fallen);
            pose = Pose.LANDING;
        }
        return x > profile.end + DROP + (falling ? SITTING / 2 : 0);
    }

    /**
     * Fly over a jump.
     * 
     * @param x The distance from the start, in meters.
     * @return <code>true</code> once it is over.
     */
    private boolean jump(double x)
    {
        across = feature.getRows() * Profile.PIPE_FLOOR / 2;
        ground = profile.getHeight(x);
        height = ground;
        if (x < profile.lip)
        {
            pose = Pose.CROUCH;
        }
        else if (x < landing)
        {
            final double part = (x - profile.lip) / (landing - profile.lip);
            height = Maths.mix(profile.high, profile.getHeight(landing), part)
                     + profile.extra * boost * ARC * part * (1 - part);
            pose = Pose.getAir(turns * part);
        }
        else if (falling)
        {
            pose = Pose.FALLEN;
        }
        else
        {
            pose = x < landing + BENT ? Pose.LANDING : Pose.RIDE;
        }
        return x > profile.landing;
    }

    /**
     * Go from a wall of a halfpipe to the other one.
     * 
     * @param x The distance from the start, in meters.
     * @param seconds The time since the last call, in seconds.
     * @return <code>true</code> once it is over.
     */
    private boolean pipe(double x, double seconds)
    {
        phase += seconds / PERIOD;
        if (phase >= SNOW && !flying)
        {
            flying = x > GROWTH && x < profile.end - GROWTH;
            if (!flying)
            {
                turn();
            }
        }
        if (phase >= 1)
        {
            turn();
        }
        if (flying)
        {
            final double part = (phase - SNOW) / (1 - SNOW);
            across = Profile.PIPE_MIDDLE + side * SIZE;
            ground = profile.high;
            height = profile.high + profile.extra * boost * ARC * part * (1 - part);
            pose = Pose.getAir(side * (QUARTER + HALF * part));
        }
        else
        {
            final double part = phase / SNOW;
            final double size = SIZE * Maths.clamp(Math.min(x, profile.end - x) / GROWTH, 0, 1);
            across = Profile.PIPE_MIDDLE - side * size * Maths.cos(Math.PI * part);
            ground = profile.getWall(across);
            height = ground;
            pose = getPose(part);
        }
        return x > profile.end;
    }

    /**
     * Go to the other wall.
     */
    private void turn()
    {
        side = -side;
        phase = 0;
        flying = false;
    }

    /**
     * Get the picture between two walls.
     * 
     * @param part The part of the way done.
     * @return The column.
     */
    private int getPose(double part)
    {
        final boolean far = side > 0;
        final int found;
        if (part > 1 - STEEP)
        {
            found = far ? Pose.FAR_WALL : Pose.NEAR_WALL;
        }
        else
        {
            found = far ? Pose.FAR : Pose.NEAR;
        }
        return found;
    }

    /**
     * Get the place across the feature.
     * 
     * @return The distance from its near side, in meters.
     */
    double getAcross()
    {
        return across;
    }

    /**
     * Get the height of the rider.
     * 
     * @return The height above the slope, in meters.
     */
    double getHeight()
    {
        return height;
    }

    /**
     * Get the height of what is under the rider.
     * 
     * @return The height above the slope, in meters.
     */
    double getGround()
    {
        return ground;
    }

    /**
     * Get the picture.
     * 
     * @return The column.
     */
    int getPose()
    {
        return pose;
    }
}
