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

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.Network.LiftPlan;

/**
 * Builds the lifts and runs of a mountain made by hand: the runs find their way on the real slopes from one
 * station to the next.
 */
final class DesignPlanner
{
    // CHECKSTYLE OFF: MagicNumber (limits of a station, each read once beside what it limits)

    /** How far from its place a station may be, in cells. */
    private static final int REACH = 5;

    /** The ground. */
    private final Survey survey;
    /** The plan. */
    private final Network network;
    /** Opens the runs. */
    private final RunPlanner runs;

    /**
     * Create the planner.
     * 
     * @param survey The ground.
     * @param network The plan.
     * @param runs Opens the runs.
     */
    DesignPlanner(Survey survey, Network network, RunPlanner runs)
    {
        super();
        this.survey = survey;
        this.network = network;
        this.runs = runs;
    }

    /**
     * Build the lifts and runs.
     * 
     * @param design What to build.
     * @return The runs without a fair way.
     */
    List<Design.RunLink> plan(Design design)
    {
        final List<Integer> cells = new ArrayList<>();
        cells.add(Integer.valueOf(network.getTown()));
        for (final Place place : design.stations().subList(1, design.stations().size()))
        {
            cells.add(Integer.valueOf(find(place)));
        }
        cells.forEach(cell -> network.addStation(cell.intValue()));
        for (final Design.LiftLink link : design.lifts())
        {
            final LiftPlan lift = new LiftPlan(cells.get(link.bottom()).intValue(), cells.get(link.top()).intValue());
            network.getLifts().add(lift);
            network.setType(lift, link.type());
        }
        final List<Design.RunLink> missing = new ArrayList<>();
        for (final Design.RunLink link : design.runs())
        {
            final int top = cells.get(link.top()).intValue();
            final int bottom = cells.get(link.bottom()).intValue();
            runs.setWinding(false);
            boolean open = runs.open(top, bottom, link.level()) != RunPlanner.NO_WAY;
            if (!open)
            {
                runs.forget();
                runs.setWinding(true);
                open = runs.open(top, bottom, link.level()) != RunPlanner.NO_WAY;
            }
            if (!open)
            {
                missing.add(link);
            }
        }
        runs.setWinding(false);
        return missing;
    }

    /**
     * Find the gentlest cell beside a place, in the area.
     * 
     * @param place The place.
     * @return The cell.
     */
    int find(Place place)
    {
        final int middle = Survey.getCell(place.u(), place.v());
        int found = middle;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < (2 * REACH + 1) * (2 * REACH + 1); i++)
        {
            final int column = i % (2 * REACH + 1) - REACH;
            final int row = i / (2 * REACH + 1) - REACH;
            final int cell = Maths.clamp(Survey.getRow(middle) + row, 0, Survey.SIDE - 1) * Survey.SIDE
                             + Maths.clamp(Survey.getColumn(middle) + column, 0, Survey.SIDE - 1);
            final double score = survey.getSlope(cell) + 0.03 * Math.sqrt((double) column * column + row * row);
            if (survey.isUsable(cell) && score < best)
            {
                best = score;
                found = cell;
            }
        }
        return found;
    }
}
