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
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * The places where the ground suits a lift station.
 * 
 * @param bottoms The cells for a bottom station: gentle ground.
 * @param tops The cells for a top station: knolls, shoulders and benches.
 */
record LiftSites(List<Integer> bottoms, List<Integer> tops)
{
    // CHECKSTYLE OFF: MagicNumber (limits of the ground, each read once beside what it limits)

    /** The cells kept from the edges of the area. */
    private static final int MARGIN = 6;
    /** The cells around a place it is compared with. */
    private static final int[] AROUND =
    {
        4, 4 * Survey.SIDE, 3 * Survey.SIDE + 3, 3 * Survey.SIDE - 3
    };

    /**
     * Find the places.
     * 
     * @param survey The ground.
     * @param random The generator of the resort.
     * @return The places.
     */
    static LiftSites find(Survey survey, RandomSource random)
    {
        final LiftSites sites = new LiftSites(new ArrayList<>(), new ArrayList<>());
        final float[] reliefs = getReliefs(survey);
        for (int cell = 0; cell < Survey.COUNT; cell++)
        {
            if (Survey.isInside(cell, MARGIN) && survey.isUsable(cell) && Survey.getV(cell) <= 0.8)
            {
                sites.add(survey, reliefs, cell, random);
            }
        }
        return sites;
    }

    /**
     * Get how much each cell is over the ground around it.
     * 
     * @param survey The ground.
     * @return The heights, in meters.
     */
    private static float[] getReliefs(Survey survey)
    {
        final float[] reliefs = new float[Survey.COUNT];
        for (int cell = 0; cell < reliefs.length; cell++)
        {
            if (Survey.isInside(cell, MARGIN - 1))
            {
                double sum = 0;
                for (final int away : AROUND)
                {
                    sum += survey.getAltitude(cell + away) + survey.getAltitude(cell - away);
                }
                reliefs[cell] = (float) (survey.getAltitude(cell) - sum / (2 * AROUND.length));
            }
        }
        return reliefs;
    }

    /**
     * Add a cell if a station may be built there.
     * 
     * @param survey The ground.
     * @param reliefs How much each cell is over the ground around it, in meters.
     * @param cell The cell.
     * @param random The generator of the resort.
     */
    private void add(Survey survey, float[] reliefs, int cell, RandomSource random)
    {
        final Terrain terrain = survey.getTerrain();
        final double slope = survey.getSlope(cell);
        if (reliefs[cell] > 5 && slope < 0.42)
        {
            if (Survey.isHighest(reliefs, cell, 3))
            {
                tops.add(Integer.valueOf(cell));
            }
        }
        else if (slope < 0.26 && reliefs[cell] < 6 && random.nextDouble() < 0.03)
        {
            bottoms.add(Integer.valueOf(cell));
        }
        else if (slope < 0.3 && survey.getAltitude(cell) > terrain.getBase() + 0.3 * terrain.getRise()
                 && random.nextDouble() < 0.012)
        {
            // Lifts also end on plain benches and shoulders, not only on knolls.
            tops.add(Integer.valueOf(cell));
        }
    }
}
