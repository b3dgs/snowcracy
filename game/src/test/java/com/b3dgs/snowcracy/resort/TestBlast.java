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

import java.util.List;
import java.util.function.ToIntFunction;

import org.junit.jupiter.api.Assertions;

import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.planning.BlastTool;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Finds places for blasting lines in the tests, as a player would: a straight cable over the steepest slopes of a run.
 */
public final class TestBlast
{
    /** Half of the length of the cables tried, in meters. */
    private static final double HALF = 350;
    /** The step between two directions tried, in degrees. */
    private static final int TURN = 15;

    /**
     * Find the ends of the line that keeps the most runs safe.
     * 
     * @param editor The resort.
     * @param terrain The ground.
     * @param safe Counts the runs a line keeps safe.
     * @return The ends, none if no line keeps any.
     */
    public static List<GroundPoint> findEnds(ResortEditor editor, Terrain terrain, ToIntFunction<BlastLine> safe)
    {
        List<GroundPoint> found = List.of();
        int best = 0;
        for (final Run run : editor.getResort().runs())
        {
            final GroundPoint middle = findSteepest(run.path(), terrain);
            for (int angle = 0; angle < 180; angle += TURN)
            {
                final List<GroundPoint> ends = List.of(move(middle, HALF, angle), move(middle, -HALF, angle));
                final BlastDraft draft = editor.draftBlast(ends);
                final int count = draft.problem() == Problem.NONE ? safe.applyAsInt(draft.line()) : 0;
                if (count > best)
                {
                    best = count;
                    found = ends;
                }
            }
        }
        return found;
    }

    /**
     * Plan the line with the most charges.
     * 
     * @param editor The resort, with runs.
     * @param terrain The ground.
     * @return The line.
     */
    public static BlastLine add(ResortEditor editor, Terrain terrain)
    {
        final BlastDraft draft = editor.draftBlast(findEnds(editor, terrain, line -> line.drops().size()));
        editor.add(draft);
        return draft.line();
    }

    /**
     * Click on the first line, where nothing else is.
     * 
     * @param planning What the player is doing, nothing in hand.
     * @param view The view of the area.
     */
    public static void select(Planning planning, MapView view)
    {
        final List<GroundPoint> line = planning.getEditor().getResort().blasts().get(0).getLine();
        for (double at = 0.05; BlastTool.getSelected(planning) == null && at < 1; at += 0.05)
        {
            final GroundPoint first = line.get(0);
            final GroundPoint last = line.get(line.size() - 1);
            planning.move(view.getX(first) + (view.getX(last) - view.getX(first)) * at,
                          view.getY(first) + (view.getY(last) - view.getY(first)) * at);
            planning.click();
        }
        Assertions.assertNotNull(BlastTool.getSelected(planning));
    }

    /**
     * Find the steepest place of a run.
     * 
     * @param path The run.
     * @param terrain The ground.
     * @return The place.
     */
    private static GroundPoint findSteepest(Path path, Terrain terrain)
    {
        GroundPoint steepest = path.getPoint(0);
        for (int i = 1; i < path.size(); i++)
        {
            final GroundPoint point = path.getPoint(i);
            if (terrain.getSlope(point.x(), point.y()) > terrain.getSlope(steepest.x(), steepest.y()))
            {
                steepest = point;
            }
        }
        return steepest;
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
    private TestBlast()
    {
        throw new UnsupportedOperationException();
    }
}
