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
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * What the player chooses for a ski area. The same settings always give the same area.
 * 
 * @param seed The seed.
 * @param maxHeight The altitude of its highest summit, in meters.
 * @param maxSlope The steepest slope of its main face, in percent. The walls under the summits may be steeper.
 * @param flatness The amount of flat ground, from 0 to 1: benches, plateaus and a wide valley floor.
 * @param trees The amount of forest, from 0 to 1.
 * @param liftAccess The difficulty to reach the ski fields, from 0 to 1: a steep wall grows above the valley.
 * @param exposure The direction its main face looks at, which also places the sun.
 * @param area Whether chance shapes it, or which one made by hand it is.
 */
public record MapSettings(long seed,
                          double maxHeight,
                          double maxSlope,
                          double flatness,
                          double trees,
                          double liftAccess,
                          Exposure exposure,
                          Area area)
{
    /** The name in a saved game of: seed. */
    private static final String SEED_KEY = "seed";
    /** The name in a saved game of: max height. */
    private static final String MAX_HEIGHT_KEY = "maxHeight";
    /** The name in a saved game of: max slope. */
    private static final String MAX_SLOPE_KEY = "maxSlope";
    /** The name in a saved game of: flatness. */
    private static final String FLATNESS_KEY = "flatness";
    /** The name in a saved game of: trees. */
    private static final String TREES_KEY = "trees";
    /** The name in a saved game of: lift access. */
    private static final String LIFT_ACCESS_KEY = "liftAccess";
    /** The name in a saved game of: exposure. */
    private static final String EXPOSURE_KEY = "exposure";
    /** The name in a saved game of: area. */
    private static final String AREA_KEY = "area";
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
        return new MapSettings(seed, MAX_HEIGHT, MAX_SLOPE, AVERAGE, AVERAGE, LIFT_ACCESS, Exposure.EAST, Area.RANDOM);
    }

    /**
     * Create the settings of a random area.
     * 
     * @param seed The seed.
     * @param maxHeight The altitude of its highest summit, in meters.
     * @param maxSlope The steepest slope of its main face, in percent.
     * @param flatness The amount of flat ground, from 0 to 1.
     * @param trees The amount of forest, from 0 to 1.
     * @param liftAccess The difficulty to reach the ski fields, from 0 to 1.
     * @param exposure The direction its main face looks at.
     */
    public MapSettings(long seed,
                       double maxHeight,
                       double maxSlope,
                       double flatness,
                       double trees,
                       double liftAccess,
                       Exposure exposure)
    {
        this(seed, maxHeight, maxSlope, flatness, trees, liftAccess, exposure, Area.RANDOM);
    }

    /**
     * Get the seed of the ground, of the ready-made resort and of the town.
     * 
     * @return The seed: of a mountain made by hand, always the same one.
     */
    public long getGroundSeed()
    {
        final Relief relief = area.getRelief();
        return relief == null ? seed : relief.seed();
    }

    /**
     * Read settings from a saved game.
     * 
     * @param file What was written.
     * @return The settings, the average ones for what is missing.
     * @throws IllegalArgumentException If one is not valid.
     */
    public static MapSettings read(StateReader file)
    {
        final MapSettings average = of(file.getLong(SEED_KEY, 0));
        return new MapSettings(average.seed,
                               file.getDouble(MAX_HEIGHT_KEY, average.maxHeight),
                               file.getDouble(MAX_SLOPE_KEY, average.maxSlope),
                               file.getDouble(FLATNESS_KEY, average.flatness),
                               file.getDouble(TREES_KEY, average.trees),
                               file.getDouble(LIFT_ACCESS_KEY, average.liftAccess),
                               file.getEnum(EXPOSURE_KEY, average.exposure),
                               file.getEnum(AREA_KEY, Area.RANDOM));
    }

    /**
     * Create the settings.
     * 
     * @throws IllegalArgumentException If a height or a slope is not over 0, an amount is not from 0 to 1, or there is
     *             no exposure or no area.
     */
    public MapSettings
    {
        Checks.positive(maxHeight, "Highest summit");
        Checks.positive(maxSlope, "Steepest slope");
        Checks.unit(flatness, "Flat ground");
        Checks.unit(trees, "Forest");
        Checks.unit(liftAccess, "Lift access difficulty");
        Checks.notNull(exposure, "Exposure");
        Checks.notNull(area, "Area");
    }

    /**
     * Write the settings for a saved game.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        file.put(SEED_KEY, seed);
        file.put(MAX_HEIGHT_KEY, maxHeight);
        file.put(MAX_SLOPE_KEY, maxSlope);
        file.put(FLATNESS_KEY, flatness);
        file.put(TREES_KEY, trees);
        file.put(LIFT_ACCESS_KEY, liftAccess);
        file.put(EXPOSURE_KEY, exposure);
        if (area != Area.RANDOM)
        {
            file.put(AREA_KEY, area);
        }
    }
}
