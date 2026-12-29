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
 * What a run costs: it may not climb, looks for the slope of its level, and follows the shape of the mountain.
 */
final class RunRule implements StepRule
{
    // CHECKSTYLE OFF: MagicNumber (weights of the search, each read once beside what it weighs)

    /** The ground. */
    private final Survey survey;
    /** The runs already built. */
    private final Network network;
    /** The level of the run. */
    private final RunLevel level;
    /** Makes a run wander, not the same way as the others. */
    private final int variety;

    /**
     * Create the rule.
     * 
     * @param survey The ground.
     * @param network The runs already built.
     * @param level The level of the run.
     * @param variety Makes the run wander, not the same way as those of another number, under
     *            {@link Survey#VARIETIES}.
     */
    RunRule(Survey survey, Network network, RunLevel level, int variety)
    {
        super();
        this.survey = survey;
        this.network = network;
        this.level = level;
        this.variety = variety;
    }

    @Override
    public int getLimit()
    {
        return level == RunLevel.GREEN ? 16_000 : 13_000;
    }

    @Override
    public boolean isBlocked(int cell)
    {
        return survey.isBlocked(cell);
    }

    @Override
    public int getShortcut(int cell)
    {
        return network.getNext(cell, level);
    }

    @Override
    public double getCost(int cell, Move move, int next)
    {
        final double slope = (survey.getAltitude(cell) - survey.getAltitude(next)) / move.length();
        final RunLevel.Slopes slopes = level.getSlopes();
        if (slope < -0.012 || slope > slopes.steepest() || survey.getSlope(next) > slopes.ground()
            || !isEven(cell, move, next))
        {
            return FORBIDDEN;
        }
        final double error = (slope - slopes.liked()) / slopes.liked();
        // The ground falls away sideways nowhere on the fall line, on a ridge or on a valley floor: runs follow them.
        final double slopeX = (survey.getSlopeX(cell) + survey.getSlopeX(next)) / 2;
        final double slopeY = (survey.getSlopeY(cell) + survey.getSlopeY(next)) / 2;
        final double tilt = Math.abs(slopeX * move.y() - slopeY * move.x()) * Survey.CELL / move.length();
        return 1 + 0.5 * error * error
               + (slope < 0.03 ? 1.6 : 0)
               + (survey.isVisible(next) ? 0 : 3.5)
               + network.getUse(next) * 4.2
               + level.getTiltCost() * tilt
               + 0.5 * survey.getWander(next, variety);
    }

    /**
     * Tell whether a long step goes down all the way, not only between its ends.
     * 
     * @param cell The cell it leaves.
     * @param move The step.
     * @param next The cell it reaches.
     * @return <code>true</code> if it does.
     */
    private boolean isEven(int cell, Move move, int next)
    {
        final int parts = move.getParts();
        double altitude = survey.getAltitude(cell);
        boolean even = true;
        for (int i = 1; i <= parts && even && parts > 1; i++)
        {
            final double share = i / (double) parts;
            final double low = i == parts ? survey.getAltitude(next)
                                          : survey.getAltitude(Survey.getColumn(cell) + move.x() * share,
                                                               Survey.getRow(cell) + move.y() * share);
            final double slope = (altitude - low) / (move.length() / parts);
            even = slope >= -0.02 && slope <= level.getSlopes().steepest() * 1.2;
            altitude = low;
        }
        return even;
    }
}
