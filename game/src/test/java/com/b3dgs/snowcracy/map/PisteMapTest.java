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
package com.b3dgs.snowcracy.map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.painting.Look;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Station;
import com.b3dgs.snowcracy.strings.Strings;
import com.b3dgs.snowcracy.terrain.SnowDepths;

/**
 * Test {@link PisteMap} and {@link MapView}.
 */
final class PisteMapTest
{
    /** The width of the view. */
    private static final int WIDTH = 960;
    /** The side of a part, in pixels. */
    private static final int SIDE = 32;
    /** The height of the view. */
    private static final int HEIGHT = 540;

    /**
     * Draw the runs, the lifts and the names.
     * 
     * @param view The view.
     * @param resort The resort.
     * @param overlay Draws them.
     * @return The pixels, row by row.
     */
    private static int[] draw(MapView view, Resort resort, MapOverlay overlay)
    {
        return view.drawResort(resort, overlay, 1, 1).paint(0, 0, WIDTH, HEIGHT, Pause.NONE);
    }

    /**
     * Create the test.
     */
    PisteMapTest()
    {
        super();
    }

    /**
     * Test that both starts give the same mountain and names, one without lift and run.
     */
    @Test
    void testStart()
    {
        final Resort empty = TestArea.create(Start.EMPTY).getEditor().getResort();
        final Resort developed = TestArea.create(Start.DEVELOPED).getEditor().getResort();

        assertTrue(empty.lifts().isEmpty());
        assertTrue(empty.runs().isEmpty());
        assertEquals(1, empty.stations().size());
        assertFalse(empty.town().buildings().isEmpty());
        assertTrue(developed.lifts().size() >= 9);
        assertEquals(developed.name(), empty.name());
        assertEquals(developed.peaks(), empty.peaks());
        assertEquals(developed.stations().get(0), empty.stations().get(0));
    }

    /**
     * Test that a view is painted, and that the resort is drawn over it without changing it.
     */
    @Test
    void testView()
    {
        final PisteMap map = TestArea.create(Start.EMPTY);
        final Resort developed = TestArea.create(Start.DEVELOPED).getEditor().getResort();
        final MapOverlay overlay = new MapOverlay(Fonts.load(Game.createResources()),
                                                  Strings.load(Game.createResources(), Strings.REFERENCE));
        final MapView view = map.createView(WIDTH, HEIGHT);
        final int[] first = draw(view, map.getEditor().getResort(), overlay);
        assertEquals(WIDTH * HEIGHT, view.drawGround(new Look(SnowDepths.DEEP, 1000)).length);
        assertFalse(Arrays.equals(first, draw(view, developed, overlay)));
        assertArrayEquals(first, draw(view, map.getEditor().getResort(), overlay));
        assertEquals(SIDE * SIDE, view.paintGround(4, 1000, 1500, SIDE).draw(new Look(SnowDepths.DEEP, 1000)).length);
        assertTrue(view.drawTitle(developed, overlay, 1).getWidth() < WIDTH);
        assertTrue(view.drawLegend(developed, overlay, 1).getY() > HEIGHT / 2);
    }

    /**
     * Test that a place of the ground and its pixel give each other, and that there is no ground in the sky.
     */
    @Test
    void testGround()
    {
        final PisteMap map = TestArea.create(Start.DEVELOPED);
        final MapView view = TestArea.open(map, WIDTH, HEIGHT);
        for (final Station station : map.getEditor().getResort().stations())
        {
            final GroundPoint point = station.getPoint();
            if (view.isVisible(point))
            {
                final GroundPoint found = view.getGround(view.getX(point), view.getY(point) + 1);
                assertNotNull(found);
                assertTrue(found.getDistance(point) < 150, () -> "Distance " + found.getDistance(point));
                // Between two pixels: the map is also looked at eight times closer.
                final GroundPoint exact = view.getGround(view.getX(point), view.getY(point) + 0.4);
                final double error = view.getY(exact) - view.getY(point) - 0.4;
                assertTrue(Math.abs(error) < 0.1, () -> "Error " + error);
            }
        }

        assertNull(view.getGround(WIDTH / 2.0, 1));
        assertNull(view.getGround(-1, HEIGHT / 2.0));
        assertNull(view.getGround(WIDTH / 2.0, HEIGHT));
        assertNull(view.getGround(Double.NaN, Double.NaN));
    }
}
