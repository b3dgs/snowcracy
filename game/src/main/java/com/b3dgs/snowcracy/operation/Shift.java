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
package com.b3dgs.snowcracy.operation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * What a groomer does in a night.
 */
public final class Shift
{
    /** The index of each run. */
    private final List<Integer> runs = new ArrayList<>();
    /** The work, in kilometers of a usual night. */
    private double work;

    /**
     * Create without anything to do.
     */
    Shift()
    {
        super();
    }

    /**
     * Add a run.
     * 
     * @param run The index of the run.
     * @param more Its work, in kilometers of a usual night.
     */
    void add(int run, double more)
    {
        runs.add(Integer.valueOf(run));
        work += more;
    }

    /**
     * Get the runs.
     * 
     * @return The index of each run, which cannot be changed.
     */
    public List<Integer> getRuns()
    {
        return Collections.unmodifiableList(runs);
    }

    /**
     * Get the work.
     * 
     * @return The work, in kilometers of a usual night.
     */
    public double getWork()
    {
        return work;
    }
}
