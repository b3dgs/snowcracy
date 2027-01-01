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

/**
 * Finds places for cross-country ski trails in the tests, as a player would: a loop from a road on the flat ground.
 */
public final class TestTrail
{
    /** The step between two starts along a road, in points of its line. */
    private static final int STEP = 4;
    /** The sizes of the loops tried, in meters. */
    private static final double[] SIZES =
    {
        900, 600, 400
    };

    /**
     * Find the points of a loop that can be planned.
     * 
     * @param editor The resort.
     * @return The points, the start first, none if there is no place.
     */
    public static List<GroundPoint> findPoints(ResortEditor editor)
    {
        for (final double size : SIZES)
        {
            for (final GroundPoint start : getStarts(editor.getResort()))
            {
                for (int angle = 0; angle < 360; angle += 30)
                {
                    final List<GroundPoint> points = List.of(start, move(start, size, angle), move(start, size, angle + 60));
                    if (editor.draftTrail(points, true).problem() == Problem.NONE)
                    {
                        return points;
                    }
                }
            }
        }
        return List.of();
    }

    /**
     * Plan a loop.
     * 
     * @param editor The resort.
     * @return Its index.
     */
    public static int add(ResortEditor editor)
    {
        final List<GroundPoint> points = findPoints(editor);
        if (points.isEmpty())
        {
            throw new IllegalStateException("No place for a cross-country ski trail");
        }
        editor.add(editor.draftTrail(points, true));
        return editor.getResort().trails().size() - 1;
    }

    /**
     * Get the places where a loop may start.
     * 
     * @param resort The resort.
     * @return The places.
     */
    private static List<GroundPoint> getStarts(Resort resort)
    {
        final List<GroundPoint> starts = new ArrayList<>();
        starts.add(resort.stations().get(0).getPoint());
        for (final Path road : resort.town().roads())
        {
            for (int i = 0; i < road.size(); i += STEP)
            {
                starts.add(road.getPoint(i));
            }
        }
        return starts;
    }

    /**
     * Get a place around another one.
     * 
     * @param from The place.
     * @param distance The distance, in meters.
     * @param angle The direction, in degrees.
     * @return The place.
     */
    private static GroundPoint move(GroundPoint from, double distance, double angle)
    {
        return new GroundPoint(from.x() + distance * Math.cos(Math.toRadians(angle)),
                               from.y() + distance * Math.sin(Math.toRadians(angle)));
    }

    /**
     * Functions only.
     */
    private TestTrail()
    {
        throw new UnsupportedOperationException();
    }
}
