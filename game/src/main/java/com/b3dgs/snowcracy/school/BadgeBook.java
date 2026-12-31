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
package com.b3dgs.snowcracy.school;

import java.util.Arrays;

import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * The badges the school gave: those of the winter one by one, and all of them.
 */
public final class BadgeBook
{
    /** The name in a saved game of: winter. */
    private static final String WINTER_KEY = "winter";
    /** The name in a saved game of: total. */
    private static final String TOTAL_KEY = "total";
    /** The ages. */
    private static final int AGES = Age.values().length;
    /** On skis, or on a snowboard. */
    private static final int GEARS = 2;

    /** The badges of the winter. */
    private final int[] winter = new int[Course.values().length * AGES * GEARS];
    /** The badges since the start of the game. */
    private int total;

    /**
     * Create an empty book.
     */
    public BadgeBook()
    {
        super();
    }

    /**
     * Get the place of a badge.
     * 
     * @param course The course.
     * @param age Who learns.
     * @param board Whether on a snowboard.
     * @return The place.
     */
    private static int getIndex(Course course, Age age, boolean board)
    {
        return (course.ordinal() * AGES + age.ordinal()) * GEARS + (board ? 1 : 0);
    }

    /**
     * Give badges.
     * 
     * @param course The course that ends.
     * @param age Who learnt.
     * @param board Whether on a snowboard.
     * @param people Their number.
     */
    public void add(Course course, Age age, boolean board, int people)
    {
        winter[getIndex(course, age, board)] += people;
        total += people;
    }

    /**
     * Start another winter.
     */
    public void start()
    {
        Arrays.fill(winter, 0);
    }

    /**
     * Get how many earned a badge this winter.
     * 
     * @param course The course.
     * @param age Who learnt.
     * @param board Whether on a snowboard.
     * @return Their number.
     */
    public int get(Course course, Age age, boolean board)
    {
        return winter[getIndex(course, age, board)];
    }

    /**
     * Get the badges of this winter.
     * 
     * @return Their number.
     */
    public int count()
    {
        return Arrays.stream(winter).sum();
    }

    /**
     * Get the badges since the start of the game.
     * 
     * @return Their number.
     */
    public int getTotal()
    {
        return total;
    }

    /**
     * Write the book for a saved game.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        file.put(WINTER_KEY, winter);
        file.put(TOTAL_KEY, total);
    }

    /**
     * Read the book again from a saved game.
     * 
     * @param file What was written.
     * @throws IllegalArgumentException If it does not fit.
     */
    public void read(StateReader file)
    {
        start();
        if (file.has(WINTER_KEY))
        {
            file.fill(WINTER_KEY, winter);
        }
        total = file.getInt(TOTAL_KEY, 0);
    }
}
