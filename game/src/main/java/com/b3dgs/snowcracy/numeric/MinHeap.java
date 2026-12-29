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

import java.util.Arrays;

/**
 * Queue of whole numbers which gives first the one of the lowest key, without an object per element.
 */
public final class MinHeap
{
    /** Elements held before the first growth. */
    private static final int CAPACITY = 1024;

    /** The keys, each lower than those of its two children, or equal. */
    private float[] keys = new float[CAPACITY];
    /** The value of each key. */
    private int[] values = new int[CAPACITY];
    /** The number of elements. */
    private int size;

    /**
     * Create an empty queue.
     */
    public MinHeap()
    {
        super();
    }

    /**
     * Tell whether the queue is empty.
     * 
     * @return <code>true</code> without element.
     */
    public boolean isEmpty()
    {
        return size == 0;
    }

    /**
     * Remove every element.
     */
    public void clear()
    {
        size = 0;
    }

    /**
     * Add an element.
     * 
     * @param key The key.
     * @param value The value.
     */
    public void push(float key, int value)
    {
        if (size == keys.length)
        {
            keys = Arrays.copyOf(keys, size * 2);
            values = Arrays.copyOf(values, size * 2);
        }
        int place = size;
        size++;
        while (place > 0 && keys[(place - 1) / 2] > key)
        {
            move((place - 1) / 2, place);
            place = (place - 1) / 2;
        }
        keys[place] = key;
        values[place] = value;
    }

    /**
     * Remove the element of the lowest key. The queue must not be empty.
     * 
     * @return Its value.
     */
    public int pop()
    {
        final int first = values[0];
        size--;
        final float key = keys[size];
        final int value = values[size];
        int place = 0;
        int child = getLowestChild(place);
        while (child < size && keys[child] < key)
        {
            move(child, place);
            place = child;
            child = getLowestChild(place);
        }
        keys[place] = key;
        values[place] = value;
        return first;
    }

    /**
     * Get the child of the lowest key.
     * 
     * @param place The place of the parent.
     * @return The place of the child, the size or more without child.
     */
    private int getLowestChild(int place)
    {
        final int left = 2 * place + 1;
        return left + 1 < size && keys[left + 1] < keys[left] ? left + 1 : left;
    }

    /**
     * Copy an element to another place.
     * 
     * @param from The place read.
     * @param to The place written.
     */
    private void move(int from, int to)
    {
        keys[to] = keys[from];
        values[to] = values[from];
    }
}
