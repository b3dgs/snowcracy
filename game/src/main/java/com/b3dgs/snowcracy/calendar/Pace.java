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
package com.b3dgs.snowcracy.calendar;

import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * How fast the time runs. The values are found by playing.
 * 
 * @param dayMinutes The length of a day at the normal speed, in minutes.
 * @param fastSeconds The length of a day at the fast speed, in seconds.
 * @param flyingDays The days in a second at the speeds where the days fly by, the slowest first.
 */
public record Pace(double dayMinutes, double fastSeconds, List<Double> flyingDays)
{
    /** The index of the normal speed. */
    public static final int NORMAL = 0;
    /** The index of the fast speed. */
    public static final int FAST = 1;
    /** The index of the first speed where the days fly by. */
    public static final int FLYING = 2;
    /** The number of speeds, one for each button. */
    public static final int COUNT = 4;
    /** The members of a pace in a file. */
    static final Schema SCHEMA = new Schema();
    /** The seconds of a minute. */
    private static final double MINUTE = 60;
    /** The shortest normal day, in minutes. */
    private static final double SHORTEST = 0.5;
    /** The shortest fast day, in seconds: the eye can follow the light of the hours. */
    private static final double SHORTEST_FAST = 8;
    /** The most days in a second: one a step at most. */
    private static final double MOST = 60;
    /** The length of a normal day. */
    private static final Parameter<Double> DAY = SCHEMA.real("dayMinutes")
                                                       .description("Minutes of a day at the normal speed.")
                                                       .min(SHORTEST)
                                                       .required();
    /** The length of a fast day. */
    private static final Parameter<Double> FASTER = SCHEMA.real("fastDaySeconds")
                                                          .description("Seconds of a day at the fast speed.")
                                                          .min(SHORTEST_FAST)
                                                          .required();
    /** The speeds where the days fly by. */
    private static final Parameter<List<Double>> DAYS = SCHEMA.real("flyingDaysPerSecond")
                                                              .min(1.0)
                                                              .max(MOST)
                                                              .list()
                                                              .description("Days in a second when they fly by.")
                                                              .minCount(COUNT - FLYING)
                                                              .maxCount(COUNT - FLYING)
                                                              .required();

    /**
     * Create a pace.
     */
    public Pace
    {
        flyingDays = List.copyOf(flyingDays);
    }

    /**
     * Read a pace.
     * 
     * @param file The object of the file.
     * @return The pace.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    static Pace read(Configuration file)
    {
        return new Pace(DAY.readDouble(file), FASTER.readDouble(file), DAYS.read(file));
    }

    /**
     * Tell whether the days fly by at a speed, too fast to live their hours.
     * 
     * @param speed The index of the speed.
     * @return <code>true</code> if they do.
     */
    public static boolean isFlying(int speed)
    {
        return speed >= FLYING;
    }

    /**
     * Get the days in a second.
     * 
     * @param speed The index of the speed.
     * @return The days.
     */
    public double getDays(int speed)
    {
        final double days;
        if (isFlying(speed))
        {
            days = flyingDays.get(speed - FLYING).doubleValue();
        }
        else
        {
            days = 1 / (speed == NORMAL ? dayMinutes * MINUTE : fastSeconds);
        }
        return days;
    }

    /**
     * Get how fast the time runs.
     * 
     * @param speed The index of the speed.
     * @return How many times faster than at the normal speed.
     */
    public double getHaste(int speed)
    {
        return getDays(speed) / getDays(NORMAL);
    }
}
