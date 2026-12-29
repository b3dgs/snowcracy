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
 * Turns the cells of a route into the smooth line of a run, as round as the ground allows.
 */
final class RunShaper
{
    // CHECKSTYLE OFF: MagicNumber (limits of a run, each read once beside what it limits)

    /** Strengths tried to round a run, the smoothest first. */
    private static final int[] ROUNDINGS =
    {
        130, 60, 34, 18, 9, 4
    };

    /** The ground. */
    private final Survey survey;

    /**
     * Create the shaper.
     * 
     * @param survey The ground.
     */
    RunShaper(Survey survey)
    {
        super();
        this.survey = survey;
    }

    /**
     * Round a run as much as the ground allows.
     * 
     * @param cells The cells.
     * @param from The first point.
     * @param to The last point.
     * @param level The level.
     * @param tolerance What is accepted of its shape.
     * @return The line, <code>null</code> when none keeps to the level.
     */
    RunLine round(int[] cells, Place from, Place to, RunLevel level, Tolerance tolerance)
    {
        for (final int strength : ROUNDINGS)
        {
            final RunLine line = RunLine.create(cells, from, to, strength, survey.getTerrain());
            final boolean flowing = line.climb() <= tolerance.climb;
            if (flowing && line.steepest() * 100 <= level.getGrade().getSteepest()
                && isOnGround(line, level) && isCalm(line, level, tolerance))
            {
                return line;
            }
        }
        return null;
    }

    /**
     * Tell whether a line stays on the ground a run may use, and is seen on the map.
     * 
     * @param line The line.
     * @param level The level.
     * @return <code>true</code> if it does.
     */
    private boolean isOnGround(RunLine line, RunLevel level)
    {
        final int count = line.points().size();
        final double steepest = level.getSlopes().ground() + 0.1;
        int hidden = 0;
        for (int i = 0; i < count; i++)
        {
            final Place point = line.points().get(i);
            final int cell = Survey.getCell(point.u(), point.v());
            final boolean onWay = i > 3 && i < count - 4;
            if (onWay && survey.isBlocked(cell) || survey.getSlope(cell) > steepest)
            {
                return false;
            }
            hidden += survey.isVisible(cell) ? 0 : 1;
        }
        return hidden <= count * 0.12;
    }

    /**
     * Tell whether a line does not turn left and right more than a groomed run does.
     * 
     * @param line The line.
     * @param level The level.
     * @param tolerance What is accepted of its shape.
     * @return <code>true</code> if it does not.
     */
    private static boolean isCalm(RunLine line, RunLevel level, Tolerance tolerance)
    {
        return line.getTurns() < tolerance.turns * (1.2 + line.length() / 1000 * level.getTurns());
    }

    /**
     * What is accepted of the shape of a run.
     */
    enum Tolerance
    {
        /** A run of a generated resort. */
        FLOWING(6, 1),
        /** A run of a generated resort on rough ground. */
        WINDING(9, 1.9),
        /** A run the player draws, with the bends the player wants. */
        DRAWN(9, 4);

        /** The highest climb on the way, in meters. */
        private final double climb;
        /** The most turns, for one of a groomed run. */
        private final double turns;

        /**
         * Create the tolerance.
         * 
         * @param climb The highest climb on the way, in meters.
         * @param turns The most turns, for one of a groomed run.
         */
        Tolerance(double climb, double turns)
        {
            this.climb = climb;
            this.turns = turns;
        }
    }
}
