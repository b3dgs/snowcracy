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
 * What a road costs: it stays gentle both ways, with hairpins on steep ground.
 */
final class RoadRule implements StepRule
{
    // CHECKSTYLE OFF: MagicNumber (weights of the search, each read once beside what it weighs)

    /** The ground. */
    private final Survey survey;
    /** Makes a road wander, not the same way as the others. */
    private final int variety;
    /** The most cells it looks at. */
    private final int limit;
    /** The steepest it may be. */
    private final double steepest;

    /**
     * Create the rule.
     * 
     * @param survey The ground.
     * @param variety Makes the road wander, not the same way as those of another number, under
     *            {@link Survey#VARIETIES}.
     * @param limit The most cells it looks at.
     * @param steepest The steepest it may be, 0.1 for 10 %.
     */
    RoadRule(Survey survey, int variety, int limit, double steepest)
    {
        super();
        this.survey = survey;
        this.variety = variety;
        this.limit = limit;
        this.steepest = steepest;
    }

    @Override
    public int getLimit()
    {
        return limit;
    }

    @Override
    public boolean isBlocked(int cell)
    {
        return survey.isLake(cell) || survey.getSlope(cell) > 0.6;
    }

    @Override
    public int getShortcut(int cell)
    {
        return RouteFinder.NONE;
    }

    @Override
    public double getCost(int cell, Move move, int next)
    {
        final double slope = (survey.getAltitude(cell) - survey.getAltitude(next)) / move.length();
        if (Math.abs(slope) > steepest)
        {
            return FORBIDDEN;
        }
        return 1 + 260 * slope * slope
               + survey.getSlope(next) * 2.5
               + (survey.isVisible(next) ? 0 : 1)
               + 2.2 * survey.getWander(next, variety);
    }
}
