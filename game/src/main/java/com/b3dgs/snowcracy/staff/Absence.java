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
package com.b3dgs.snowcracy.staff;

/**
 * Why somebody does not work today.
 */
public enum Absence
{
    /** Ill. */
    SICK("absence.sick", 0.5),
    /** Something to do for the family. */
    FAMILY("absence.family", 0.2),
    /** Any other reason, which stays private. */
    PERSONAL("absence.personal", 0.2),
    /** Hurt, away for longer. */
    INJURED("absence.injured", 0.1);

    /** The key of its text. */
    private final String key;
    /** The part of the days off with this reason. */
    private final double share;

    /**
     * Create the reason.
     * 
     * @param key The key of its text.
     * @param share The part of the days off with this reason.
     */
    Absence(String key, double share)
    {
        this.key = key;
        this.share = share;
    }

    /**
     * Get the key of its text.
     * 
     * @return The key.
     */
    public String getKey()
    {
        return key;
    }

    /**
     * Draw a reason.
     * 
     * @param drawn A number from 0 to 1.
     * @return The reason.
     */
    static Absence draw(double drawn)
    {
        double left = drawn;
        for (final Absence absence : values())
        {
            left -= absence.share;
            if (left < 0)
            {
                return absence;
            }
        }
        return INJURED;
    }
}
