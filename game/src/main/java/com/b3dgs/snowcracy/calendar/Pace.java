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
 * @param daySeconds The length of a day at the first speed, in seconds.
 * @param speeds How many times faster each speed is than the first one, the slowest first.
 * @param quietDays The days in a second when there is nothing to do.
 * @param dayMinutes The length of a day at each speed of {@link Rhythm#DAY}, in minutes, the slowest first.
 */
public record Pace(double daySeconds, List<Double> speeds, double quietDays, List<Double> dayMinutes)
{
    /** The number of speeds of the season, one for each button. */
    public static final int COUNT = 3;
    /** The number of speeds of a day, one for each button. */
    public static final int DAY_COUNT = 4;
    /** The members of a pace in a file. */
    static final Schema SCHEMA = new Schema();
    /** The shortest day, in seconds: some days can still be computed in a step. */
    private static final double SHORTEST = 0.1;
    /** The seconds of a minute. */
    private static final double MINUTE = 60;
    /** The shortest day lived from hour to hour, in minutes. */
    private static final double SHORTEST_LIVED = 0.5;
    /** The most days in a second. */
    private static final double MOST = 30;
    /** The length of a day. */
    private static final Parameter<Double> DAY = SCHEMA.real("daySeconds")
                                                       .description("Seconds of a day at the first speed.")
                                                       .min(SHORTEST)
                                                       .required();
    /** The speeds. */
    private static final Parameter<List<Double>> FACTORS = SCHEMA.real("speeds")
                                                                 .min(1.0)
                                                                 .max(MOST)
                                                                 .list()
                                                                 .description("How many times faster each speed is.")
                                                                 .minCount(COUNT)
                                                                 .maxCount(COUNT)
                                                                 .required();
    /** The days in a second when there is nothing to do. */
    private static final Parameter<Double> QUIET = SCHEMA.real("quietDaysPerSecond")
                                                         .description("Days in a second with nothing to do.")
                                                         .min(SHORTEST)
                                                         .max(MOST)
                                                         .required();
    /** The lengths of a day lived from hour to hour. */
    private static final Parameter<List<Double>> LIVED = SCHEMA.real("dayMinutes")
                                                               .min(SHORTEST_LIVED)
                                                               .list()
                                                               .description("Minutes of a day lived hour by hour.")
                                                               .minCount(DAY_COUNT)
                                                               .maxCount(DAY_COUNT)
                                                               .required();

    /**
     * Create a pace.
     */
    public Pace
    {
        speeds = List.copyOf(speeds);
        dayMinutes = List.copyOf(dayMinutes);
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
        return new Pace(DAY.readDouble(file), FACTORS.read(file), QUIET.readDouble(file), LIVED.read(file));
    }

    /**
     * Get the number of speeds.
     * 
     * @param rhythm What the player lives.
     * @return The speeds.
     */
    public static int getCount(Rhythm rhythm)
    {
        return rhythm == Rhythm.DAY ? DAY_COUNT : COUNT;
    }

    /**
     * Get the days in a second.
     * 
     * @param rhythm What the player lives.
     * @param speed The index of the speed.
     * @return The days.
     */
    public double getDays(Rhythm rhythm, int speed)
    {
        return rhythm == Rhythm.DAY ? 1 / (dayMinutes.get(speed).doubleValue() * MINUTE) : getDays(speed);
    }

    /**
     * Get the days of a season in a second.
     * 
     * @param speed The index of the speed.
     * @return The days.
     */
    public double getDays(int speed)
    {
        return speeds.get(speed).doubleValue() / daySeconds;
    }

    /**
     * Get how fast a day lived from hour to hour passes.
     * 
     * @param speed The index of the speed.
     * @return How many times faster than at the first speed.
     */
    public double getHaste(int speed)
    {
        return dayMinutes.get(0).doubleValue() / dayMinutes.get(speed).doubleValue();
    }

    /**
     * Get the days in a second when there is nothing to do.
     * 
     * @param speed The index of the speed.
     * @return The days, at least as many as at this speed.
     */
    public double getQuietDays(int speed)
    {
        return Math.max(quietDays, getDays(speed));
    }
}
