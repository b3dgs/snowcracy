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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.Resort;

/**
 * Test {@link ParkDay} and {@link ParkRules}.
 */
final class ParkDayTest
{
    /** Snow for all the features, in centimeters. */
    private static final double DEEP = 120;

    /** The resort. */
    private final Resort resort = TestArea.create(Start.DEVELOPED).getEditor().getResort();
    /** A park with each feature. */
    private final ParkEditor park = TestPark.create(resort);

    /**
     * Create the test.
     */
    ParkDayTest()
    {
        super();
    }

    /**
     * Test what opens with the run, the snow and the wind.
     */
    @Test
    void testOpen()
    {
        final int count = Feature.values().length;
        assertEquals(ParkStatus.NONE, new ParkDay(new ParkEditor(TestArea.TERRAIN, TestPark.RULES, () -> resort),
                                                  true,
                                                  DEEP,
                                                  0).getStatus());
        assertEquals(ParkStatus.CLOSED, new ParkDay(park, false, DEEP, 0).getStatus());

        final ParkDay fine = new ParkDay(park, true, DEEP, 0);
        assertEquals(ParkStatus.OPEN, fine.getStatus());
        assertEquals(count, fine.getOpen().size());

        assertEquals(ParkStatus.SNOW, new ParkDay(park, true, 0, 0).getStatus());
        final double less = TestPark.RULES.get(Feature.HALFPIPE).snow() - 1;
        final ParkDay thin = new ParkDay(park, true, less, 0);
        assertEquals(ParkStatus.SNOW, thin.getStatus(park.getPlan().get(8, 6)));
        assertTrue(thin.getOpen().size() < count);
        assertTrue(thin.getCare() < fine.getCare());

        final ParkDay windy = new ParkDay(park, true, DEEP, TestPark.RULES.gusts() + 1);
        assertEquals(ParkStatus.OPEN, windy.getStatus());
        for (final Fixture fixture : park.getPlan().fixtures())
        {
            assertEquals(fixture.feature().getKind().isSnow() ? ParkStatus.WIND : ParkStatus.OPEN,
                         windy.getStatus(fixture),
                         fixture.feature().name());
        }

        final Fixture planned = new Fixture(Feature.BOX, 33, 8);
        park.add(planned);
        assertEquals(ParkStatus.PLANNED, new ParkDay(park, true, DEEP, 0).getStatus(planned));
        park.place(TestPark.find(park, resort, park.getSite().run() + 1));
        assertEquals(ParkStatus.PLANNED, new ParkDay(park, true, DEEP, 0).getStatus(), "Not shaped there yet");
    }

    /**
     * Test that a park is liked for its variety, by those it is made for, and that it has room for some of them.
     */
    @Test
    void testAppeal()
    {
        final ParkEditor boxes = new ParkEditor(TestArea.TERRAIN, TestPark.RULES, () -> resort);
        boxes.place(TestPark.find(boxes, resort, 0));
        double before = 0;
        double gain = 1;
        for (int i = 0; i < 4; i++)
        {
            boxes.add(new Fixture(Feature.BOX, 5 + i * 6, 4));
            boxes.build();
            final double appeal = new ParkDay(boxes, true, DEEP, 0).getAppeal(grade -> 1);
            assertTrue(appeal > before && appeal - before < gain, "Each one more is less new");
            gain = appeal - before;
            before = appeal;
        }
        final ParkDay simple = new ParkDay(boxes, true, DEEP, 0);
        assertEquals(0, simple.getAppeal(grade -> grade == Grade.RED ? 1 : 0));
        assertTrue(new ParkDay(park, true, DEEP, 0).getAppeal(grade -> 1) > before);

        assertEquals(4 * TestPark.RULES.get(Feature.BOX).riders(), simple.getPlaces());
        assertEquals(1, simple.getRoom());
        simple.setRiders(simple.getPlaces() * 2);
        assertEquals(0.5, simple.getRoom());
        ParkDay.NONE.setRiders(10);
        assertEquals(0, ParkDay.NONE.getRiders());
    }
}
