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
package com.b3dgs.snowcracy.terrain;

import com.b3dgs.lionengine.Checks;

/**
 * What the player chooses for a random ski area. The same settings always give the same area.
 * 
 * @param seed The seed.
 * @param maxHeight The altitude of its highest summit, in meters.
 * @param maxSlope The steepest slope of its main face, in percent. The walls under the summits may be steeper.
 * @param flatness The amount of flat ground, from 0 to 1: benches, plateaus and a wide valley floor.
 * @param trees The amount of forest, from 0 to 1.
 * @param liftAccess The difficulty to reach the ski fields, from 0 to 1: a steep wall grows above the valley.
 * @param exposure The direction its main face looks at, which also places the sun.
 */
public record MapSettings(long seed,
                          double maxHeight,
                          double maxSlope,
                          double flatness,
                          double trees,
                          double liftAccess,
                          Exposure exposure)
{
    /** The highest summit of an area by default, in meters. */
    private static final double MAX_HEIGHT = 2700;
    /** The steepest slope of an area by default, in percent. */
    private static final double MAX_SLOPE = 85;
    /** An average amount. */
    private static final double AVERAGE = 0.5;
    /** The access difficulty by default. */
    private static final double LIFT_ACCESS = 0.3;

    /**
     * Create the settings of an average area.
     * 
     * @param seed The seed.
     * @return The settings.
     */
    public static MapSettings of(long seed)
    {
        return new MapSettings(seed, MAX_HEIGHT, MAX_SLOPE, AVERAGE, AVERAGE, LIFT_ACCESS, Exposure.EAST);
    }

    /**
     * Create the settings.
     * 
     * @throws IllegalArgumentException If a height or a slope is not over 0, an amount is not from 0 to 1, or there is
     *             no exposure.
     */
    public MapSettings
    {
        Checks.positive(maxHeight, "Highest summit");
        Checks.positive(maxSlope, "Steepest slope");
        Checks.unit(flatness, "Flat ground");
        Checks.unit(trees, "Forest");
        Checks.unit(liftAccess, "Lift access difficulty");
        Checks.notNull(exposure, "Exposure");
    }
}
