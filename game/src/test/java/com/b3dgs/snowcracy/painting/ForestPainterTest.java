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
package com.b3dgs.snowcracy.painting;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.numeric.CountedPause;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.terrain.Exposure;

/**
 * Test {@link ForestPainter}.
 */
final class ForestPainterTest
{
    /** Width of the whole picture. */
    private static final int WIDTH = 480;
    /** Height of the whole picture. */
    private static final int HEIGHT = 300;
    /** Side of the part seen from close. */
    private static final int SIDE = 200;

    /**
     * Create the test.
     */
    ForestPainterTest()
    {
        super();
    }

    /**
     * Test that the painting of the trees is cut: those of a part seen from close hold a page for a fifth of a second
     * otherwise.
     */
    @Test
    void testPauses()
    {
        final PisteMap map = TestArea.create(Start.EMPTY);
        final Panorama whole = new Panorama(map.getTerrain(), WIDTH, HEIGHT);
        final Relief near = Relief.createNear(map.getTerrain());
        final FallLines lines = new FallLines(whole, near, Relief.createFar(map.getTerrain()), Pause.NONE);
        final Subject subject = new Subject(map.getTerrain(), whole, map.getEditor().getResort(), true);
        final Forest forest = new Forest(subject, near, new Streaks(map.getTerrain().getNoise(), lines), null);

        final Panorama part = whole.cut(4, WIDTH * 2 - SIDE / 2, HEIGHT * 2, SIDE, SIDE);
        final SnowCover cover = new SnowCover(SIDE * SIDE, Exposure.NORTH);
        final Canvas canvas = new Canvas(SIDE, SIDE, cover, Ink.DEEP);
        final CountedPause pause = new CountedPause();
        final Subject close = new Subject(map.getTerrain(), part, map.getEditor().getResort(), true);
        new ForestPainter(close, forest, canvas).paint(pause.get());
        assertTrue(pause.getCount() > 10, "Pauses: " + pause.getCount());
    }
}
