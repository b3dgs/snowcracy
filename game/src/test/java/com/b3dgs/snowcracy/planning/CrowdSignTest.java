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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.visitors.Crowding;

/**
 * Test {@link CrowdSign}, and {@link MapGauges} with and without skiers.
 */
final class CrowdSignTest
{
    /** The width of the view. */
    private static final int WIDTH = 1280;
    /** The height of the view. */
    private static final int HEIGHT = 800;

    /**
     * Create the test.
     */
    CrowdSignTest()
    {
        super();
    }

    /**
     * Count the shapes of the sign.
     * 
     * @param crowding The level.
     * @return The count.
     */
    private static int count(Crowding crowding)
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 64);
        CrowdSign.draw(commands, new Shapes(new RecordingBackend().getTextureStore()), crowding, 0, 0, 12);
        return commands.size();
    }

    /**
     * Test that the sign has more skiers at each level, and a ground of its own where they are too many.
     */
    @Test
    void testDraw()
    {
        assertEquals(0, count(Crowding.NONE));
        assertEquals(1, count(Crowding.QUIET));
        assertEquals(3, count(Crowding.MODERATE));
        assertEquals(5, count(Crowding.BUSY));
        assertEquals(10, count(Crowding.CROWDED));
    }

    /**
     * Test that the lifts show their skiers by day, and that the snowpark shows nobody without a park or by night.
     */
    @Test
    void testGauges()
    {
        final PisteMap map = TestArea.create(Start.DEVELOPED);
        final MapView view = TestArea.open(map, WIDTH, HEIGHT);
        final Season season = TestArea.createSeason(map, true);
        season.setSpeed(2);
        while (season.getOperation().countRuns() == 0)
        {
            season.setSpeed(2);
            TestArea.pass(season);
        }
        final MapGauges gauges = new MapGauges();
        final Shapes shapes = new Shapes(new RecordingBackend().getTextureStore());
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 64);
        gauges.setSnow(season.getSnowDay(), 12);
        gauges.setTraffic(season.getVisitors().getTraffic());
        gauges.show(map.getEditor().getResort(), season.getOperation(), view);
        gauges.drawBars(commands, shapes, 0, 0, 1, 1);
        assertTrue(commands.size() > 0);

        final int before = commands.size();
        gauges.drawPark(commands, shapes, 0, 0, 1);
        gauges.setTraffic(null);
        gauges.drawPark(commands, shapes, 0, 0, 1);
        assertEquals(before, commands.size());
    }
}
