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
package com.b3dgs.snowcracy.viewer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Test {@link PictureFrame}.
 */
final class PictureFrameTest
{
    /**
     * Create the test.
     */
    PictureFrameTest()
    {
        super();
    }

    /**
     * Test that a map fills a frame of its aspects, one pixel for one.
     */
    @Test
    void testFill()
    {
        assertEquals(new PictureFrame(0, 0, 1920, 1080, 1), PictureFrame.of(1920, 1080));
        assertEquals(new PictureFrame(0, 0, 1280, 800, 1), PictureFrame.of(1280, 800));
    }

    /**
     * Test that a frame too wide or too high keeps bands around the map.
     */
    @Test
    void testBands()
    {
        assertEquals(new PictureFrame(320, 0, 1920, 1080, 1), PictureFrame.of(2560, 1080));
        assertEquals(new PictureFrame(0, 200, 1200, 800, 1), PictureFrame.of(1200, 1200));
    }

    /**
     * Test that a map keeps a size that can be read and painted on a very small or very large frame.
     */
    @Test
    void testLimits()
    {
        final PictureFrame small = PictureFrame.of(480, 320);
        assertEquals(960, small.width());
        assertEquals(640, small.height());
        assertEquals(0.5f, small.scale());
        final PictureFrame large = PictureFrame.of(3840, 2160);
        assertEquals(2560, large.width());
        assertEquals(1440, large.height());
        assertEquals(1.5f, large.scale());
    }
}
