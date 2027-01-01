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
package com.b3dgs.snowcracy.operation;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * How much a run needs the groomers.
 */
public enum Need
{
    /** Smooth snow. */
    LOW("need.low"),
    /** Some bumps and tracks. */
    MODERATE("need.moderate"),
    /** Rough snow. */
    HIGH("need.high"),
    /** Heavy or broken snow everywhere. */
    URGENT("need.urgent");

    /** The key of its text. */
    private final String key;

    /**
     * Create the level.
     * 
     * @param key The key of its text.
     */
    Need(String key)
    {
        this.key = key;
    }

    /**
     * Get the level of a need.
     * 
     * @param need The need, from 0 to 1.
     * @return The level: each one is a quarter.
     */
    public static Need of(double need)
    {
        final Need[] levels = values();
        return levels[Maths.clamp((int) (need * levels.length), 0, levels.length - 1)];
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
}
