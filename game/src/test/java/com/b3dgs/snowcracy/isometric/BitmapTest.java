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
package com.b3dgs.snowcracy.isometric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.numeric.CountedPause;

/**
 * Test {@link Bitmap}.
 */
final class BitmapTest
{
    /** The ground of the town. */
    private static final ResourceKey GROUND = new ResourceKey("images/town/ground.png");

    /**
     * Create the test.
     */
    BitmapTest()
    {
        super();
    }

    /**
     * Test that the decoding of the ground, the largest file, is cut.
     */
    @Test
    void testPauses()
    {
        final CountedPause pause = new CountedPause();
        final Bitmap ground = Bitmap.read(Game.createResources(), GROUND, pause.get());
        assertEquals(1536, ground.getWidth());
        assertTrue(pause.getCount() > 25, "Pauses: " + pause.getCount());
    }
}
