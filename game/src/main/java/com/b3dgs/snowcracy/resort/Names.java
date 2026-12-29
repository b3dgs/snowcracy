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
package com.b3dgs.snowcracy.resort;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;

/**
 * Draws names, each once until all are used. The words are in the strings files, under the same keys in each language.
 */
final class Names
{
    /** The number of forms of a summit. */
    private static final int PEAK_FORMS = 8;
    /** The number of names of summits. */
    private static final int PEAK_COUNT = 24;
    /** The number of names of runs. */
    private static final int RUN_COUNT = 56;
    /** The number of names of lifts. */
    private static final int LIFT_COUNT = 26;
    /** The number of names of towns. */
    private static final int TOWNS = 22;

    /** The generator of the names. */
    private final RandomSource random;
    /** The names of summits left. */
    private final List<Integer> peaks = new ArrayList<>();
    /** The names of runs left. */
    private final List<Integer> runs = new ArrayList<>();
    /** The names of lifts left. */
    private final List<Integer> lifts = new ArrayList<>();

    /**
     * Create the names.
     * 
     * @param random The generator of the names.
     */
    Names(RandomSource random)
    {
        super();
        this.random = random;
    }

    /**
     * Draw the name of a summit.
     * 
     * @return The name.
     */
    Text drawPeak()
    {
        return new Text("peak.form." + random.nextInt(PEAK_FORMS), "peak.name." + draw(peaks, PEAK_COUNT));
    }

    /**
     * Draw the name of a run.
     * 
     * @return The name.
     */
    Text drawRun()
    {
        return new Text("run.name." + draw(runs, RUN_COUNT));
    }

    /**
     * Draw the name of a lift.
     * 
     * @return The name.
     */
    Text drawLift()
    {
        return new Text("lift.name." + draw(lifts, LIFT_COUNT));
    }

    /**
     * Draw the name of a town.
     * 
     * @return The name.
     */
    Text drawTown()
    {
        return new Text("town." + random.nextInt(TOWNS));
    }

    /**
     * Draw a number.
     * 
     * @param left The numbers left, filled again when there is none.
     * @param count The count of numbers.
     * @return The number.
     */
    private int draw(List<Integer> left, int count)
    {
        if (left.isEmpty())
        {
            for (int i = 0; i < count; i++)
            {
                left.add(Integer.valueOf(i));
            }
        }
        return left.remove(random.nextInt(left.size())).intValue();
    }
}
