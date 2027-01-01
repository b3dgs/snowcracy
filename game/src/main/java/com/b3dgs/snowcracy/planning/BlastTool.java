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

import com.b3dgs.snowcracy.resort.BlastDraft;
import com.b3dgs.snowcracy.resort.BlastLine;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.ResortEditor;

/**
 * The blasting line being drawn: each click adds a place where the cable turns or ends, and a click on the last one
 * plans the line.
 */
public final class BlastTool
{
    /** The places a line has at least. */
    private static final int ENOUGH = 2;
    /** The places a line has at most. */
    private static final int FULL = 6;

    /** The places. */
    private final List<GroundPoint> points = new ArrayList<>();
    /** The places with the one under the pointer. */
    private List<GroundPoint> next = List.of();
    /** The line drawn, <code>null</code> if there is none. */
    private BlastDraft draft;
    /** Whether the pointer is on the last place, which ends the line. */
    private boolean ending;
    /** Whether the line cannot go on to the pointer. */
    private boolean stopped;

    /**
     * Create the tool.
     */
    BlastTool()
    {
        super();
    }

    /**
     * Look for the end of the line under the pointer.
     * 
     * @param picker Finds what is under the pointer.
     * @param x The column of the pointer, in pixels of the picture.
     * @param y The line of the pointer, in pixels of the picture.
     * @return The end, <code>null</code> if the line cannot end there.
     */
    GroundPoint aim(Picker picker, double x, double y)
    {
        final GroundPoint end = getEnd();
        ending = end != null && picker.isNear(end, x, y);
        return ending ? end : null;
    }

    /**
     * Forget the pointer.
     */
    void leave()
    {
        ending = false;
    }

    /**
     * Measure the line up to the pointer.
     * 
     * @param editor The resort.
     * @param target The place under the pointer, <code>null</code> if there is none.
     */
    void draft(ResortEditor editor, GroundPoint target)
    {
        final boolean still = target == null || ending;
        final boolean full = points.size() >= FULL;
        next = new ArrayList<>(points);
        if (!still && !full)
        {
            next.add(target);
        }
        draft = next.size() < ENOUGH ? null : editor.draftBlast(next);
        stopped = !still && points.size() >= ENOUGH && (full || !isPlace());
    }

    /**
     * Do what a click does: add a place, or plan the line.
     * 
     * @param editor The resort.
     * @return <code>true</code> if the line is planned.
     */
    boolean click(ResortEditor editor)
    {
        final boolean done = ending && draft.problem() == Problem.NONE;
        if (done)
        {
            editor.add(draft);
            clear();
        }
        else if (!ending && isPlace())
        {
            points.clear();
            points.addAll(next);
        }
        return done;
    }

    /**
     * Remove the last place.
     * 
     * @return <code>false</code> if there is none.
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
     * Forget the line.
     */
    void clear()
    {
        points.clear();
        forget();
    }

    /**
     * Forget what was measured, not the places.
     */
    void forget()
    {
        next = List.of();
        draft = null;
        ending = false;
        stopped = false;
    }

    /**
     * Tell whether a place can be added there. The slope to blast can be farther.
     * 
     * @return <code>true</code> if it can.
     */
    private boolean isPlace()
    {
        return draft == null || draft.problem() == Problem.NONE || draft.problem() == Problem.NO_SLOPE;
    }

    /**
     * Get where a click ends the line.
     * 
     * @return The last place, <code>null</code> if there are not enough.
     */
    GroundPoint getEnd()
    {
        return points.size() < ENOUGH ? null : points.get(points.size() - 1);
    }

    /**
     * Tell whether the line cannot go on to the pointer.
     * 
     * @return <code>true</code> if it cannot.
     */
    boolean isStopped()
    {
        return stopped;
    }

    /**
     * Get the places.
     * 
     * @return The places, the first one first.
     */
    List<GroundPoint> getPoints()
    {
        return List.copyOf(points);
    }

    /**
     * Get the line drawn.
     * 
     * @return The line, <code>null</code> if there is none.
     */
    BlastDraft getDraft()
    {
        return draft;
    }

    /**
     * Get the blasting line that is selected.
     * 
     * @param planning What the player is doing.
     * @return The line, <code>null</code> if none.
     */
    public static BlastLine getSelected(Planning planning)
    {
        final Selection selection = planning.getSelection();
        final boolean chosen = selection != null && selection.kind() == Selection.Kind.BLAST;
        return chosen ? planning.getEditor().getResort().blasts().get(selection.index()) : null;
    }
}
