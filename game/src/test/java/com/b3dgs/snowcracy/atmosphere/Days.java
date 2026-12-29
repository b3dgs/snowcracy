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
package com.b3dgs.snowcracy.atmosphere;

import com.b3dgs.snowcracy.weather.Sky;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * Days of weather for the tests.
 */
final class Days
{
    /** The degrees lost for each kilometer up. */
    private static final double LAPSE = 6;
    /** The share of water gained for each kilometer up. */
    private static final double GAIN = 0.35;

    /**
     * Create a day.
     * 
     * @param sky What the sky does.
     * @param sea The temperature at the level of the sea, in degrees Celsius.
     * @param water What falls, in millimeters.
     * @param gusts The gusts, in kilometers per hour.
     * @return The weather.
     */
    static Weather create(Sky sky, double sea, double water, double gusts)
    {
        return new Weather(sky, sea, LAPSE, water, GAIN, gusts);
    }

    /**
     * Private constructor.
     */
    private Days()
    {
        throw new UnsupportedOperationException();
    }
}
