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
package com.b3dgs.snowcracy.town;

/**
 * What the player does in the town: choose a building or a road, point at the ground, and click.
 */
public final class TownPlanning
{
    /** The town. */
    private final TownEditor town;
    /** The type to build, <code>null</code> for none. */
    private StructureType type;
    /** Whether a road is drawn. */
    private boolean road;
    /** The first cell of the road, <code>null</code> before the first click. */
    private Cell start;
    /** The cell under the pointer, <code>null</code> for none. */
    private Cell pointed;
    /** The building at the pointer, <code>null</code> for none. */
    private Structure ghost;
    /** The road to the pointer, <code>null</code> for none. */
    private RoadDraft draft;
    /** A cell of what is selected, <code>null</code> for nothing. */
    private Cell selected;
    /** Why the last thing asked, or the one at the pointer, cannot be done. */
    private TownProblem problem = TownProblem.NONE;
    /** The changes of the town at the last look. */
    private int changes;
    /** Counts what the player sees change. */
    private int revision;

    /**
     * Create the planning, without any tool.
     * 
     * @param town The town.
     */
    public TownPlanning(TownEditor town)
    {
        super();
        this.town = town;
    }

    /**
     * Get the town.
     * 
     * @return The town.
     */
    public TownEditor getTown()
    {
        return town;
    }

    /**
     * Choose what to build, or stop if it was already chosen.
     * 
     * @param next The type.
     */
    public void choose(StructureType next)
    {
        final boolean same = type == next;
        clear();
        type = same ? null : next;
        aim();
    }

    /**
     * Start to draw roads, or stop.
     */
    public void chooseRoad()
    {
        final boolean drawn = road;
        clear();
        road = !drawn;
        aim();
    }

    /**
     * Go one step back: forget the first cell of the road, then the tool, then what is selected.
     */
    public void cancel()
    {
        if (start == null)
        {
            clear();
        }
        start = null;
        aim();
    }

    /**
     * Forget the tool and what is selected.
     */
    private void clear()
    {
        type = null;
        road = false;
        start = null;
        selected = null;
    }

    /**
     * Point at the ground.
     * 
     * @param tx The column.
     * @param ty The row.
     */
    public void move(int tx, int ty)
    {
        if (pointed == null || pointed.tx() != tx || pointed.ty() != ty || changes != town.getChanges())
        {
            pointed = new Cell(tx, ty);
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
        if (pointed != null)
        {
            pointed = null;
            if (isPlacing())
            {
                aim();
            }
        }
    }

    /**
     * Look at what would be done at the pointer.
     */
    private void aim()
    {
        changes = town.getChanges();
        ghost = null;
        draft = null;
        problem = TownProblem.NONE;
        if (pointed != null && type != null)
        {
            // The building is around the pointer.
            ghost = new Structure(type,
                                  pointed.tx() - (type.getWidth() - 1) / 2,
                                  pointed.ty() - (type.getHeight() - 1) / 2);
            problem = town.check(ghost);
        }
        else if (pointed != null && road)
        {
            draft = town.draftRoad(start == null ? pointed : start, pointed);
            // Before the first click, the cell only has to be on the ground: the road can start anywhere.
            final boolean early = start == null && draft.problem() == TownProblem.NO_ROAD;
            problem = early ? TownProblem.NONE : draft.problem();
        }
        revision++;
    }

    /**
     * Do what is chosen at the pointer, or select what is there.
     */
    public void click()
    {
        if (pointed != null)
        {
            if (ghost != null)
            {
                build();
            }
            else if (draft != null)
            {
                draw();
            }
            else
            {
                select();
            }
        }
    }

    /**
     * Plan the building at the pointer if it can be.
     */
    private void build()
    {
        if (problem == TownProblem.NONE)
        {
            town.add(ghost);
            aim();
        }
    }

    /**
     * Start the road, or plan it and go on from its end.
     */
    private void draw()
    {
        if (problem == TownProblem.NONE)
        {
            if (start != null && !start.equals(pointed) || draft.problem() == TownProblem.NONE && draft.cost() > 0)
            {
                town.add(draft);
            }
            start = pointed;
            aim();
        }
    }

    /**
     * Select what is under the pointer.
     */
    private void select()
    {
        final boolean there = town.getPlan().getStructure(pointed.tx(), pointed.ty()) != null
                              || town.getPlan().isRoad(pointed.tx(), pointed.ty());
        selected = there ? pointed : null;
        problem = TownProblem.NONE;
        revision++;
    }

    /**
     * Remove what is selected, or tell why it cannot be.
     * 
     * @param works Whether it is the works season, when what is built can be removed.
     */
    public void remove(boolean works)
    {
        if (selected != null)
        {
            problem = town.checkRemoval(selected.tx(), selected.ty(), works);
            if (problem == TownProblem.NONE)
            {
                town.remove(selected.tx(), selected.ty(), works);
                selected = null;
            }
            revision++;
        }
    }

    /**
     * Tell why something else asked in the town cannot be done.
     * 
     * @param reason The problem.
     */
    public void refuse(TownProblem reason)
    {
        problem = reason;
        revision++;
    }

    /**
     * Undo the last change.
     */
    public void undo()
    {
        town.undo();
        selected = null;
        start = null;
        aim();
    }

    /**
     * Tell whether something is being placed.
     * 
     * @return <code>true</code> with a tool.
     */
    public boolean isPlacing()
    {
        return road || type != null;
    }

    /**
     * Tell whether a road is drawn.
     * 
     * @return <code>true</code> if one is.
     */
    public boolean isRoad()
    {
        return road;
    }

    /**
     * Tell whether the road has its first cell.
     * 
     * @return <code>true</code> after the first click.
     */
    public boolean isRoadStarted()
    {
        return start != null;
    }

    /**
     * Get what is built.
     * 
     * @return The type, <code>null</code> for none.
     */
    public StructureType getType()
    {
        return type;
    }

    /**
     * Get the building at the pointer.
     * 
     * @return The building, <code>null</code> for none.
     */
    public Structure getGhost()
    {
        return ghost;
    }

    /**
     * Get the road to the pointer.
     * 
     * @return The road, <code>null</code> for none.
     */
    public RoadDraft getDraft()
    {
        return draft;
    }

    /**
     * Get a cell of what is selected.
     * 
     * @return The cell, <code>null</code> for nothing.
     */
    public Cell getSelected()
    {
        return selected;
    }

    /**
     * Get the building selected.
     * 
     * @return The building, <code>null</code> for a road or nothing.
     */
    public Structure getSelectedStructure()
    {
        return selected == null ? null : town.getPlan().getStructure(selected.tx(), selected.ty());
    }

    /**
     * Get why what is at the pointer, or the last thing asked, cannot be done.
     * 
     * @return The problem.
     */
    public TownProblem getProblem()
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
        return revision + town.getChanges();
    }
}
