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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.numeric.CountedPause;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.terrain.MapSettings;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Test {@link Brush}.
 */
final class BrushTest
{
    /**
     * Create the test.
     */
    BrushTest()
    {
        super();
    }

    /**
     * Test that a pause is taken for each row of each pass over the picture, the one of the grains too: its random
     * numbers are slow in a page.
     */
    @Test
    void testPauses()
    {
        final Terrain terrain = new Terrain(MapSettings.of(38));
        final Panorama panorama = new Panorama(terrain, 240, 150);
        final CountedPause pause = new CountedPause();
        final Relief near = Relief.createNear(terrain);
        final Relief far = Relief.createFar(terrain);
        final FallLines lines = new FallLines(panorama, near, far, pause.get());
        int before = pause.getCount();
        final Brush whole = new Brush(lines);
        assertEquals(3 * 150, pause.getCount() - before, "The grains, their sums and the strokes");

        final FallLines part = new FallLines(panorama.cut(2, 0, 0, 80, 60), near, far, pause.get());
        before = pause.getCount();
        final Brush fine = new Brush(part, whole);
        assertEquals(4 * 60, pause.getCount() - before, "The mix with the whole picture too");
        assertTrue(Float.isFinite(fine.get(0)));
    }
}
