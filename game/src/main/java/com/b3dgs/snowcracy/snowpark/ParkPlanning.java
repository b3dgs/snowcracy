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
package com.b3dgs.snowcracy.snowpark;

/**
 * What the player is doing in the park: what is chosen, where it would stand at the pointer, and what is selected.
 */
public final class ParkPlanning
{
    /** The park. */
    private final ParkEditor park;
    /** What is placed, <code>null</code> for nothing. */
    private Feature feature;
    /** The column at the pointer. */
    private int column;
    /** The row at the pointer, negative away from the park. */
    private int row = -1;
    /** What would stand at the pointer, <code>null</code> for nothing. */
    private Fixture ghost;
    /** What is selected, <code>null</code> for nothing. */
    private Fixture selected;
    /** Why the one at the pointer cannot be placed. */
    private ParkProblem problem = ParkProblem.NONE;
    /** The changes of the park at the last look. */
    private int changes;
    /** Counts what the player sees change. */
    private int revision;

    /**
     * Create the planning, with nothing chosen.
     * 
     * @param park The park.
     */
    public ParkPlanning(ParkEditor park)
    {
        super();
        this.park = park;
    }

    /**
     * Get the park.
     * 
     * @return The park.
     */
    public ParkEditor getPark()
    {
        return park;
    }

    /**
     * Choose what to place, or stop if it was already chosen.
     * 
     * @param next The feature.
     */
    public void choose(Feature next)
    {
        feature = feature == next ? null : next;
        selected = null;
        aim();
    }

    /**
     * Forget what is chosen and what is selected.
     */
    public void cancel()
    {
        feature = null;
        selected = null;
        aim();
    }

    /**
     * Point at the park.
     * 
     * @param tx The column.
     * @param ty The row.
     */
    public void move(int tx, int ty)
    {
        if (tx != column || ty != row || changes != park.getChanges())
        {
            column = tx;
            row = ty;
            if (isPlacing())
            {
                aim();
            }
        }
    }

    /**
     * Point at nothing.
     */
    public void leave()
    {
        if (row >= 0)
        {
            row = -1;
            if (isPlacing())
            {
                aim();
            }
        }
    }

    /**
     * Look at what would be placed at the pointer.
     */
    private void aim()
    {
        changes = park.getChanges();
        ghost = null;
        problem = ParkProblem.NONE;
        if (feature != null && row >= 0)
        {
            // It is around the pointer.
            ghost = new Fixture(feature,
                                column - (feature.getColumns() - 1) / 2,
                                row - (feature.getRows() - 1) / 2);
            problem = park.check(ghost);
        }
        revision++;
    }

    /**
     * Place what is chosen at the pointer, or select what is there.
     */
    public void click()
    {
        if (ghost != null)
        {
            if (park.add(ghost))
            {
                aim();
            }
        }
        else if (row >= 0)
        {
            selected = park.getPlan().get(column, row);
            revision++;
        }
    }

    /**
     * Remove what is selected, if anything is.
     */
    public void remove()
    {
        if (selected != null)
        {
            park.remove(selected);
            selected = null;
            revision++;
        }
    }

    /**
     * Undo the last change.
     */
    public void undo()
    {
        park.undo();
        selected = null;
        aim();
    }

    /**
     * Tell whether something is being placed.
     * 
     * @return <code>true</code> if so.
     */
    public boolean isPlacing()
    {
        return feature != null;
    }

    /**
     * Get what is placed.
     * 
     * @return The feature, <code>null</code> for none.
     */
    public Feature getFeature()
    {
        return feature;
    }

    /**
     * Get what would stand at the pointer.
     * 
     * @return The feature at its place, <code>null</code> for none.
     */
    public Fixture getGhost()
    {
        return ghost;
    }

    /**
     * Get what is selected.
     * 
     * @return The feature at its place, <code>null</code> for none.
     */
    public Fixture getSelected()
    {
        return selected;
    }

    /**
     * Get why what is at the pointer cannot be placed.
     * 
     * @return The problem.
     */
    public ParkProblem getProblem()
    {
        return problem;
    }

    /**
     * Get the count of what the player saw change.
     * 
     * @return The count.
     */
    public int getRevision()
    {
        return revision + park.getChanges();
    }
}
