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

import java.util.Locale;

/**
 * The mountains of the game: the ones chance makes, and the ones made by hand.
 */
public enum Area
{
    // CHECKSTYLE OFF: MagicNumber (the character of each mountain, named by the record it fills)

    /** Chance makes it from the settings of the player. */
    RANDOM(null, null),
    /** Low round summits in a forest, for families. */
    HILLS(new Profile(2100, 60, 0.75, 0.85, 0.05, Exposure.EAST), Reliefs.createHills()),
    /** A ring of high summits around a village by a lake. */
    BOWL(new Profile(3600, 95, 0.5, 0.2, 0.2, Exposure.NORTH), Reliefs.createBowl()),
    /** An old volcano alone in its plain, with runs on every side. */
    CONE(new Profile(2900, 80, 0.4, 0.45, 0.05, Exposure.WEST), Reliefs.createCone()),
    /** Rock needles on both sides of a deep valley, for good skiers. */
    NEEDLES(new Profile(3400, 125, 0.2, 0.35, 0.3, Exposure.NORTH), Reliefs.createNeedles()),
    /** Two sunny high plains over a wall. */
    BALCONY(new Profile(2800, 110, 0.35, 0.6, 0.8, Exposure.SOUTH), Reliefs.createBalcony());

    /** Its settings, <code>null</code> when the player gives them. */
    private final Profile profile;
    /** Its shape, <code>null</code> when chance makes it. */
    private final Relief relief;

    /**
     * Create the mountain.
     * 
     * @param profile Its settings, <code>null</code> when the player gives them.
     * @param relief Its shape, <code>null</code> when chance makes it.
     */
    Area(Profile profile, Relief relief)
    {
        this.profile = profile;
        this.relief = relief;
    }

    /**
     * Get the key of its name. Its description has the same one with <code>.help</code> after it.
     * 
     * @return The key.
     */
    public String getKey()
    {
        return "area." + name().toLowerCase(Locale.ENGLISH);
    }

    /**
     * Create the settings of this mountain.
     * 
     * @param seed The seed: what happens there, and the shape of a random mountain.
     * @return The settings, the average ones of a random mountain.
     */
    public MapSettings createSettings(long seed)
    {
        if (profile == null)
        {
            return MapSettings.of(seed);
        }
        return new MapSettings(seed,
                               profile.maxHeight,
                               profile.maxSlope,
                               profile.flatness,
                               profile.trees,
                               profile.access,
                               profile.exposure,
                               this);
    }

    /**
     * Get the shape.
     * 
     * @return The shape, <code>null</code> when chance makes it.
     */
    Relief getRelief()
    {
        return relief;
    }

    /**
     * The settings of a mountain made by hand.
     * 
     * @param maxHeight The altitude of its highest summit, in meters.
     * @param maxSlope The steepest slope of its main face, in percent.
     * @param flatness The amount of flat ground, from 0 to 1.
     * @param trees The amount of forest, from 0 to 1.
     * @param access The difficulty to reach the ski fields, from 0 to 1.
     * @param exposure The direction its main face looks at.
     */
    private record Profile(double maxHeight,
                           double maxSlope,
                           double flatness,
                           double trees,
                           double access,
                           Exposure exposure)
    {
        // Values only.
    }
}
