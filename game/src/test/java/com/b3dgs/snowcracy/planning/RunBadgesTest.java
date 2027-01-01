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

import java.util.EnumSet;
import java.util.Set;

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
import com.b3dgs.snowcracy.visitors.DayCrowding;
import com.b3dgs.snowcracy.weather.SnowDay;
import com.b3dgs.snowcracy.weather.SnowQuality;

/**
 * Test {@link RunBadges}.
 */
final class RunBadgesTest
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
    /** The badges. */
    private final RunBadges badges = new RunBadges();

    /**
     * Create the test.
     */
    RunBadgesTest()
    {
        super();
    }

    /**
     * Count the shapes of the badges.
     * 
     * @param snow The snow of the day.
     * @param hour The hour.
     * @param operation What is open.
     * @param crowding Where the skiers are.
     * @return The count.
     */
    private int draw(Operation operation, SnowDay snow, int hour, DayCrowding crowding)
    {
        badges.show(resort, operation, snow, hour, crowding, view);
        return draw();
    }

    /**
     * Draw the badges.
     * 
     * @return The count of shapes.
     */
    private int draw()
    {
        final CommandBuffer commands = new CommandBuffer(WIDTH, HEIGHT, 64);
        badges.draw(commands, new Shapes(new RecordingBackend().getTextureStore()), 0, 0, 1, 1);
        return commands.size();
    }

    /**
     * Test that each open run has a badge, whatever its snow, and that a closed one has none.
     */
    @Test
    void testDraw()
    {
        final Season season = TestArea.createSeason(map, true);
        assertEquals(0, draw(season.getOperation(), season.getSnowDay(), 12, null), "Closed before the winter");

        season.setSpeed(2);
        final Set<SnowQuality> seen = EnumSet.noneOf(SnowQuality.class);
        for (int day = 0; day < 6000 && seen.size() < SnowQuality.values().length - 1; day++)
        {
            TestArea.pass(season);
            if (season.isPaused())
            {
                season.togglePause();
            }
            if (season.getOperation().countRuns() > 0)
            {
                for (int hour = SnowDay.FIRST; hour < season.getSnowDay().getClosing(); hour += 2)
                {
                    final int count = draw(season.getOperation(),
                                           season.getSnowDay(),
                                           hour,
                                           season.getVisitors().getTraffic().getCrowding());
                    assertTrue(count >= 4 * season.getOperation().countRuns());
                    for (int i = 0; i < resort.runs().size(); i++)
                    {
                        seen.add(season.getOperation().getQuality(i, season.getSnowDay(), hour));
                    }
                }
            }
        }
        assertEquals(EnumSet.complementOf(EnumSet.of(SnowQuality.NONE)), seen);
        badges.clear();
        assertEquals(0, draw());
    }
}
