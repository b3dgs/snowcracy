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
package com.b3dgs.snowcracy.save;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;

/**
 * Test {@link StateWriter} and {@link StateReader}.
 */
final class StateTest
{
    /** A constant. */
    private enum Side
    {
        /** One side. */
        LEFT,
        /** The other one. */
        RIGHT
    }

    /**
     * Create the test.
     */
    StateTest()
    {
        super();
    }

    /**
     * Read what was written.
     * 
     * @param writer Where it was written.
     * @return The reader.
     */
    private static StateReader read(StateWriter writer)
    {
        return new StateReader(new JsonReader().read(writer.end(), "test").asObject());
    }

    /**
     * Test that each value is read as it was written.
     */
    @Test
    void testValues()
    {
        final StateWriter writer = new StateWriter();
        writer.put("int", 3);
        writer.put("long", Long.MIN_VALUE);
        writer.put("double", 0.1);
        writer.put("round", 2.0);
        writer.put("boolean", true);
        writer.put("text", "Snow");
        writer.put("enum", Side.RIGHT);
        writer.put("doubles", 0.5, 1);
        writer.put("ints", 4, 5);
        writer.putPart("part", part -> part.put("int", 6));
        writer.putList("list", List.of("a", "b"), (text, part) -> part.put("text", text));
        final StateReader reader = read(writer);

        assertEquals(3, reader.getInt("int", 0));
        assertEquals(Long.MIN_VALUE, reader.getLong("long", 0));
        assertEquals(0.1, reader.getDouble("double", 0));
        assertEquals(2.0, reader.getDouble("round", 0));
        assertTrue(reader.getBoolean("boolean", false));
        assertEquals("Snow", reader.getText("text", ""));
        assertEquals(Side.RIGHT, reader.getEnum("enum", Side.LEFT));
        assertArrayEquals(new double[]
        {
            0.5, 1
        }, reader.getDoubles("doubles"));
        final int[] ints = new int[2];
        reader.fill("ints", ints);
        assertArrayEquals(new int[]
        {
            4, 5
        }, ints);
        assertEquals(6, reader.getPart("part").getInt("int", 0));
        assertEquals("b", reader.getList("list").get(1).getText("text", ""));
    }

    /**
     * Test that a missing value gives the one to take in its place.
     */
    @Test
    void testMissing()
    {
        final StateReader reader = read(new StateWriter());
        assertFalse(reader.has("none"));
        assertEquals(1, reader.getInt("none", 1));
        assertEquals(2, reader.getLong("none", 2));
        assertEquals(0.5, reader.getDouble("none", 0.5));
        assertTrue(reader.getBoolean("none", true));
        assertEquals("a", reader.getText("none", "a"));
        assertEquals(Side.LEFT, reader.getEnum("none", Side.LEFT));
        assertEquals(0, reader.getInts("none").length);
        assertEquals(0, reader.getDoubles("none").length);
        assertEquals(1, reader.getPart("none").getInt("none", 1));
        assertEquals(0, reader.getList("none").size());
        final double[] doubles =
        {
            7
        };
        reader.fill("none", doubles);
        assertEquals(7, doubles[0]);
    }

    /**
     * Test that a value that cannot be used is refused.
     */
    @Test
    void testRefused()
    {
        final StateWriter writer = new StateWriter();
        writer.put("side", "UP");
        writer.put("values", 1.5, 2);
        final StateReader reader = read(writer);
        assertThrows(IllegalArgumentException.class, () -> reader.getEnum("side", Side.LEFT));
        assertThrows(IllegalArgumentException.class, () -> reader.fill("values", new double[3]));
    }
}
