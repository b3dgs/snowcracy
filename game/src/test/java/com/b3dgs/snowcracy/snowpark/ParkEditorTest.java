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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Test {@link ParkEditor}, {@link ParkSite} and {@link ParkPlanning}.
 */
final class ParkEditorTest
{
    /** The resort. */
    private final ResortEditor editor = TestArea.create(Start.DEVELOPED).getEditor();
    /** The park. */
    private final ParkEditor park = new ParkEditor(TestArea.TERRAIN, TestPark.RULES, editor::getResort);

    /**
     * Create the test.
     */
    ParkEditorTest()
    {
        super();
    }

    /**
     * Test that the park needs a run that is long, and neither flat nor steep.
     */
    @Test
    void testPlace()
    {
        assertFalse(park.isPlaced());
        assertNull(park.getSign());
        assertNull(ParkSite.find(editor.getResort(), new GroundPoint(0, 0)));
        assertFalse(park.place(null));
        assertEquals(ParkProblem.NO_RUN, park.check((ParkSite) null));

        final Set<ParkProblem> found = EnumSet.noneOf(ParkProblem.class);
        for (int i = 0; i < editor.getResort().runs().size(); i++)
        {
            for (int j = 0; j < editor.getResort().runs().get(i).path().size(); j++)
            {
                final ParkSite site = new ParkSite(i, editor.getResort().runs().get(i).path(), j);
                final ParkProblem problem = park.check(site);
                final double slope = site.getSlope(TestArea.TERRAIN);
                final boolean good = slope >= TestPark.RULES.gentlest() && slope <= TestPark.RULES.steepest();
                assertTrue(problem != ParkProblem.NONE || good, slope + " %");
                found.add(problem);
            }
        }
        assertTrue(found.contains(ParkProblem.NONE) && found.size() > 1, () -> "Only " + found);

        final ParkSite site = TestPark.find(park, editor.getResort(), 0);
        assertTrue(park.place(site));
        assertTrue(park.isPlaced());
        assertFalse(park.isShaped());
        assertEquals(site.getPlace(), park.getSign());
        assertEquals(site.run(), park.getSite().run());
        park.build();
        assertTrue(park.isShaped());
        assertFalse(park.isUndoable());

        while (!editor.getResort().runs().isEmpty())
        {
            editor.removeRun(0);
        }
        assertTrue(park.isPlaced());
        assertNull(park.getSite(), "Its run is gone");
    }

    /**
     * Test that a feature needs free snow, with room to gain speed and to land.
     */
    @Test
    void testFeatures()
    {
        TestPark.fill(park, editor.getResort());
        final int count = Feature.values().length;
        assertEquals(count, park.getPlan().fixtures().size());
        assertEquals(ParkProblem.OCCUPIED, park.check(new Fixture(Feature.BOX, 9, 7)));
        assertEquals(ParkProblem.RUN_IN, park.check(new Fixture(Feature.BOX, 22, 7)));
        assertEquals(ParkProblem.OUTSIDE, park.check(new Fixture(Feature.BOX, 39, 7)));
        assertEquals(ParkProblem.OUTSIDE, park.check(new Fixture(Feature.HALFPIPE, 24, 7)));
        assertFalse(park.add(new Fixture(Feature.BOX, 9, 7)));

        long price = 0;
        for (final Feature feature : Feature.values())
        {
            price += TestPark.RULES.get(feature).price();
        }
        assertEquals(price, park.getPlanned());
        assertEquals(0, park.getValue());
        park.undo();
        assertEquals(count - 1, park.getPlan().fixtures().size());
        park.build();
        assertEquals(0, park.getPlanned());
        assertEquals(price - TestPark.RULES.get(Feature.KINK).price(), park.getValue());

        final Fixture box = park.getPlan().get(3, 1);
        assertEquals(Feature.BOX, box.feature());
        park.remove(box);
        assertNull(park.getPlan().get(3, 1));
        assertEquals(0, park.getPlanned());
        assertTrue(park.add(box));
        assertEquals(0, park.getPlanned(), "It still stands there");

        park.setPurse(cost -> cost < TestPark.RULES.get(Feature.RAIL).price());
        assertEquals(ParkProblem.MONEY, park.check(new Fixture(Feature.RAIL, 32, 8)));
    }

