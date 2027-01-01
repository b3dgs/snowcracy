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

/**
 * What a cross-country ski trail costs: it looks for the gentlest ground, keeps away from where it already went, and
 * crosses ski runs and the river only when it has to.
 */
final class NordicRule implements StepRule
{
    // CHECKSTYLE OFF: MagicNumber (weights of the search, each read once beside what it weighs)

    /** The steepest a trail may be, up or down. */
    private static final double STEEPEST = 0.15;
    /** The steepest ground across which a track can be groomed. */
    private static final double ACROSS = 0.34;
    /** The most cells it looks at. */
    private static final int LIMIT = 24_000;
    /** Half of the width of the river, in sides of the area. */
    private static final double RIVER = 0.004;

    /** The ground. */
    private final Survey survey;
    /** The ski runs, which are dangerous to cross. */
    private final Network runs;
    /** How near each cell is to where the trail already went, from 0 to 1. */
    private final float[] used = new float[Survey.COUNT];

    /**
     * Create the rule.
     * 
     * @param survey The ground.
     * @param runs The ski runs.
     */
    NordicRule(Survey survey, Network runs)
    {
        super();
        this.survey = survey;
        this.runs = runs;
    }

    /**
     * Keep away from a part of the trail, so that it does not come back the same way.
     * 
     * @param cells The cells of the part.
     */
    void avoid(int... cells)
    {
        final int reach = 4;
        final int side = 2 * reach + 1;
        for (final int cell : cells)
        {
            for (int i = 0; i < side * side; i++)
            {
                final int column = Survey.getColumn(cell) + i % side - reach;
                final int row = Survey.getRow(cell) + i / side - reach;
                if (Math.min(column, row) >= 0 && Math.max(column, row) < Survey.SIDE)
                {
                    final int near = row * Survey.SIDE + column;
                    final double share = 1 - Survey.getDistance(cell, near) / ((reach + 1) * Survey.CELL);
                    used[near] = (float) Math.max(used[near], share);
                }
            }
        }
    }

    @Override
    public int getLimit()
    {
        return LIMIT;
    }

    @Override
    public boolean isBlocked(int cell)
    {
        return survey.isLake(cell) || survey.getSlope(cell) > ACROSS || !survey.isFramed(cell);
    }

    @Override
    public int getShortcut(int cell)
    {
        return RouteFinder.NONE;
    }

    @Override
    public double getCost(int cell, Move move, int next)
    {
        final double slope = (survey.getAltitude(next) - survey.getAltitude(cell)) / move.length();
        if (Math.abs(slope) > STEEPEST)
        {
            return FORBIDDEN;
        }
        final double v = Survey.getV(next) - survey.getTerrain().getValley(Survey.getU(next));
        return 1 + 180 * slope * slope
               + 2 * survey.getSlope(next)
               + 4 * (double) used[next]
               + (runs.getUse(next) > 0 ? 3 : 0)
               + (Math.abs(v) < RIVER ? 4 : 0)
               + (survey.isVisible(next) ? 0 : 1.5)
               + 0.6 * survey.getWander(next, 0);
    }
}
