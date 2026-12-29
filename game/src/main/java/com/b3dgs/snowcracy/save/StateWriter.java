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

import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.b3dgs.lionengine.JsonWriter;

/**
 * Writes the state of the game, one named value after the other, for a {@link StateReader}.
 */
public final class StateWriter
{
    /** The document. */
    private final JsonWriter json = JsonWriter.compact();

    /**
     * Create a writer.
     */
    public StateWriter()
    {
        super();
        json.beginObject();
    }

    /**
     * End the document.
     * 
     * @return Its content.
     */
    public byte[] end()
    {
        return json.endObject().toBytes();
    }

    /**
     * Write a whole number.
     * 
     * @param name The name of the value.
     * @param value The value.
     */
    public void put(String name, long value)
    {
        json.name(name).value(value);
    }

    /**
     * Write a number.
     * 
     * @param name The name of the value.
     * @param value The value.
     */
    public void put(String name, double value)
    {
        json.name(name).value(value);
    }

    /**
     * Write a condition.
     * 
     * @param name The name of the value.
     * @param value The value.
     */
    public void put(String name, boolean value)
    {
        json.name(name).value(value);
    }

    /**
     * Write a text.
     * 
     * @param name The name of the value.
     * @param value The value.
     */
    public void put(String name, String value)
    {
        json.name(name).value(value);
    }

    /**
     * Write a constant, by its name: the order of the constants can change.
     * 
     * @param name The name of the value.
     * @param value The value.
     */
    public void put(String name, Enum<?> value)
    {
        json.name(name).value(value.name());
    }

    /**
     * Write numbers.
     * 
     * @param name The name of the values.
     * @param values The values.
     */
    public void put(String name, double... values)
    {
        json.name(name).beginArray();
        for (final double value : values)
        {
            json.value(value);
        }
        json.endArray();
    }

    /**
     * Write whole numbers.
     * 
     * @param name The name of the values.
     * @param values The values.
     */
    public void put(String name, int... values)
    {
        json.name(name).beginArray();
        for (final int value : values)
        {
            json.value(value);
        }
        json.endArray();
    }

    /**
     * Write a part with its own names.
     * 
     * @param name The name of the part.
     * @param part Writes the part.
     */
    public void putPart(String name, Consumer<StateWriter> part)
    {
        json.name(name).beginObject();
        part.accept(this);
        json.endObject();
    }

    /**
     * Write a list of parts.
     * 
     * @param <T> The type of the elements.
     * @param name The name of the list.
     * @param elements The elements.
     * @param writer Writes an element.
     */
    public <T> void putList(String name, Iterable<T> elements, BiConsumer<? super T, StateWriter> writer)
    {
        json.name(name).beginArray();
        for (final T element : elements)
        {
            json.beginObject();
            writer.accept(element, this);
            json.endObject();
        }
        json.endArray();
    }
}
