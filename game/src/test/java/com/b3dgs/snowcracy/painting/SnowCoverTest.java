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

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.SnowLines;

/**
 * Test {@link SnowCover}.
 */
final class SnowCoverTest
{
    /** The accuracy of the shares. */
    private static final double ACCURACY = 0.001;

    /**
     * Create the test.
     */
    SnowCoverTest()
    {
        super();
    }

    /**
     * Test that what stands on the ground has the snow of its own altitude on every side, and keeps it once cropped.
     */
    @Test
    void testFlat()
    {
        final SnowCover cover = new SnowCover(16, Exposure.values()[0]);
        cover.setFlat(5, 1200);
        cover.setFlat(6, 1800);
        final float[] ends = SnowCover.getEnds(new SnowLines(1500, 1500, 1500, 1500));
        assertEquals(0, cover.get(5, ends), ACCURACY);
        assertEquals(1, cover.get(6, ends), ACCURACY);
        final SnowCover part = cover.crop(4, 1, 2);
        assertEquals(0, part.get(0, ends), ACCURACY);
        assertEquals(1, part.get(1, ends), ACCURACY);
    }
}
