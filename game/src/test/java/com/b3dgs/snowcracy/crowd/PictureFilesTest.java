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
package com.b3dgs.snowcracy.crowd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.numeric.CountedPause;
import com.b3dgs.snowcracy.numeric.Pause;

/**
 * Test {@link PictureFiles}.
 */
final class PictureFilesTest
{
    /**
     * Create the test.
     */
    PictureFilesTest()
    {
        super();
    }

    /**
     * Test that the decoding of a large file is cut: the one of the skiers holds a page for a third of a second
     * otherwise.
     */
    @Test
    void testPauses()
    {
        final CountedPause pause = new CountedPause();
        final PictureFiles files = new PictureFiles(Game.createResources(), CrowdPainter.FILES, pause.get());
        assertEquals(512, files.get(Outfits.FILE).getWidth());
        assertTrue(pause.getCount() > 20, "Pauses: " + pause.getCount());
    }

    /**
     * Test that a file that is missing, or was not read, is told.
     */
    @Test
    void testMissing()
    {
        final Resources resources = Game.createResources();
        final List<ResourceKey> missing = List.of(new ResourceKey("images/missing.png"));
        assertThrows(RuntimeException.class, () -> new PictureFiles(resources, missing, Pause.NONE));

        final PictureFiles files = new PictureFiles(resources, List.of(), Pause.NONE);
        assertThrows(IllegalArgumentException.class, () -> files.get(Outfits.FILE));
    }
}
