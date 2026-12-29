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
import com.b3dgs.snowcracy.resort.Network.LiftPlan;

/**
 * Opens more runs, from the lifts down to other bottom stations: they weave the sectors together.
 */
final class SectorLinks
{
    // CHECKSTYLE OFF: MagicNumber (limits of a link, each read once beside what it limits)

    /** The ground. */
    private final Survey survey;
    /** The plan. */
    private final Network network;
    /** Opens the runs. */
    private final RunPlanner runs;
    /** The generator of the resort. */
    private final RandomSource random;

    /**
     * Create the links.
     * 
     * @param survey The ground.
     * @param network The plan.
     * @param runs Opens the runs.
     * @param random The generator of the resort.
     */
    SectorLinks(Survey survey, Network network, RunPlanner runs, RandomSource random)
    {
        super();
        this.survey = survey;
        this.network = network;
        this.runs = runs;
        this.random = random;
    }

    /**
     * Open the runs.
     */
    void plan()
    {
        final int goal = (int) (network.getLifts().size() * (2.3 + 0.6 * random.nextDouble()));
        for (final Link link : draw())
        {
            if (network.getRuns().size() < goal)
            {
                open(link);
            }
        }
    }

    /**
     * Get every possible link, in any order.
     * 
     * @return The links.
     */
    private List<Link> draw()
    {
        final List<Link> links = new ArrayList<>();
        for (final LiftPlan lift : network.getLifts())
        {
            for (final int station : network.getStations())
            {
                if (isWorth(lift.top(), station))
                {
                    links.add(new Link(lift.top(), station));
                }
            }
        }
        for (int i = links.size() - 1; i > 0; i--)
        {
            final int other = random.nextInt(i + 1);
            links.set(other, links.set(i, links.get(other)));
        }
        return links;
    }

    /**
     * Tell whether skiers may want to go down between two stations.
     * 
     * @param top The cell of the top.
     * @param bottom The cell of the bottom.
     * @return <code>true</code> if they may.
     */
    private boolean isWorth(int top, int bottom)
    {
        return top != bottom && network.isBottom(bottom)
               && survey.getAltitude(bottom) < survey.getAltitude(top) - 90
               && Survey.getDistance(top, bottom) < 3400;
    }

    /**
     * Open a run. One more way between two stations is welcome only at another level.
     * 
     * @param link The link.
     */
    private void open(Link link)
    {
        boolean done = false;
        for (final RunLevel level : RunLevel.draw(random))
        {
            final boolean known = network.getRuns()
                                         .stream()
                                         .anyMatch(run -> run.level() == level
                                                          && run.start().node() == link.top
                                                          && run.end().node() == link.bottom);
            done = done || !known && runs.open(link.top, link.bottom, level) > 0;
        }
    }

    /**
     * A way down between two stations.
     * 
     * @param top The cell of the top.
     * @param bottom The cell of the bottom.
     */
    private record Link(int top, int bottom)
    {
        // Values only.
    }
}
