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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.construction.Progress;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Test the town the player changes.
 */
final class TownEditorTest
{
    /** The seed of the area. */
    private static final long SEED = 38;
    /** The rules of the game. */
    private static final TownRules RULES = TownRules.load(Game.createResources());

    /** The town. */
    private final TownEditor town = new TownEditor(SEED, RULES, 0);
    /** The column of the road of the valley. */
    private final int road = town.getGround().getRoad();

    /**
     * Find a free place for a building.
     * 
     * @param editor The town.
     * @param type Its type.
     * @return The building.
     */
    private static Structure find(TownEditor editor, StructureType type)
    {
        for (int ty = 0; ty < TownGround.SIZE; ty++)
        {
            for (int tx = 0; tx < TownGround.SIZE; tx++)
            {
                final Structure structure = new Structure(type, tx, ty);
                if (editor.check(structure) == TownProblem.NONE)
                {
                    return structure;
                }
            }
        }
        throw new IllegalStateException("No place");
    }

    /**
     * Find free ground a road can take from the road of the valley.
     * 
     * @return The first cell and the last one, beside the road and 3 cells away.
     */
    private List<Cell> findRoad()
    {
        for (int ty = 1; ty < TownGround.SIZE - 1; ty++)
        {
            final Cell from = new Cell(road + 1, ty);
            final Cell to = new Cell(road + 3, ty);
            if (town.draftRoad(from, to).problem() == TownProblem.NONE && town.getPlan().isFree(road + 1, ty)
                && town.getPlan().isFree(road + 3, ty))
            {
                return List.of(from, to);
            }
        }
        throw new IllegalStateException("No ground");
    }

    /**
     * Test that the towns of the start hold together on many areas, always the same on each.
     */
    @Test
    void testStart()
    {
        for (long seed = 0; seed < 40; seed++)
        {
            final TownEditor village = new TownEditor(seed, RULES, 0);
            final TownEditor developed = new TownEditor(seed, RULES, 1);
            assertEquals(village.getPlan().getStructures(), new TownEditor(seed, RULES, 0).getPlan().getStructures());
            assertEquals(27, village.getPlan().getStructures().size());
            assertEquals(55, developed.getPlan().getStructures().size());
            for (final TownEditor editor : List.of(village, developed))
            {
                assertTrue(editor.getPlan().isLinked(editor.getGround().getRoad()));
                assertEquals(0, editor.getPlanned());
                assertTrue(editor.getValue() > 0);
                for (final Service service : Service.values())
                {
                    // The garages come with the groomers.
                    assertEquals(service != Service.GROOMERS,
                                 editor.getAmenities().getCapacity(service) > 0,
                                 service.name());
                }
            }
            assertEquals(1140, village.getAmenities().getCapacity(Service.BEDS));
            assertEquals(4140, developed.getAmenities().getCapacity(Service.BEDS));
            final TownEditor half = new TownEditor(seed, RULES, 0.5);
            assertTrue(half.getPlan().isLinked(half.getGround().getRoad()));
            assertTrue(half.getAmenities().getCapacity(Service.BEDS) > 2000);
            assertTrue(half.getAmenities().getCapacity(Service.BEDS) < 3300);
        }
    }

    /**
     * Test that a building offers something once built, and is set aside until then.
     */
    @Test
    void testBuild()
    {
        final Structure hotel = find(town, StructureType.HOTEL);
        final int beds = town.getAmenities().getCapacity(Service.BEDS);
        final int changes = town.getChanges();
        town.add(hotel);
        assertTrue(town.getChanges() > changes);
        assertFalse(town.isBuilt(hotel));
        assertEquals(hotel, town.getPlan().getStructure(hotel.tx() + 1, hotel.ty() + 1));
        assertEquals(RULES.getPrice(StructureType.HOTEL), town.getPlanned());
        assertEquals(beds, town.getAmenities().getCapacity(Service.BEDS));
        assertEquals(TownProblem.OCCUPIED, town.check(hotel));
        assertFalse(town.add(hotel));
        town.undo();
        assertNull(town.getPlan().getStructure(hotel.tx(), hotel.ty()));
        assertFalse(town.isUndoable());
    }

    /**
     * Test that a building takes some days, starts in the works season only, and then opens.
     */
    @Test
    void testWorks()
    {
        final Structure hotel = find(town, StructureType.HOTEL);
        final int beds = town.getAmenities().getCapacity(Service.BEDS);
        final long value = town.getValue();
        town.add(hotel);
        final int days = RULES.buildings().get(StructureType.HOTEL).days();
        assertFalse(town.pass(false), "New works wait for the works season");
        assertFalse(town.getProgress(hotel).isStarted());
        assertFalse(town.pass(true));
        assertEquals(new Progress(1, days), town.getProgress(hotel));
        assertFalse(town.isBuilt(hotel));
        assertTrue(town.isWorking());
        for (int i = 2; i < days; i++)
        {
            assertFalse(town.pass(false), "What is started goes on");
        }
        assertTrue(town.pass(false));
        assertNull(town.getProgress(hotel));
        assertFalse(town.isWorking());
        assertTrue(town.isBuilt(hotel));
        assertFalse(town.isUndoable());
        assertEquals(0, town.getPlanned());
        assertEquals(value + RULES.getPrice(StructureType.HOTEL), town.getValue());
        assertEquals(beds + 250, town.getAmenities().getCapacity(Service.BEDS));
    }

