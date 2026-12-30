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
package com.b3dgs.snowcracy.townlife;

/**
 * How somebody looks: the rows of the pictures of the people.
 */
public enum Look
{
    // CHECKSTYLE OFF: MagicNumber (the rows of the picture, in the order of its script)
    /** Walkers in winter clothes. */
    WINTER(0, 8),
    /** Children. */
    CHILD(8, 3),
    /** Skiers with their skis on the shoulder, and a snowboarder. */
    SKIER(11, 5),
    /** A ski instructor. */
    INSTRUCTOR(16, 1),
    /** A snowboarder. */
    BOARDER(17, 1),
    /** Walkers under an umbrella. */
    UMBRELLA(18, 2),
    /** Walkers in summer clothes. */
    SUMMER(20, 2),
    /** A hiker. */
    HIKER(22, 1),
    /** A dog. */
    DOG(23, 1),
    /** A child on a sledge. */
    SLEDGE(24, 1),
    /** Ice skaters. */
    SKATER(25, 4),
    /** People who stand. */
    STANDING(29, 2),
    /** People who sit. */
    SEATED(31, 2);
    // CHECKSTYLE ON: MagicNumber

    /** The number of rows. */
    public static final int ROWS = 33;

    /** The first row. */
    private final int first;
    /** The number of rows. */
    private final int count;

    /**
     * Create the look.
     * 
     * @param first The first row.
     * @param count The number of rows.
     */
    Look(int first, int count)
    {
        this.first = first;
        this.count = count;
    }

    /**
     * Get the row of somebody.
     * 
     * @param chance A number of its own, 0 or more.
     * @return The row.
     */
    public int getRow(int chance)
    {
        return first + chance % count;
    }
}
