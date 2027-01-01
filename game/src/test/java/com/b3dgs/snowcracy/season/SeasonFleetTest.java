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
package com.b3dgs.snowcracy.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.economy.Entry;
import com.b3dgs.snowcracy.fleet.Fleet;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.staff.Trade;
import com.b3dgs.snowcracy.town.Service;
import com.b3dgs.snowcracy.town.Structure;
import com.b3dgs.snowcracy.town.StructureType;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.town.TownProblem;

/**
 * Test the snow groomers in the days of a {@link Season}.
 */
final class SeasonFleetTest
{
    /** The part of a saved game with the groomers. */
    private static final String PART = "\"groomers\"\\s*:\\s*\\{[^}]*\\}\\s*,?";

    /** The area with a resort. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its days. */
    private final Season season = TestArea.createSeason(map, true);
    /** Its groomers. */
    private final Fleet fleet = season.getOperation().getCare().getFleet();

    /**
     * Create the test.
     */
    SeasonFleetTest()
    {
        super();
    }

    /**
     * Get the places of the garages for groomers.
     * 
     * @param town The town.
     * @return The places.
     */
    private static int getPlaces(TownEditor town)
    {
        return town.getAmenities().getCapacity(Service.GROOMERS);
    }

    /**
     * Test that a resort that is built starts with the groomers its runs need and a spare one, in garages, with two
     * drivers each.
     */
    @Test
    void testStart()
    {
        double kilometers = 0;
        for (final Run run : map.getEditor().getResort().runs())
        {
            kilometers += run.grade().isRoute() ? 0 : run.profile().length() / 1000;
        }
        assertEquals((int) Math.ceil(kilometers / 10), fleet.getNeeded());
        assertEquals(fleet.getNeeded() + 1, fleet.getCount());
        assertEquals(0, fleet.getMissing());
        assertEquals((fleet.getCount() + 2) / 3 * 3, getPlaces(season.getTownEditor()));
        assertEquals(2 * fleet.getCount(), season.getStaff().getNeeded(Trade.DRIVERS));
    }

    /**
     * Test that a mountain without a resort has a groomer in a garage for its first runs.
     */
    @Test
    void testEmpty()
    {
        final Season empty = TestArea.createSeason(TestArea.create(Start.EMPTY), false);
        assertEquals(1, empty.getOperation().getCare().getFleet().getCount());
        assertEquals(0, empty.getOperation().getCare().getFleet().getNeeded());
        assertEquals(3, getPlaces(empty.getTownEditor()));
        assertTrue(empty.getOperation().getCare().getShifts(empty.getSnowDay()).isEmpty());
    }

    /**
     * Test that a groomer is paid at once with the works, and that the garage it needs cannot be removed.
     */
    @Test
    void testBuy()
    {
        TestArea.setCash(season, 10_000_000);
        final int places = getPlaces(season.getTownEditor());
        final int start = fleet.getCount();
        final long works = season.getBudget().getCurrent().get(Entry.WORKS);
        while (fleet.hasPlace())
        {
            assertTrue(fleet.buy());
        }
        assertEquals(places, fleet.getCount());
        assertFalse(fleet.buy());
        final long paid = (places - start) * fleet.getRules().price();
        assertEquals(10_000_000 - paid, season.getBudget().getCash());
        assertEquals(works + paid, season.getBudget().getCurrent().get(Entry.WORKS));

        final Structure garage = season.getTownEditor()
                                       .getPlan()
                                       .getStructures()
                                       .stream()
                                       .filter(structure -> structure.type() == StructureType.GROOMER_GARAGE)
                                       .findFirst()
                                       .orElseThrow();
        assertEquals(TownProblem.GROOMERS, season.getTownEditor().checkRemoval(garage.tx(), garage.ty(), true));
        while (fleet.getCount() > places - 3)
        {
            assertTrue(fleet.sell());
        }
        assertEquals(TownProblem.NONE, season.getTownEditor().checkRemoval(garage.tx(), garage.ty(), true));
    }

    /**
     * Test that a saved game keeps its groomers, and that one saved before there were any gets those its runs need.
     */
    @Test
    void testSave()
    {
        final int start = fleet.getCount();
        assertTrue(fleet.sell());
        TestArea.change(season, "no such part", "");
        assertEquals(start - 1, season.getOperation().getCare().getFleet().getCount());
        TestArea.change(season, PART, "");
        assertEquals(start, season.getOperation().getCare().getFleet().getCount());
        assertTrue(getPlaces(season.getTownEditor()) >= start);
    }
}
