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
package com.b3dgs.snowcracy.townlife;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.town.Structure;
import com.b3dgs.snowcracy.town.StructureType;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.town.TownGround;
import com.b3dgs.snowcracy.town.TownPlan;

/**
 * The streets of the town that are built, the doors of its buildings, and the ways between them.
 */
final class Streets
{
    /** The columns and the rows. */
    private static final int SIZE = TownGround.SIZE;
    /** The sides of a cell. */
    private static final int SIDES = 4;
    /** How far from a building a street is in the country, in cells. */
    private static final int FAR = 2;

    /** Which cells are streets. */
    private final boolean[] roads = new boolean[SIZE * SIZE];
    /** Which ones are far from any building. */
    private final boolean[] country = new boolean[SIZE * SIZE];
    /** The doors: a cell of a street, and the cell of the building beside it. */
    private final List<Door> doors = new ArrayList<>();
    /** The two ends of the road of the valley, that go on out of the town. */
    private final List<Door> gates = new ArrayList<>();
    /** The cell before each one on the way searched, less than 0 for those not reached. */
    private final int[] before = new int[SIZE * SIZE];
    /** The cells reached. */
    private final int[] reached = new int[SIZE * SIZE];

    /**
     * Read the streets of a town.
     * 
     * @param town The town.
     */
    Streets(TownEditor town)
    {
        super();
        final TownPlan plan = town.getPlan();
        final List<Structure> built = new ArrayList<>();
        for (final Structure structure : plan.getStructures())
        {
            if (town.isBuilt(structure))
            {
                built.add(structure);
            }
        }
        for (int i = 0; i < roads.length; i++)
        {
            final int tx = i % SIZE;
            final int ty = i / SIZE;
            roads[i] = plan.isRoad(tx, ty) && town.isRoadBuilt(tx, ty);
            country[i] = roads[i] && isCountry(built, tx, ty);
            if (roads[i] && (ty == 0 || ty == SIZE - 1))
            {
                gates.add(new Door(null, tx, ty, tx, ty == 0 ? -1 : SIZE));
            }
        }
        built.forEach(this::addDoors);
    }

    /**
     * Tell whether a place is far from the buildings.
     * 
     * @param built The buildings.
     * @param tx The column.
     * @param ty The row.
     * @return <code>true</code> if it is.
     */
    private static boolean isCountry(List<Structure> built, int tx, int ty)
    {
        for (final Structure structure : built)
        {
            if (tx >= structure.tx() - FAR && tx < structure.tx() + structure.type().getWidth() + FAR
                && ty >= structure.ty() - FAR && ty < structure.ty() + structure.type().getHeight() + FAR)
            {
                return false;
            }
        }
        return true;
    }

    /**
     * Add the doors of a building: each of its sides along a street.
     * 
     * @param structure The building.
     */
    private void addDoors(Structure structure)
    {
        final int width = structure.type().getWidth();
        for (int i = 0; i < width * structure.type().getHeight() * SIDES; i++)
        {
            final int tx = structure.tx() + i / SIDES % width;
            final int ty = structure.ty() + i / SIDES / width;
            final int besideX = tx + getStepX(i % SIDES);
            final int besideY = ty + getStepY(i % SIDES);
            if (isStreet(besideX, besideY))
            {
                doors.add(new Door(structure.type(), besideX, besideY, tx, ty));
            }
        }
    }

    /**
     * Get the columns to the cell beside.
     * 
     * @param side The side, from 0 to 3.
     * @return The step.
     */
    private static int getStepX(int side)
    {
        return side % 2 == 0 ? 1 - side : 0;
    }

    /**
     * Get the rows to the cell beside.
     * 
     * @param side The side, from 0 to 3.
     * @return The step.
     */
    private static int getStepY(int side)
    {
        return side % 2 == 0 ? 0 : 2 - side;
    }

    /**
     * Tell whether there is a street.
     * 
     * @param tx The column.
     * @param ty The row.
     * @return <code>true</code> if there is one.
     */
    boolean isStreet(int tx, int ty)
    {
        return TownGround.isInside(tx, ty) && roads[ty * SIZE + tx];
    }

    /**
     * Tell whether a street is in the country.
     * 
     * @param tx The column.
     * @param ty The row.
     * @return <code>true</code> if it is a street far from the buildings.
     */
    boolean isCountry(int tx, int ty)
    {
        return TownGround.isInside(tx, ty) && country[ty * SIZE + tx];
    }

    /**
     * Get an end of the road of the valley.
     * 
     * @param random The random numbers.
     * @param other The end that is not wanted, <code>null</code> for any.
     * @return The end, <code>null</code> for none.
     */
    Door getGate(RandomSource random, Door other)
    {
        if (gates.isEmpty())
        {
            return null;
        }
        final int index = random.nextInt(gates.size());
        return gates.get(gates.get(index).equals(other) ? (index + 1) % gates.size() : index);
    }

    /**
     * Get the door of a building.
     * 
     * @param random The random numbers.
     * @param places The buildings that suit.
     * @return The door, <code>null</code> if there is no such building.
     */
    Door getDoor(RandomSource random, Places places)
    {
        int suited = 0;
        Door found = null;
        for (int i = 0; i < doors.size(); i++)
        {
            // Each one takes the place of those before with the same chance as theirs.
            if (places.contains(doors.get(i).type))
            {
                suited++;
                found = random.nextInt(suited) == 0 ? doors.get(i) : found;
            }
        }
        return found;
    }

    /**
     * Add the shortest way between two cells of the streets, without the first one if the route is already there.
     * 
     * @param from Where it comes from.
     * @param to Where it goes.
     * @param route Takes the cells.
     * @param again Whether the route is already on the first cell.
     * @return <code>false</code> if there is no way.
     */
    boolean find(Door from, Door to, Route route, boolean again)
    {
        final int start = to.streetY * SIZE + to.streetX;
        final int end = from.streetY * SIZE + from.streetX;
        Arrays.fill(before, -1);
        before[start] = start;
        reached[0] = start;
        int count = 1;
        for (int i = 0; i < count && before[end] < 0; i++)
        {
            for (int side = 0; side < SIDES; side++)
            {
                final int tx = reached[i] % SIZE + getStepX(side);
                final int ty = reached[i] / SIZE + getStepY(side);
                if (isStreet(tx, ty) && before[ty * SIZE + tx] < 0)
                {
                    before[ty * SIZE + tx] = reached[i];
                    reached[count] = ty * SIZE + tx;
                    count++;
                }
            }
        }
        if (before[end] < 0)
        {
            return false;
        }
        int cell = end;
        if (!again)
        {
            route.add(cell % SIZE, cell / SIZE);
        }
        while (cell != start)
        {
            cell = before[cell];
            route.add(cell % SIZE, cell / SIZE);
        }
        return true;
    }

    /**
     * A place where the streets are left: the side of a building or the end of the road.
     * 
     * @param type The building, <code>null</code> for the end of the road.
     * @param streetX The column of the street.
     * @param streetY The row of the street.
     * @param tx The column beside it, in the building or out of the town.
     * @param ty The row beside it.
     */
    record Door(StructureType type, int streetX, int streetY, int tx, int ty)
    {
        // Values only.
    }
}
