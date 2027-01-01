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

import com.b3dgs.snowcracy.resort.CannonDraft;
import com.b3dgs.snowcracy.resort.CannonMode;
import com.b3dgs.snowcracy.resort.CannonType;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.ResortEditor;

/**
 * The snow cannons being placed: one end on a run, then the other end along the same run. A machine that works alone
 * takes one place only.
 */
final class CannonTool
{
    /** The model asked. */
    private CannonType type = CannonType.FAN_GUN;
    /** How much snow they will make. */
    private CannonMode mode = CannonMode.AUTOMATIC;
    /** The first end, <code>null</code> before it is placed. */
    private RunPlace first;
    /** The place under the pointer, <code>null</code> if it is on no run. */
    private RunPlace target;
    /** The cannons drawn, <code>null</code> if there are none. */
    private CannonDraft draft;

    /**
     * Create the tool.
     */
    CannonTool()
    {
        super();
    }

    /**
     * Ask for a model.
     * 
     * @param asked The model.
     */
    void setType(CannonType asked)
    {
        type = asked;
        if (!type.isLine())
        {
            first = null;
        }
    }

    /**
     * Ask how much snow the next ones make.
     * 
     * @param asked The mode.
     */
    void setMode(CannonMode asked)
    {
        mode = asked;
    }

    /**
     * Find the place under the pointer: the second end follows the run of the first one.
     * 
     * @param picker Finds the runs.
     * @param x The column of the pointer, in pixels.
     * @param y The line of the pointer, in pixels.
     * @return The place, <code>null</code> away from the runs.
     */
    GroundPoint aim(Picker picker, double x, double y)
    {
        target = first == null ? picker.findRunPlace(x, y) : picker.follow(first.path(), x, y);
        return target == null ? null : target.getPoint();
    }

    /**
     * Forget the place under the pointer.
     */
    void leave()
    {
        target = null;
        draft = null;
    }

    /**
     * Draw the cannons up to the pointer.
     * 
     * @param editor The editor of the resort.
     */
    void draft(ResortEditor editor)
    {
        if (target == null)
        {
            draft = null;
        }
        else
        {
            final RunPlace start = first == null ? target : first;
            draft = editor.draftCannons(target.path(), start.index(), target.index(), type, mode);
        }
    }

    /**
     * Place an end.
     * 
     * @param editor The editor of the resort.
     * @return <code>true</code> if the cannons are planned.
     */
    boolean click(ResortEditor editor)
    {
        boolean done = false;
        if (target != null)
        {
            if (first == null && type.isLine())
            {
                first = target;
            }
            else if (draft.problem() == Problem.NONE)
            {
                editor.add(draft);
                first = null;
                done = true;
            }
        }
        return done;
    }

    /**
     * Take back the first end.
     * 
     * @return <code>true</code> if it was placed.
     */
    boolean cancel()
    {
        final boolean placed = first != null;
        first = null;
        return placed;
    }

    /**
     * Get the model asked.
     * 
     * @return The model.
     */
    CannonType getType()
    {
        return type;
    }

    /**
     * Get how much snow the next ones make.
     * 
     * @return The mode.
     */
    CannonMode getMode()
    {
        return mode;
    }

    /**
     * Get the first end.
     * 
     * @return The place, <code>null</code> before it is placed.
     */
    RunPlace getFirst()
    {
        return first;
    }

    /**
     * Get the place under the pointer.
     * 
     * @return The place, <code>null</code> if it is on no run.
     */
    RunPlace getTarget()
    {
        return target;
    }

    /**
     * Get the cannons drawn.
     * 
     * @return The cannons, <code>null</code> if there are none.
     */
    CannonDraft getDraft()
    {
        return draft;
    }
}
