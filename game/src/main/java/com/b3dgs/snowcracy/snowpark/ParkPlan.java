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
package com.b3dgs.snowcracy.snowpark;

import java.util.ArrayList;
import java.util.List;

/**
 * What stands in a park. It never changes: a change makes another plan.
 * 
 * @param fixtures What stands there.
 */
public record ParkPlan(List<Fixture> fixtures)
{
    /** The cells down the slope. */
    public static final int COLUMNS = 40;
    /** The cells across it. */
    public static final int ROWS = 10;
    /** The side of a cell, in meters. */
    public static final double CELL = 5;
    /** The length of the park, in meters. */
    public static final double LENGTH = COLUMNS * CELL;
    /** A park with nothing in it. */
    static final ParkPlan EMPTY = new ParkPlan(List.of());

    /**
     * Create a plan.
     */
    public ParkPlan
    {
        fixtures = List.copyOf(fixtures);
    }

    /**
     * Get what covers a cell.
     * 
     * @param column The column.
     * @param row The row.
     * @return What is there, <code>null</code> for nothing.
     */
    public Fixture get(int column, int row)
    {
        for (final Fixture fixture : fixtures)
        {
            if (fixture.isOn(column, row))
            {
                return fixture;
            }
        }
        return null;
    }

    /**
     * Tell whether a cell is in the park.
     * 
     * @param column The column.
     * @param row The row.
     * @return <code>true</code> if it is.
     */
    public static boolean isInside(int column, int row)
    {
        return column >= 0 && column < COLUMNS && row >= 0 && row < ROWS;
    }

    /**
     * Tell why something cannot stand somewhere.
     * 
     * @param fixture What would.
     * @return The problem.
     */
    ParkProblem check(Fixture fixture)
    {
        ParkProblem problem = ParkProblem.NONE;
        if (fixture.tx() < Fixture.RUN_IN
            || fixture.getEndX() > COLUMNS
            || fixture.ty() < 0
            || fixture.getEndY() > ROWS)
        {
            problem = ParkProblem.OUTSIDE;
        }
        for (int i = 0; i < fixtures.size() && problem != ParkProblem.OUTSIDE; i++)
        {
            if (fixtures.get(i).isOver(fixture))
            {
                problem = ParkProblem.OCCUPIED;
            }
            else if (fixtures.get(i).isNear(fixture) && problem == ParkProblem.NONE)
            {
                problem = ParkProblem.RUN_IN;
            }
        }
        return problem;
    }

    /**
     * Get the plan with something more.
     * 
     * @param fixture What is added.
     * @return The other plan.
     */
    ParkPlan with(Fixture fixture)
    {
        final List<Fixture> all = new ArrayList<>(fixtures);
        all.add(fixture);
        return new ParkPlan(all);
    }

    /**
     * Get the plan without something.
     * 
     * @param fixture What is removed.
     * @return The other plan.
     */
    ParkPlan without(Fixture fixture)
    {
        final List<Fixture> all = new ArrayList<>(fixtures);
        all.remove(fixture);
        return new ParkPlan(all);
    }
}