    /**
     * Test what the player does with the pointer.
     */
    @Test
    void testPlanning()
    {
        park.place(TestPark.find(park, editor.getResort(), 0));
        final ParkPlanning planning = new ParkPlanning(park);
        planning.choose(Feature.JUMP_SMALL);
        assertTrue(planning.isPlacing());
        assertNull(planning.getGhost());
        planning.move(10, 4);
        assertEquals(ParkProblem.NONE, planning.getProblem());
        final Fixture jump = planning.getGhost();
        assertTrue(jump.isOn(10, 4));
        planning.click();
        assertEquals(1, park.getPlan().fixtures().size());
        planning.click();
        assertEquals(1, park.getPlan().fixtures().size());
        assertEquals(ParkProblem.OCCUPIED, planning.getProblem());

        planning.leave();
        assertNull(planning.getGhost());
        planning.cancel();
        assertFalse(planning.isPlacing());
        planning.move(10, 4);
        planning.click();
        assertEquals(jump, planning.getSelected());
        planning.cancel();
        assertNull(planning.getSelected());
        planning.click();
        planning.remove();
        assertNull(planning.getSelected());
        assertTrue(park.getPlan().fixtures().isEmpty());
        planning.undo();
        assertEquals(1, park.getPlan().fixtures().size());
    }

    /**
     * Read a park.
     * 
     * @param content What was written.
     * @return The park.
     */
    private ParkEditor read(String content)
    {
        final ParkEditor other = new ParkEditor(TestArea.TERRAIN, TestPark.RULES, editor::getResort);
        other.read(new StateReader(new JsonReader().read(content.getBytes(StandardCharsets.UTF_8), "test").asObject()));
        return other;
    }

    /**
     * Test that a park is the same once read again, what is shaped and what is not, and that a broken one is refused.
     */
    @Test
    void testSave()
    {
        TestPark.fill(park, editor.getResort());
        park.build();
        final Fixture last = new Fixture(Feature.BOX, 33, 8);
        assertTrue(park.add(last));
        final StateWriter file = new StateWriter();
        park.write(file);
        final String content = new String(file.end(), StandardCharsets.UTF_8);
        final ParkEditor other = read(content);
        assertEquals(park.getPlan(), other.getPlan());
        assertEquals(park.getSign(), other.getSign());
        assertEquals(park.getPlanned(), other.getPlanned());
        assertTrue(other.isShaped());
        assertFalse(other.isBuilt(last));
        assertNotNull(other.getSite());

        assertFalse(read("{}").isPlaced());
        final String full = content.replaceAll("\"x\"\\s*:\\s*\\d+", "\"x\": 5");
        assertThrows(IllegalArgumentException.class, () -> read(full));
    }

    /**
     * Test that a ski route has no snowpark.
     */
    @Test
    void testRoute()
    {
        final Resort resort = TestArea.create(Start.DEVELOPED).getEditor().getResort();
        final List<Run> routes = new ArrayList<>();
        for (final Run run : resort.runs())
        {
            routes.add(new Run(run.name(), Grade.ROUTE, run.start(), run.end(), run.path(), run.profile()));
        }
        final GroundPoint place = resort.runs().get(0).path().getPoint(5);
        assertNotNull(ParkSite.find(resort, place));
        assertNull(ParkSite.find(new Resort(resort.name(),
                                            resort.stations(),
                                            resort.lifts(),
                                            routes,
                                            resort.services(),
                                            resort.town(),
                                            resort.peaks(),
                                            resort.cannons()),
                                 place));
    }
}
