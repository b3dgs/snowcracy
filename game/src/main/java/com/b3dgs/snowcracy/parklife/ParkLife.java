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
import com.b3dgs.snowcracy.snowpark.ParkDay;
import com.b3dgs.snowcracy.snowpark.ParkPlan;
import com.b3dgs.snowcracy.townlife.Moment;
import com.b3dgs.snowcracy.visitors.Visitors;

/**
 * The riders seen in the snowpark: more of them when more people ride on that day.
 */
public final class ParkLife
{
    /** The most riders seen at once. */
    static final int MOST = 36;
    /** The people of the day for each rider seen. */
    private static final double PEOPLE = 14;
    /** The fewest riders of an open park. */
    private static final int LEAST = 4;
    /** The hour when they come. */
    private static final double OPENING = 9;
    /** The hour when nobody starts any more. */
    private static final double CLOSING = 16.75;
    /** The longest step, in seconds: nobody jumps through a feature after a pause. */
    private static final double LONGEST = 0.1;
    /** The steps that let the riders spread over the park before it is seen: two minutes. */
    private static final int BEFORE = 1200;
    /** How much more those on a snowboard like the parks. */
    private static final double LIKING = 4;
    /** The riders in a row at the top. */
    private static final int ROW = 6;
    /** The first place at the top, in meters. */
    private static final double TOP = -8;
    /** The distance between two rows, in meters. */
    private static final double BEHIND = 2.4;
    /** The first place across the slope, in meters. */
    private static final double SIDE = 17;
    /** The distance between two riders of a row, in meters. */
    private static final double BESIDE = 3;
    /** The distance by which a row is moved against the one before, in meters. */
    private static final double SHIFT = 1.4;

    /** All the riders, there or not. */
    private final Rider[] riders = new Rider[MOST];
    /** Those who are there, the farthest first. */
    private final Rider[] seen = new Rider[MOST];
    /** The number of those who are there. */
    private int count;
    /** The day they know. */
    private ParkDay known = ParkDay.NONE;
    /** Whether somebody starts to look at the park. */
    private boolean fresh;

    /**
     * Create an empty park.
     * 
     * @param seed The seed of what they do.
     */
    public ParkLife(long seed)
    {
        super();
        final RandomSource random = new RandomSource(seed);
        for (int i = 0; i < MOST; i++)
        {
            final int row = i / ROW;
            riders[i] = new Rider(random, TOP - row * BEHIND, SIDE + i % ROW * BESIDE - row % 2 * SHIFT);
        }
    }

    /**
     * Get the riders seen on a day.
     * 
     * @param people The people who ride on that day.
     * @return The riders.
     */
    static int getCount(int people)
    {
        return people == 0 ? 0 : Math.min(MOST, LEAST + (int) (people / PEOPLE));
    }

    /**
     * Start to look at the park: the riders of the hour are already on their way.
     */
    public void look()
    {
        fresh = true;
    }

    /**
     * Let them ride.
     * 
     * @param day The snowpark of the day.
     * @param plan All that stands in it.
     * @param moment The hour, and how fast it passes.
     * @param visitors Those of the day.
     * @param seconds The time since the last call, in seconds.
     */
    public void update(ParkDay day, ParkPlan plan, Moment moment, Visitors visitors, double seconds)
    {
        if (day != known)
        {
            known = day;
            for (final Rider rider : riders)
            {
                rider.check(day.getOpen());
            }
        }
        final boolean hour = moment.getHour() >= OPENING && moment.getHour() < CLOSING;
        final int most = hour ? getCount(day.getRiders()) : 0;
        final double boarders = LIKING * visitors.getSummary().getBoarding();
        final double boards = boarders / (boarders + 1 - visitors.getSummary().getBoarding());
        final double step = Math.min(LONGEST, seconds * moment.getHaste());
        for (int j = fresh ? BEFORE : 0; j > 0; j--)
        {
            ride(day, plan, most, boards, LONGEST);
        }
        fresh = false;
        ride(day, plan, most, boards, step);
        sort();
    }

    /**
     * Let all the riders go on.
     * 
     * @param day The snowpark of the day.
     * @param plan All that stands in it.
     * @param most The riders who may come.
     * @param boards The part of the people on a snowboard.
     * @param step The time that passes, in seconds.
     */
    private void ride(ParkDay day, ParkPlan plan, int most, double boards, double step)
    {
        for (int i = 0; i < MOST; i++)
        {
            riders[i].update(day.getOpen(), plan.fixtures(), i < most, boards, step);
        }
    }

    /**
     * Sort those who are there, the farthest first.
     */
    private void sort()
    {
        count = 0;
        for (final Rider rider : riders)
        {
            if (rider.isThere())
            {
                int place = count;
                while (place > 0 && seen[place - 1].getDepth() > rider.getDepth())
                {
                    seen[place] = seen[place - 1];
                    place--;
                }
                seen[place] = rider;
                count++;
            }
        }
    }

    /**
     * Count the riders who are there.
     * 
     * @return The riders.
     */
    public int getCount()
    {
        return count;
    }

    /**
     * Get a rider who is there.
     * 
     * @param index Its index, the farthest first.
     * @return The rider.
     */
    public Rider get(int index)
    {
        return seen[index];
    }
}
