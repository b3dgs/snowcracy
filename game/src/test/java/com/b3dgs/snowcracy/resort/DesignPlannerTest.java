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
package com.b3dgs.snowcracy.resort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.terrain.Area;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Test {@link DesignPlanner} with the {@link Designs} of the mountains made by hand, on their real ground.
 */
final class DesignPlannerTest
{
    /**
     * Create the test.
     */
    DesignPlannerTest()
    {
        super();
    }

    /**
     * Test that the ground allows all that was drawn: each run has a fair way, each station is linked both ways with the
     * town, no lift is longer than its type allows, the ski routes and cross-country ski trails have their place, and each summit is there with its name.
     * 
     * @param area The mountain.
     */
    @ParameterizedTest
    @EnumSource(mode = EnumSource.Mode.EXCLUDE, names = "RANDOM")
    void testDesign(Area area)
    {
        final Design design = Designs.get(area);
        final Terrain terrain = new Terrain(area.createSettings(1));
        final ResortPlanner planner = new ResortPlanner(terrain, new Panorama(terrain, 1920, 1200));
        final Resort resort = planner.plan();

        assertEquals(List.of(), planner.getMissing());
        assertTrue(planner.getNetwork().isConnected());
        assertEquals(new Text(area.getKey()), resort.name());
        assertTrue(resort.lifts().size() >= design.lifts().size());
        for (final Lift lift : resort.lifts())
        {
            assertTrue(lift.length() <= lift.type().getFigures().maxLength(), () -> lift.type() + " " + lift.length());
        }
        assertEquals(design.routes(), resort.runs().stream().filter(run -> run.grade().isRoute()).count());
        assertEquals(design.trails(), resort.trails().size());
        final Set<Text> names = new HashSet<>();
        resort.peaks().forEach(peak -> names.add(peak.name()));
        assertEquals(resort.peaks().size(), names.size());
        for (int i = 0; i < design.summits().size(); i++)
        {
            assertTrue(names.contains(new Text(area.getKey() + ".peak." + i)), "Summit " + i);
        }
    }

    /**
     * Test that chance plans the other mountains.
     */
    @Test
    void testRandom()
    {
        assertNull(Designs.get(Area.RANDOM));
    }

    /**
     * Test that a station at a corner of the area stays in it.
     */
    @Test
    void testCorner()
    {
        final Terrain terrain = new Terrain(Area.RANDOM.createSettings(1));
        final Survey survey = new Survey(terrain, new Panorama(terrain, 1920, 1200));
        final DesignPlanner planner = new DesignPlanner(survey, null, null);
        for (int corner = 0; corner < 4; corner++)
        {
            final Place place = new Place(corner % 2, corner / 2);
            final int cell = planner.find(place);
            final int nearest = Survey.getCell(place.u(), place.v());
            assertTrue(Math.abs(Survey.getColumn(cell) - Survey.getColumn(nearest)) <= 5);
            assertTrue(Math.abs(Survey.getRow(cell) - Survey.getRow(nearest)) <= 5);
        }
    }
}
