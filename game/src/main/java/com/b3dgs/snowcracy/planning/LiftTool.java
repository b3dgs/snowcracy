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
import com.b3dgs.snowcracy.resort.LiftDraft;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.ResortEditor;

/**
 * The lift being placed, point after point. A click farther goes on, and the point before becomes the turn or the mid
 * station if the lift may have one. A point placed never moves, and a second click on the last one plans the lift.
 */
final class LiftTool
{
    /** The points of a straight lift. */
    private static final int STRAIGHT = 2;

    /** The points placed, in the order of the clicks. */
    private final List<GroundPoint> points = new ArrayList<>();
    /** The points the next click would leave. */
    private List<GroundPoint> next = List.of();
    /** The type asked, <code>null</code> for the one that suits the lift. */
    private LiftType type;
    /** The lift drawn, <code>null</code> if there is none. */
    private LiftDraft draft;
    /** Whether the points placed stay but the lift cannot go on to the pointer. */
    private boolean stopped;
    /** What the next click does. */
    private LiftStep step = LiftStep.START;

    /**
     * Create the tool.
     */
    LiftTool()
    {
        super();
    }

    /**
     * Ask for a type. A lift that cannot have a turn any more loses it.
     * 
     * @param asked The type, <code>null</code> for the one that suits the lift.
     */
    void setType(LiftType asked)
    {
        type = asked;
        if (!isBendable() && points.size() > STRAIGHT)
        {
            points.remove(1);
        }
    }

    /**
     * Get the last point, where a second click plans the lift.
     * 
     * @return The point, <code>null</code> before there are two.
     */
    GroundPoint getEnd()
    {
        return points.size() < STRAIGHT ? null : points.get(points.size() - 1);
    }

    /**
     * Draw the lift up to the pointer, or as it is when it has all its points, or when the pointer is on the last one
     * or away.
     * 
     * @param editor The editor of the resort.
     * @param target The place under the pointer, <code>null</code> if there is none.
     */
    void draft(ResortEditor editor, GroundPoint target)
    {
        final boolean still = target == null || isEnd(target);
        next = still || isFull() ? List.copyOf(points) : extend(target);
        draft = next.size() < STRAIGHT ? null : editor.draftLift(next, type);
        step = getStep(still);
        stopped = !still && points.size() >= STRAIGHT && (isFull() || getProblem() != Problem.NONE);
    }

    /**
     * Place a point, or plan the lift.
     * 
     * @param editor The editor of the resort.
     * @param target The place under the pointer.
     * @return <code>true</code> if the lift is planned.
     */
    boolean click(ResortEditor editor, GroundPoint target)
    {
        final boolean done = isEnd(target) && getProblem() == Problem.NONE;
        if (done)
        {
            editor.add(draft);
            points.clear();
        }
        else if (!isEnd(target) && isPlace())
        {
            points.clear();
            points.addAll(next);
        }
        return done;
    }

    /**
     * Take back the last point.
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
     * Take back all the points.
     */
    void clear()
    {
        points.clear();
    }

    /**
     * Get the points with one more, which leaves the other ones where they are.
     * 
     * @param target The new point.
     * @return The points.
     */
    private List<GroundPoint> extend(GroundPoint target)
    {
        final List<GroundPoint> line = new ArrayList<>(points);
        line.add(target);
        return line;
    }

    /**
     * Tell whether the lift has all the points its type allows.
     * 
     * @return <code>true</code> if it has.
     */
    private boolean isFull()
    {
        return points.size() >= (isBendable() ? STRAIGHT + 1 : STRAIGHT);
    }

    /**
     * Get what the next click does.
     * 
     * @param still Whether the lift is drawn as it is.
     * @return The step.
     */
    private LiftStep getStep(boolean still)
    {
        final LiftStep found;
        if (points.isEmpty())
        {
            found = LiftStep.START;
        }
        else if (points.size() == 1 || still && getProblem() != Problem.NONE)
        {
            found = LiftStep.END;
        }
        else if (still)
        {
            found = LiftStep.CONFIRM;
        }
        else if (isFull())
        {
            found = LiftStep.FULL;
        }
        else
        {
            final boolean station = draft != null && draft.type().getFamily().hasMidStation();
            found = station ? LiftStep.STATION : LiftStep.TURN;
        }
        return found;
    }

    /**
     * Get what forbids the lift drawn.
     * 
     * @return The problem, {@link Problem#NONE} without lift.
     */
    private Problem getProblem()
    {
        return draft == null ? Problem.NONE : draft.problem();
    }

    /**
     * Tell whether the pointer may place a point: a lift too flat or too steep may still go on after a turn.
     * 
     * @return <code>true</code> if it may.
     */
    private boolean isPlace()
    {
        final Problem problem = getProblem();
        final boolean sloped = problem == Problem.FLAT || problem == Problem.STEEP;
        return problem == Problem.NONE || sloped && isBendable() && next.size() == STRAIGHT;
    }

    /**
     * Tell whether the lift may have a turn or a mid station.
     * 
     * @return <code>true</code> if the type allows it, or is not asked.
     */
    private boolean isBendable()
    {
        return type == null || type.getFamily().hasMiddle();
    }

    /**
     * Tell whether a place is the last point.
     * 
     * @param target The place.
     * @return <code>true</code> if it is.
     */
    private boolean isEnd(GroundPoint target)
    {
        final GroundPoint end = getEnd();
        return end != null && end.isSame(target);
    }

    /**
     * Get the points placed.
     * 
     * @return The points, in the order of the clicks.
     */
    List<GroundPoint> getPoints()
    {
        return List.copyOf(points);
    }

    /**
     * Get the type asked.
     * 
     * @return The type, <code>null</code> for the one that suits the lift.
     */
    LiftType getType()
    {
        return type;
    }

    /**
     * Get the lift drawn.
     * 
     * @return The lift, <code>null</code> if there is none.
     */
    LiftDraft getDraft()
    {
        return draft;
    }

    /**
     * Get what the next click does.
     * 
     * @return The step.
     */
    LiftStep getStep()
    {
        return step;
    }

    /**
     * Tell whether the lift cannot go on from its last point to the pointer.
     * 
     * @return <code>true</code> if it cannot, and what is placed is a lift by itself.
     */
    boolean isStopped()
    {
        return stopped;
    }
}