    /**
     * Test what is refused.
     */
    @Test
    void testRefused()
    {
        assertEquals(TownProblem.OUTSIDE, town.check(new Structure(StructureType.BAR, 0, 0)));
        assertEquals(TownProblem.OCCUPIED, town.check(new Structure(StructureType.BAR, road, 30)));
        final Structure church = new Structure(StructureType.CHURCH, 0, 0);
        assertFalse(town.add(church));
        town.setPurse(cost -> cost < RULES.getPrice(StructureType.POOL));
        final Structure pool = find(new TownEditor(SEED, RULES, 0), StructureType.POOL);
        assertEquals(TownProblem.MONEY, town.check(pool));
        assertEquals(TownProblem.NONE, town.check(new Structure(StructureType.HOTEL, pool.tx(), pool.ty())));
    }

    /**
     * Test that a building needs a road.
     */
    @Test
    void testRoad()
    {
        final List<Cell> ends = findRoad();
        final Cell end = ends.get(1);
        final Structure bar = new Structure(StructureType.BAR, end.tx(), end.ty());
        assertTrue(List.of(TownProblem.NO_ROAD, TownProblem.NONE).contains(town.check(bar)));
        assertEquals(TownProblem.NO_ROAD, town.draftRoad(end, end).problem());
        final RoadDraft draft = town.draftRoad(ends.get(0), end);
        assertEquals(3, draft.cells().size());
        assertEquals(3 * RULES.road(), draft.cost());
        town.add(draft);
        assertEquals(draft.cost(), town.getPlanned());
        assertTrue(town.getPlan().isRoad(end.tx(), end.ty()));
        assertFalse(town.isRoadBuilt(end.tx(), end.ty()));
        assertEquals(TownProblem.CUTS, town.checkRemoval(ends.get(0).tx(), end.ty(), true));
        assertEquals(TownProblem.NONE, town.checkRemoval(end.tx(), end.ty(), false));
        town.remove(end.tx(), end.ty(), false);
        assertFalse(town.getPlan().isRoad(end.tx(), end.ty()));
    }

    /**
     * Test what can be removed, and when.
     */
    @Test
    void testRemove()
    {
        assertEquals(TownProblem.LANDMARK, town.checkRemoval(road, 30, true));
        assertEquals(TownProblem.OUTSIDE, town.checkRemoval(0, 0, true));
        final int beds = town.getAmenities().getCapacity(Service.BEDS);
        for (final Structure structure : town.getPlan().getStructures())
        {
            final boolean landmark = structure.type().isLandmark();
            assertEquals(landmark ? TownProblem.LANDMARK : TownProblem.NONE,
                         town.checkRemoval(structure.tx(), structure.ty(), true));
            assertEquals(landmark ? TownProblem.LANDMARK : TownProblem.BUILT,
                         town.checkRemoval(structure.tx(), structure.ty(), false));
        }
        final Structure residence = town.getPlan().getStructures().get(1);
        assertEquals(StructureType.RESIDENCE, residence.type());
        town.remove(residence.tx() + 2, residence.ty() + 1, true);
        assertEquals(beds - 500, town.getAmenities().getCapacity(Service.BEDS));
        town.undo();
        assertEquals(beds, town.getAmenities().getCapacity(Service.BEDS));
        assertEquals(0, town.getPlanned());
    }

    /**
     * Test that a town is found again, with what is only planned.
     */
    @Test
    void testSave()
    {
        final Structure pool = find(town, StructureType.POOL);
        town.add(pool);
        final List<Cell> ends = findRoad();
        town.add(town.draftRoad(ends.get(0), ends.get(1)));
        town.pass(true);
        final StateWriter writer = new StateWriter();
        town.write(writer);
        final TownEditor other = new TownEditor(SEED, RULES, 1);
        other.read(new StateReader(new JsonReader().read(writer.end(), "test").asObject()));
        assertEquals(town.getPlan().getStructures(), other.getPlan().getStructures());
        assertEquals(town.getPlan().getRoads(), other.getPlan().getRoads());
        assertEquals(town.getPlanned(), other.getPlanned());
        assertEquals(town.getValue(), other.getValue());
        assertFalse(other.isBuilt(pool));
        assertEquals(1, other.getProgress(pool).done());
        assertFalse(other.isUndoable());
        assertTrue(other.pass(false), "The road takes two days");
        assertTrue(other.getPlannedRoads().isEmpty());
    }
}
