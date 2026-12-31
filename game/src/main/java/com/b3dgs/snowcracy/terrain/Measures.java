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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The altitudes of an area.
 * 
 * @param rise The height of the highest summit over the valley, in meters.
 * @param base The altitude of the lowest ground, in meters.
 * @param treeLine The altitude where the forest ends, in meters.
 * @param ranges The height of the ranges behind, 1 for the usual one.
 */
record Measures(double rise, double base, double treeLine, double ranges)
{
    // CHECKSTYLE OFF: MagicNumber (weights that shape the mountain, each read once beside what it shapes)

    /**
     * Create the generator of an area.
     * 
     * @param settings The settings of the area.
     * @return The generator, which gives the altitudes first, then the massif.
     */
    static RandomSource createRandom(MapSettings settings)
    {
        return new RandomSource(settings.getGroundSeed() * 7919 + 13);
    }

    /**
     * Draw the altitudes of an area.
     * 
     * @param settings The settings of the area.
     * @param random The generator of the area.
     * @return The altitudes.
     */
    static Measures draw(MapSettings settings, RandomSource random)
    {
        final double drawn = Math.min(1000 + 400 * random.nextDouble(), 0.58 * settings.maxHeight());
        final Relief relief = settings.area().getRelief();
        final double rise = relief == null ? drawn : relief.rise();
        final double base = settings.maxHeight() - rise;
        final double more = 120 * (random.nextDouble() - 0.5);
        final double ranges = relief == null ? 1 : relief.ranges();
        return new Measures(rise, base, Maths.mix(base + rise * 0.37, 2000, 0.3) + more, ranges);
    }
}
