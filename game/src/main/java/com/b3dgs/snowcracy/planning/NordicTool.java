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
package com.b3dgs.snowcracy.planning;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.NordicDraft;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.ResortEditor;

/**
 * The cross-country ski trail being drawn: a start near a road or the town, the points it goes through, then its start
 * again to close the loop.
 */
final class NordicTool
{
    /** The points from which the loop can be closed: the way back is another one. */
    private static final int ENOUGH = 2;

    /** The points placed, the start first. */
    private final List<GroundPoint> points = new ArrayList<>();
    /** The trail drawn, <code>null</code> if there is none. */
    private NordicDraft draft;
    /** Whether the pointer is on the start, which closes the loop. */
    private boolean closing;

    /**
     * Create the tool.
     */
    NordicTool()
    {
        super();
    }

    /**
     * Look for the start of the trail under the pointer.
     * 
     * @param picker Finds what is under the pointer.
     * @param x The column of the pointer, in pixels of the picture.
     * @param y The line of the pointer, in pixels of the picture.
     * @return The start, <code>null</code> if the loop cannot be closed there.
     */
    GroundPoint aim(Picker picker, double x, double y)
    {
        closing = isClosable() && picker.isNear(points.get(0), x, y);
        return closing ? points.get(0) : null;
    }

    /**
     * Forget the pointer.
     */
    void leave()
    {
        closing = false;
    }

    /**
     * Find the trail up to the pointer.
     * 
     * @param editor The resort.
     * @param target The place under the pointer, <code>null</code> if there is none.
     */
    void draft(ResortEditor editor, GroundPoint target)
    {
        final List<GroundPoint> line = new ArrayList<>(points);
        if (target != null && !closing)
        {
            line.add(target);
        }
        draft = line.isEmpty() ? null : editor.draftTrail(line, closing);
    }

    /**
     * Forget the trail drawn.
     */
    void forget()
    {
        draft = null;
    }

    /**
     * Place a point, or plan the trail on its start.
     * 
     * @param editor The resort.
     * @param target The place under the pointer.
     * @return <code>true</code> if the trail is planned.
     */
    boolean click(ResortEditor editor, GroundPoint target)
    {
        final boolean possible = draft != null && draft.problem() == Problem.NONE;
        final boolean done = possible && closing;
        if (done)
        {
            editor.add(draft);
            clear();
        }
        else if (possible && (points.isEmpty() || !points.get(points.size() - 1).isSame(target)))
        {
            points.add(target);
        }
        return done;
    }

    /**
     * Take the last point back.
     * 
     * @return <code>true</code> if there was one.
     */
    boolean cancel()
    {
        final boolean placed = !points.isEmpty();
        if (placed)
        {
            points.remove(points.size() - 1);
        }
        return placed;
    }

    /**
     * Forget the trail.
     */
    void clear()
    {
        points.clear();
        draft = null;
        closing = false;
    }

    /**
     * Get the start, once the loop can be closed on it.
     * 
     * @return The start, <code>null</code> before.
     */
    GroundPoint getEnd()
    {
        return isClosable() ? points.get(0) : null;
    }

    /**
     * Tell whether the loop can be closed on its start.
     * 
     * @return <code>true</code> if enough points are placed.
     */
    private boolean isClosable()
    {
        return points.size() >= ENOUGH;
    }

    /**
     * Tell whether no way leads to the pointer.
     * 
     * @return <code>true</code> if the trail stops at the last point placed.
     */
    boolean isStopped()
    {
        return draft != null && !points.isEmpty()
               && (draft.problem() == Problem.GROUND || draft.problem() == Problem.NO_GENTLE);
    }

    /**
     * Get the points placed.
     * 
     * @return The points, the start first.
     */
    List<GroundPoint> getPoints()
    {
        return List.copyOf(points);
    }

    /**
     * Get the trail drawn.
     * 
     * @return The trail, <code>null</code> if there is none.
     */
    NordicDraft getDraft()
    {
        return draft;
    }
}
