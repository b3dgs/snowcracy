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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.JsonArray;
import com.b3dgs.lionengine.JsonObject;
import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.JsonValue;

/**
 * Reads the state of the game a {@link StateWriter} wrote. A value the file does not have gives the one to take in its
 * place: a file of an older version of the game is read by a newer one. A value of another kind is refused, by
 * {@link com.b3dgs.lionengine.DefinitionException} or {@link IllegalArgumentException}.
 */
public final class StateReader
{
    /** What a missing part has. */
    private static final JsonObject NOTHING = new JsonReader().read("{}", "nothing").asObject();

    /** The part read. */
    private final JsonObject json;

    /**
     * Create a reader.
     * 
     * @param json The part to read.
     */
    public StateReader(JsonObject json)
    {
        super();
        this.json = json;
    }

    /**
     * Check if a value is there.
     * 
     * @param name The name of the value.
     * @return <code>true</code> if it is.
     */
    public boolean has(String name)
    {
        return json.has(name);
    }

    /**
     * Read a whole number.
     * 
     * @param name The name of the value.
     * @param missing The value when there is none.
     * @return The value.
     */
    public int getInt(String name, int missing)
    {
        return json.has(name) ? json.get(name).asInt() : missing;
    }

    /**
     * Read a long whole number.
     * 
     * @param name The name of the value.
     * @param missing The value when there is none.
     * @return The value.
     */
    public long getLong(String name, long missing)
    {
        return json.has(name) ? json.get(name).asLong() : missing;
    }

    /**
     * Read a number.
     * 
     * @param name The name of the value.
     * @param missing The value when there is none.
     * @return The value.
     */
    public double getDouble(String name, double missing)
    {
        return json.has(name) ? json.get(name).asDouble() : missing;
    }

    /**
     * Read a condition.
     * 
     * @param name The name of the value.
     * @param missing The value when there is none.
     * @return The value.
     */
    public boolean getBoolean(String name, boolean missing)
    {
        return json.has(name) ? json.get(name).asBoolean() : missing;
    }

    /**
     * Read a text.
     * 
     * @param name The name of the value.
     * @param missing The value when there is none.
     * @return The value.
     */
    public String getText(String name, String missing)
    {
        return json.has(name) ? json.get(name).asString() : missing;
    }

    /**
     * Read a constant.
     * 
     * @param <E> The type of the constant.
     * @param name The name of the value.
     * @param missing The value when there is none.
     * @return The value.
     * @throws IllegalArgumentException If there is no such constant.
     */
    public <E extends Enum<E>> E getEnum(String name, E missing)
    {
        return json.has(name) ? Enum.valueOf(missing.getDeclaringClass(), json.get(name).asString()) : missing;
    }

    /**
     * Read numbers.
     * 
     * @param name The name of the values.
     * @return The values, none when they are missing.
     */
    public double[] getDoubles(String name)
    {
        if (!json.has(name))
        {
            return new double[0];
        }
        final JsonArray array = json.get(name).asArray();
        final double[] values = new double[array.size()];
        for (int i = 0; i < values.length; i++)
        {
            values[i] = array.get(i).asDouble();
        }
        return values;
    }

    /**
     * Read numbers over the ones of an array, left as they are when there are none.
     * 
     * @param name The name of the values.
     * @param values Where to put them.
     * @throws IllegalArgumentException If their count is another one.
     */
    public void fill(String name, double[] values)
    {
        if (json.has(name))
        {
            final double[] read = getDoubles(name);
            checkCount(name, read.length, values.length);
            System.arraycopy(read, 0, values, 0, read.length);
        }
    }

    /**
     * Read whole numbers.
     * 
     * @param name The name of the values.
     * @return The values, none when they are missing.
     */
    public int[] getInts(String name)
    {
        if (!json.has(name))
        {
            return new int[0];
        }
        final JsonArray array = json.get(name).asArray();
        final int[] values = new int[array.size()];
        for (int i = 0; i < values.length; i++)
        {
            values[i] = array.get(i).asInt();
        }
        return values;
    }

    /**
     * Read whole numbers over the ones of an array, left as they are when there are none.
     * 
     * @param name The name of the values.
     * @param values Where to put them.
     * @throws IllegalArgumentException If their count is another one.
     */
    public void fill(String name, int[] values)
    {
        if (json.has(name))
        {
            final int[] read = getInts(name);
            checkCount(name, read.length, values.length);
            System.arraycopy(read, 0, values, 0, read.length);
        }
    }

    /**
     * Read a part with its own names.
     * 
     * @param name The name of the part.
     * @return The part, without any value when it is missing.
     */
    public StateReader getPart(String name)
    {
        return new StateReader(json.has(name) ? json.get(name).asObject() : NOTHING);
    }

    /**
     * Read a list of parts.
     * 
     * @param name The name of the list.
     * @return The parts, none when the list is missing.
     */
    public List<StateReader> getList(String name)
    {
        final List<StateReader> parts = new ArrayList<>();
        if (json.has(name))
        {
            final JsonArray array = json.get(name).asArray();
            for (int i = 0; i < array.size(); i++)
            {
                final JsonValue value = array.get(i);
                parts.add(new StateReader(value.asObject()));
            }
        }
        return parts;
    }

    /**
     * Check a count of values.
     * 
     * @param name The name of the values.
     * @param count Their count.
     * @param expected The count expected.
     * @throws IllegalArgumentException If it is another one.
     */
    private static void checkCount(String name, int count, int expected)
    {
        if (count != expected)
        {
            throw new IllegalArgumentException(name + ": " + count + " values instead of " + expected);
        }
    }
}
