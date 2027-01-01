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
package com.b3dgs.snowcracy.crowd;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The trails the skiers leave on the runs when they are too fast to be followed, as on a picture taken with a long
 * exposure. They are kept on each run and not for each skier, so that they go all along its bends. A trail is in the
 * color of a jacket, whole where the skier is, and fades smoothly behind.
 */
final class Streaks
{
    /** The ways down a run, side by side: the skiers on two of them leave two trails. */
    static final int LANES = 3;
    /** The distance between two places that keep a trail, in meters. */
    private static final double STEP = 20;
    /** The time a trail takes to lose two thirds of its strength, in seconds. */
    private static final double LASTING = 0.08;
    /** The part a skier adds of what is missing of a whole trail. */
    private static final double GAIN = 0.9;
    /** The strength under which nothing is seen. */
    private static final double DARK = 0.01;
    /** The time to take the place of the skiers or to give it back, in seconds. */
    private static final double FADE = 0.4;
    /** The colors of the jackets, none of them the color of a level of the runs. */
    private static final int[] JACKETS =
    {
        0xFF7A00, 0xE0218A, 0x7A35E0, 0x00A0A8, 0xF2A900
    };

    /** The strength of the trail at each place of each lane of each leg, from 0 to 1. */
    private double[][] trails = {};
    /** The color of the last skier at each of these places. */
    private int[][] colors = {};
    /** How much the trails take the place of the skiers, from 0 to 1. */
    private double strength;

    /**
     * Create without any trail.
     */
    Streaks()
    {
        super();
    }

    /**
     * Take the lines of a day, without any trail.
     * 
     * @param tracks The line of each leg.
     */
    void open(Track[] tracks)
    {
        trails = new double[tracks.length * LANES][];
        colors = new int[trails.length][];
        for (int i = 0; i < trails.length; i++)
        {
            trails[i] = new double[(int) Math.ceil(tracks[i / LANES].getLength() / STEP) + 1];
            colors[i] = new int[trails[i].length];
        }
    }

    /**
     * Let the trails fade.
     * 
     * @param seconds The time of the player, in seconds.
     * @param shown Whether the skiers are too fast to be followed.
     */
    void update(double seconds, boolean shown)
    {
        strength = Maths.clamp(strength + (shown ? seconds : -seconds) / FADE, 0, 1);
        final double left = Math.exp(-seconds / LASTING);
        for (final double[] trail : trails)
        {
            for (int i = 0; i < trail.length; i++)
            {
                trail[i] = trail[i] < DARK ? 0 : trail[i] * left;
            }
        }
    }

    /**
     * Let a skier pass.
     * 
     * @param leg The index of the leg.
     * @param number The number of the party, which gives its lane and its color.
     * @param from The part of the way done before, from 0 to 1.
     * @param to The part of the way done after, from 0 to 1.
     */
    void pass(int leg, int number, double from, double to)
    {
        final int index = leg * LANES + number % LANES;
        final double[] trail = trails[index];
        final int color = JACKETS[number / LANES % JACKETS.length];
        final int last = trail.length - 1;
        // The places passed since the last time only, with the end of the way once it is reached.
        final int end = to >= 1 ? trail.length : (int) Math.ceil(to * last);
        for (int i = (int) Math.ceil(from * last); i < end; i++)
        {
            trail[i] += (1 - trail[i]) * GAIN;
            colors[index][i] = color;
        }
    }

    /**
     * Tell whether there is a trail at a place.
     * 
     * @param leg The index of the leg.
     * @param share The part of the way, from 0 to 1.
     * @return <code>true</code> if there is one on any lane.
     */
    boolean isMarked(int leg, double share)
    {
        boolean marked = false;
        for (int lane = 0; lane < LANES && !marked; lane++)
        {
            marked = getTrail(leg, lane, share) > 0;
        }
        return marked;
    }

    /**
     * Get the strength of a trail at a place.
     * 
     * @param leg The index of the leg.
     * @param lane The lane, from 0 to {@link #LANES} excluded.
     * @param share The part of the way, from 0 to 1.
     * @return The strength, from 0 to 1.
     */
    double getTrail(int leg, int lane, double share)
    {
        final double[] trail = trails[leg * LANES + lane];
        final double place = share * (trail.length - 1);
        final int first = (int) place;
        return Maths.mix(trail[first], trail[Math.min(first + 1, trail.length - 1)], place - first);
    }

    /**
     * Get the color of a trail at a place.
     * 
     * @param leg The index of the leg.
     * @param lane The lane, from 0 to {@link #LANES} excluded.
     * @param share The part of the way, from 0 to 1.
     * @return The color, without opacity.
     */
    int getColor(int leg, int lane, double share)
    {
        final int[] line = colors[leg * LANES + lane];
        return line[(int) Math.round(share * (line.length - 1))];
    }

    /**
     * Get how much the trails take the place of the skiers.
     * 
     * @return From 0 to 1.
     */
    double getStrength()
    {
        return strength;
    }
}
