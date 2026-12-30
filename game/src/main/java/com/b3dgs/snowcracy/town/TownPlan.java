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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The roads and the buildings of a town. It never changes: another one is made instead.
 */
public final class TownPlan
{
    /** The columns and the rows. */
    private static final int SIZE = TownGround.SIZE;
    /** What a cell with nothing holds. */
    private static final int FREE = -1;
    /** What a cell with a road holds. */
    private static final int ROAD = -2;

    /** The buildings. */
    private final List<Structure> structures;
    /** What each cell holds: the index of a building, or one of the constants. */
    private final int[] cells;
    /** The cells with a road. */
    private final int roads;

    /**
     * Create the plan.
     * 
     * @param roads The cells with a road.
     * @param structures The buildings, on other cells.
     * @throws IllegalArgumentException If something is out of the ground or on something else.
     */
    TownPlan(Collection<Cell> roads, List<Structure> structures)
    {
        super();
        this.structures = List.copyOf(structures);
        cells = new int[SIZE * SIZE];
        Arrays.fill(cells, FREE);
        int count = 0;
        for (final Cell road : roads)
        {
            if (getContent(road.tx(), road.ty()) != ROAD)
            {
                take(road.tx(), road.ty(), ROAD);
                count++;
            }
        }
        this.roads = count;
        int index = 0;
        for (final Structure structure : structures)
        {
            for (final Cell cell : structure.getCells())
            {
                take(cell.tx(), cell.ty(), index);
            }
            index++;
        }
    }

    /**
     * Put something on a cell.
     * 
     * @param tx The column.
     * @param ty The row.
     * @param content What is put.
     * @throws IllegalArgumentException If it is out of the ground or not free.
     */
    private void take(int tx, int ty, int content)
    {
        if (!isFree(tx, ty))
        {
            throw new IllegalArgumentException("Two things on the cell " + tx + ", " + ty + ", or none");
        }
        cells[ty * SIZE + tx] = content;
    }

    /**
     * Get what a cell holds.
     * 
     * @param tx The column.
     * @param ty The row.
     * @return The index of a building, or one of the constants.
     */
    private int getContent(int tx, int ty)
    {
        return TownGround.isInside(tx, ty) ? cells[ty * SIZE + tx] : FREE;
    }

    /**
     * Tell whether a cell has nothing on it.
     * 
     * @param tx The column.
     * @param ty The row.
     * @return <code>true</code> if it exists and is free.
     */
    public boolean isFree(int tx, int ty)
    {
        return TownGround.isInside(tx, ty) && cells[ty * SIZE + tx] == FREE;
    }

    /**
     * Tell whether a road takes a cell.
     * 
     * @param tx The column.
     * @param ty The row.
     * @return <code>true</code> if one does.
     */
    public boolean isRoad(int tx, int ty)
    {
        return getContent(tx, ty) == ROAD;
    }

    /**
     * Get the building on a cell.
     * 
     * @param tx The column.
     * @param ty The row.
     * @return The building, <code>null</code> for none.
     */
    public Structure getStructure(int tx, int ty)
    {
        final int content = getContent(tx, ty);
        return content >= 0 ? structures.get(content) : null;
    }

    /**
     * Get the buildings.
     * 
     * @return The buildings, the first ones placed first.
     */
    public List<Structure> getStructures()
    {
        return structures;
    }

    /**
     * Get the cells with a road.
     * 
     * @return The cells, row after row.
     */
    public List<Cell> getRoads()
    {
        final List<Cell> found = new ArrayList<>(roads);
        for (int i = 0; i < cells.length; i++)
        {
            if (cells[i] == ROAD)
            {
                found.add(new Cell(i % SIZE, i / SIZE));
            }
        }
        return found;
    }

    /**
     * Get the plan with one more building.
     * 
     * @param structure The building.
     * @return The other plan.
     */
    TownPlan with(Structure structure)
    {
        final List<Structure> all = new ArrayList<>(structures);
        all.add(structure);
        return new TownPlan(getRoads(), all);
    }

    /**
     * Get the plan with more roads.
     * 
     * @param more The cells of the roads.
     * @return The other plan.
     */
    TownPlan with(List<Cell> more)
    {
        final List<Cell> all = getRoads();
        all.addAll(more);
        return new TownPlan(all, structures);
    }

    /**
     * Get the plan without what a cell holds.
     * 
     * @param tx The column.
     * @param ty The row.
     * @return The other plan.
     */
    TownPlan without(int tx, int ty)
    {
        final List<Structure> all = new ArrayList<>(structures);
        all.remove(getStructure(tx, ty));
        final List<Cell> left = getRoads();
        left.remove(new Cell(tx, ty));
        return new TownPlan(left, all);
    }

    /**
     * Tell whether every road and every building is reached from a road.
     * 
     * @param column The column of the road they have to be reached from.
     * @return <code>true</code> if they are.
     */
    boolean isLinked(int column)
    {
        final Set<Cell> reached = new HashSet<>();
        final Deque<Cell> next = new ArrayDeque<>();
        for (int ty = 0; ty < SIZE; ty++)
        {
            next.add(new Cell(column, ty));
        }
        while (!next.isEmpty())
        {
            final Cell cell = next.remove();
            if (isRoad(cell.tx(), cell.ty()) && reached.add(cell))
            {
                next.add(new Cell(cell.tx() + 1, cell.ty()));
                next.add(new Cell(cell.tx() - 1, cell.ty()));
                next.add(new Cell(cell.tx(), cell.ty() + 1));
                next.add(new Cell(cell.tx(), cell.ty() - 1));
            }
        }
        boolean served = reached.size() == roads;
        for (final Structure structure : structures)
        {
            served &= isServed(structure);
        }
        return served;
    }

    /**
     * Tell whether a road goes along a building.
     * 
     * @param structure The building.
     * @return <code>true</code> if one does.
     */
    boolean isServed(Structure structure)
    {
        for (final Cell cell : structure.getCells())
        {
            if (isRoad(cell.tx() + 1, cell.ty()) || isRoad(cell.tx() - 1, cell.ty())
                || isRoad(cell.tx(), cell.ty() + 1) || isRoad(cell.tx(), cell.ty() - 1))
            {
                return true;
            }
        }
        return false;
    }
}
