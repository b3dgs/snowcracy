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
package com.b3dgs.snowcracy.traffic;

import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.calendar.Rhythm;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.road.RoadDay;
import com.b3dgs.snowcracy.season.Season;

/**
 * How many vehicles are on the road at an hour, and which ones.
 * 
 * @param up The vehicles that go up, 1 for all those the road takes.
 * @param down Those that go down.
 * @param queue The share of the road under the town where they are in a queue.
 * @param pace How fast they drive, 1 on a clear road.
 * @param valley The share of the cars that stop in the valley.
 * @param heights The share of those that go up to the heights.
 * @param coaches The share of the coaches.
 * @param shuttles The share of the shuttles.
 * @param plough Whether the snow ploughs work.
 */
record Rush(double up,
            double down,
            double queue,
            double pace,
            double valley,
            double heights,
            double coaches,
            double shuttles,
            boolean plough)
{
    /** The vehicles when nobody comes to ski. */
    private static final double QUIET = 0.12;
    /** The vehicles at night. */
    private static final double NIGHT = 0.04;
    /** Those that go the other way at the hours when all come or leave. */
    private static final double OTHER = 0.25;
    /** The first hour when people come. */
    private static final double MORNING = 7;
    /** The hour after they came. */
    private static final double NOON = 11.5;
    /** The first hour when they leave. */
    private static final double EVENING = 15.5;
    /** The hour after they left. */
    private static final double END = 19.5;
    /** The last hour before the night. */
    private static final double LATE = 23;
    /** The first hour after it. */
    private static final double EARLY = 5;
    /** The queue for each more road the cars would need. */
    private static final double CROWD = 0.7;
    /** The longest queue. */
    private static final double LONGEST = 0.9;
    /** How fast they drive on snow. */
    private static final double SNOW = 0.6;
    /** The people in a coach against those in a car. */
    private static final double CROWDED = 12;

    /**
     * Get the vehicles of the hour.
     * 
     * @param season The days.
     * @return What is on the road.
     */
    static Rush of(Season season)
    {
        final double time = DayHours.getTime(season.getTime());
        final boolean lived = season.getRhythm() == Rhythm.DAY;
        final double hour = lived ? (time - Math.floor(time)) * DayHours.HOURS : MORNING;
        return of(season.getRoad().getDay(), season.isWinter(), hour);
    }

    /**
     * Get the vehicles of an hour.
     * 
     * @param day What the road is today.
     * @param winter Whether the lifts may run.
     * @param hour The hour.
     * @return What is on the road.
     */
    static Rush of(RoadDay day, boolean winter, double hour)
    {
        final boolean night = !isBetween(hour, EARLY, LATE);
        final double load = winter && !night ? Math.min(1, day.load()) : 0;
        final double few = night ? NIGHT : QUIET;
        final boolean come = isBetween(hour, MORNING, NOON);
        final double people = Math.max(1.0, day.getPeople());
        final boolean white = day.state().isWhite();
        return new Rush(getFlow(few, load, come),
                        getFlow(few, load, isBetween(hour, EVENING, END)),
                        come ? getQueue(load, day) : 0,
                        white ? SNOW : 1,
                        day.valley() / people,
                        day.heights() / people,
                        day.coaches() / CROWDED / people,
                        load > 0 ? getShuttles(day) : 0,
                        white);
    }

    /**
     * Get how many vehicles go one way.
     * 
     * @param few Those that are always there.
     * @param load How full the road is now.
     * @param rush Whether it is the hour when all go this way.
     * @return How many, from 0 to 1.
     */
    private static double getFlow(double few, double load, boolean rush)
    {
        return Math.max(few, rush ? load : OTHER * load);
    }

    /**
     * Tell whether an hour is between two others.
     * 
     * @param hour The hour.
     * @param first The first one.
     * @param last The last one, excluded.
     * @return <code>true</code> if it is.
     */
    private static boolean isBetween(double hour, double first, double last)
    {
        return hour >= first && hour < last;
    }

    /**
     * Get the length of the queue at the entrance.
     * 
     * @param load How full the road is now.
     * @param day What the road is today.
     * @return The share of the road.
     */
    private static double getQueue(double load, RoadDay day)
    {
        return load > 0 ? Maths.clamp(CROWD * (day.load() - 1), 0, LONGEST) : 0;
    }

    /**
     * Get the share of the shuttles.
     * 
     * @param day What the road is today.
     * @return The share, from 0 to 1.
     */
    private static double getShuttles(RoadDay day)
    {
        final double riders = day.riders() / CROWDED / Math.max(1.0, day.getPeople());
        return day.shuttles() == 0 ? 0 : Math.min(1, OTHER + riders);
    }
}
