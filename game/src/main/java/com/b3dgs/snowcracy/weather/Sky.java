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
package com.b3dgs.snowcracy.weather;

/**
 * What the sky does during a day.
 */
public enum Sky
{
    /** The sun, and no cloud. */
    CLEAR,
    /** Clouds, and nothing falls. */
    CLOUDY,
    /** It snows, or rains where it is too warm. */
    WET,
    /** It snows or rains a lot, with a strong wind. */
    STORM;

    /**
     * Tell whether something falls.
     * 
     * @return <code>true</code> for snow or rain.
     */
    public boolean isWet()
    {
        return this == WET || this == STORM;
    }
}
