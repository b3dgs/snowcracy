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
package com.b3dgs.snowcracy.planning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;

/**
 * Test {@link LiftGauges}.
 */
final class LiftGaugesTest
{
    /** The width of the view. */
    private static final int WIDTH = 1280;
    /** The height of the view. */
    private static final int HEIGHT = 800;

    /** The area with a resort. */
    private final PisteMap map = TestArea.create(Start.DEVELOPED);
    /** Its view. */
    private final MapView view = TestArea.open(map, WIDTH, HEIGHT);
    /** The resort. */
    private final Resort resort = map.getEditor().getResort();
    /** The gauges. */
    private final LiftGauges gauges = new LiftGauges();

    /**
     * Create the test.
     */
    LiftGaugesTest()
    {
        super();
    }

    /**
     * Draw the gauges.
     * 
     * @param operation The state of the lifts.
     * @return The number of shapes.
     */
    private int draw(Operation operation)
    {
        gauges.show(resort, operation, null, view);
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 64);
        gauges.draw(commands, new Shapes(new RecordingBackend().getTextureStore()), 0, 0, 1, 1);
        return commands.size();
    }

    /**
     * Test that each lift that is built has a gauge, and that a broken one has another mark.
     */
    @Test
    void testDraw()
    {
        final Season planned = TestArea.createSeason(map, false);
        assertEquals(0, draw(planned.getOperation()));

        final Season built = TestArea.createSeason(map, true);
        final int all = draw(built.getOperation());
        assertTrue(all > 0);
        for (int day = 0; day < 5000; day++)
        {
            built.getOperation().getMaintenance().breakDown(resort, day, index -> index == 0);
        }
        assertNotEquals(all, draw(built.getOperation()));
        gauges.clear();
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 64);
        gauges.draw(commands, new Shapes(new RecordingBackend().getTextureStore()), 0, 0, 1, 1);
        assertEquals(0, commands.size());
    }
}
