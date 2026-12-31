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
package com.b3dgs.snowcracy.scene;

/**
 * What passed since the start of a scene, with the clock of the player beside.
 */
final class Elapsed
{
    /** The number of update steps. */
    private long steps;
    /** The simulated time, in seconds. */
    private double time;
    /** The clock of the player. */
    private final WallClock clock = new WallClock();

    /**
     * Create with nothing passed.
     */
    Elapsed()
    {
        super();
    }

    /**
     * Add a step.
     * 
     * @param seconds Its duration, in seconds.
     */
    void add(double seconds)
    {
        steps++;
        time += seconds;
        clock.update(seconds);
    }

    /**
     * Get the number of update steps.
     * 
     * @return The number of steps.
     */
    long getSteps()
    {
        return steps;
    }

    /**
     * Get the simulated time.
     * 
     * @return The time, in seconds.
     */
    double getTime()
    {
        return time;
    }

    /**
     * Get the time on the clock of the player.
     * 
     * @return The minutes since midnight.
     */
    int getMinute()
    {
        return clock.getMinute();
    }
}
