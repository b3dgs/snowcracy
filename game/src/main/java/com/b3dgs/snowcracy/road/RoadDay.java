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
package com.b3dgs.snowcracy.road;

import java.util.Arrays;
import java.util.PrimitiveIterator;

import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * What the road was on a morning: who came up, where they left their cars and how much time they lost.
 * 
 * @param state The state of the road.
 * @param town The visitors who parked in the town.
 * @param valley Those who parked in the valley.
 * @param heights Those who parked on the heights.
 * @param coaches Those who came by coach.
 * @param turned Those who turned back because of the queue.
 * @param refused Those who found no place to park.
 * @param load The cars against those that go up without any queue.
 * @param delay The time lost on the road, in minutes.
 * @param lost The time those who came today lost on the whole way, in minutes.
 * @param waiting The time those who take a shuttle wait for it, in minutes.
 * @param riders Those who need a shuttle.
 * @param shuttles The shuttles at work.
 */
public record RoadDay(RoadState state,
                      int town,
                      int valley,
                      int heights,
                      int coaches,
                      int turned,
                      int refused,
                      double load,
                      double delay,
                      double lost,
                      double waiting,
                      int riders,
                      int shuttles)
{
    /** The name of the state in a saved game. */
    private static final String STATE_KEY = "state";
    /** The name of the people. */
    private static final String PEOPLE_KEY = "people";
    /** The name of the times and of the load. */
    private static final String TIMES_KEY = "times";
    /** The people in a saved game: town, valley, heights, coaches, turned, refused, riders, shuttles. */
    private static final int PEOPLE = 8;
    /** The times in a saved game: load, delay, lost, waiting. */
    private static final int TIMES = 4;

    /**
     * Get a day when nobody comes.
     * 
     * @param state The state of the road.
     * @param shuttles The shuttles that wait.
     * @return The day.
     */
    static RoadDay rest(RoadState state, int shuttles)
    {
        return new RoadDay(state, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, shuttles);
    }

    /**
     * Read the day again from a saved game.
     * 
     * @param file What was written.
     * @return The day.
     */
    static RoadDay read(StateReader file)
    {
        final int[] numbers = new int[PEOPLE];
        file.fill(PEOPLE_KEY, numbers);
        final PrimitiveIterator.OfInt people = Arrays.stream(numbers).iterator();
        final double[] minutes = new double[TIMES];
        file.fill(TIMES_KEY, minutes);
        final PrimitiveIterator.OfDouble times = Arrays.stream(minutes).iterator();
        // In the order they are written.
        return new RoadDay(file.getEnum(STATE_KEY, RoadState.CLEAR),
                           people.nextInt(),
                           people.nextInt(),
                           people.nextInt(),
                           people.nextInt(),
                           people.nextInt(),
                           people.nextInt(),
                           times.nextDouble(),
                           times.nextDouble(),
                           times.nextDouble(),
                           times.nextDouble(),
                           people.nextInt(),
                           people.nextInt());
    }

    /**
     * Write the day for a saved game.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        file.put(STATE_KEY, state);
        file.put(PEOPLE_KEY, town, valley, heights, coaches, turned, refused, riders, shuttles);
        file.put(TIMES_KEY, load, delay, lost, waiting);
    }

    /**
     * Get the visitors who came for the day.
     * 
     * @return The visitors.
     */
    public int getPeople()
    {
        return town + valley + heights + coaches;
    }

    /**
     * Get those who wanted to come and could not.
     * 
     * @return The people.
     */
    public int getAway()
    {
        return turned + refused;
    }

    /**
     * Get those who parked somewhere away from the town.
     * 
     * @param park The place.
     * @return The people.
     */
    public int getPeople(CarPark park)
    {
        return park == CarPark.VALLEY ? valley : heights;
    }

    /**
     * Tell whether there is a queue on the road.
     * 
     * @return <code>true</code> if there is.
     */
    public boolean isJam()
    {
        return load > 1;
    }
}
