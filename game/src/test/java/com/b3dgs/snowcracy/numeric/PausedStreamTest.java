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
package com.b3dgs.snowcracy.numeric;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import org.junit.jupiter.api.Test;

/**
 * Test {@link PausedStream}.
 */
final class PausedStreamTest
{
    /**
     * Create the test.
     */
    PausedStreamTest()
    {
        super();
    }

    /**
     * Test that a pause is taken before each piece, and that the content is the one of the file.
     * 
     * @throws IOException If the file cannot be read.
     */
    @Test
    void testRead() throws IOException
    {
        final CountedPause pause = new CountedPause();
        final byte[] content =
        {
            1, 2, 3, 4, 5
        };
        final byte[] read = new byte[content.length];
        try (PausedStream stream = new PausedStream(new ByteArrayInputStream(content), pause.get()))
        {
            assertEquals(3, stream.read(read, 0, 3));
            assertEquals(1, pause.getCount());
            assertEquals(2, stream.read(read, 3, 2));
            assertEquals(2, pause.getCount());
            assertEquals(-1, stream.read(read));
        }
        assertArrayEquals(content, read);
    }
}
