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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;

/**
 * Test what the player does in the town.
 */
final class TownPlanningTest
{
    /** The town. */
    private final TownEditor town = new TownEditor(38, TownRules.load(Game.createResources()), 0);
    /** The column of the road of the valley. */
    private final int road = town.getGround().getRoad();
    /** What the player does. */
    private final TownPlanning planning = new TownPlanning(town);

    /**
     * Create the test.
     */
    TownPlanningTest()
    {
        super();
    }

    /**
     * Click a cell.
     * 
     * @param tx The column.
     * @param ty The row.
     */
    private void click(int tx, int ty)
    {
        planning.move(tx, ty);
        planning.click();
    }

    /**
     * Find a row where a road can go some cells away from the road of the valley.
     * 
     * @return The row.
     */
    private int findRow()
    {
        for (int ty = 1; ty < TownGround.SIZE - 1; ty++)
        {
            if (town.draftRoad(new Cell(road, ty), new Cell(road + 5, ty)).cost() == 5 * getPrice()
                && town.draftRoad(new Cell(road, ty), new Cell(road + 5, ty)).problem() == TownProblem.NONE)
            {
                return ty;
            }
        }
        throw new IllegalStateException("No ground");
    }

    /**
     * Get the price of a cell of road.
     * 
     * @return The price.
     */
    private static long getPrice()
    {
        return TownRules.load(Game.createResources()).road();
    }

    /**
     * Test that a building follows the pointer, is planned by a click where it can be, and that the tool stays.
     */
    @Test
    void testBuilding()
    {
        planning.choose(StructureType.CHALETS);
        assertTrue(planning.isPlacing());
        assertNull(planning.getGhost());
        planning.move(road, 5);
        assertEquals(TownProblem.OCCUPIED, planning.getProblem());
        planning.click();
        assertEquals(0, town.getPlanned());

        final int row = findRow();
        final int revision = planning.getRevision();
        click(road + 1, row);
        assertTrue(planning.getRevision() > revision);
        assertTrue(town.getPlanned() > 0);
        assertEquals(StructureType.CHALETS, planning.getType());
        assertEquals(TownProblem.OCCUPIED, planning.getProblem());
        planning.leave();
        assertNull(planning.getGhost());
        planning.undo();
        assertEquals(0, town.getPlanned());
        planning.choose(StructureType.CHALETS);
        assertFalse(planning.isPlacing());
    }

    /**
     * Test that a road takes a click for each of its ends, goes on from there, and is left step by step.
     */
    @Test
    void testRoad()
    {
        final int row = findRow();
        planning.chooseRoad();
        assertTrue(planning.isRoad());
        click(road, row);
        assertTrue(planning.isRoadStarted());
        assertEquals(0, town.getPlanned());
        planning.move(road + 5, row);
        assertEquals(5 * getPrice(), planning.getDraft().cost());
        planning.click();
        assertEquals(5 * getPrice(), town.getPlanned());
        assertTrue(planning.isRoadStarted());
        planning.cancel();
        assertFalse(planning.isRoadStarted());
        assertTrue(planning.isRoad());
        planning.cancel();
        assertFalse(planning.isPlacing());
    }

    /**
     * Test that what is planned is removed at any time, what is built only in the works season, and landmarks never.
     */
    @Test
    void testRemove()
    {
        Structure chalets = null;
        Structure church = null;
        for (final Structure structure : town.getPlan().getStructures())
        {
            chalets = structure.type() == StructureType.CHALETS ? structure : chalets;
            church = structure.type() == StructureType.CHURCH ? structure : church;
        }
        assertNotNull(chalets);
        assertNotNull(church);
        planning.remove(true);
        click(church.tx(), church.ty());
        assertEquals(church, planning.getSelectedStructure());
        planning.remove(true);
        assertEquals(TownProblem.LANDMARK, planning.getProblem());
        click(chalets.tx(), chalets.ty());
        assertEquals(TownProblem.NONE, planning.getProblem());
        planning.remove(false);
        assertEquals(TownProblem.BUILT, planning.getProblem());
        assertEquals(chalets, planning.getSelectedStructure());
        planning.remove(true);
        assertNull(planning.getSelected());
        assertNull(town.getPlan().getStructure(chalets.tx(), chalets.ty()));

        click(road, findRow());
        assertNotNull(planning.getSelected());
        assertNull(planning.getSelectedStructure());
        planning.cancel();
        assertNull(planning.getSelected());
    }
}
