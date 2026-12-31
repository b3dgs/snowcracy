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
import com.b3dgs.snowcracy.numeric.Noise;

/**
 * The shape of an area before its erosion: enough for a small picture of it, in a fraction of the time.
 */
public final class Preview
{
    /** Half the width of the village, in sides of the area. */
    private static final double VILLAGE_WIDTH = 0.07;
    /** Half its depth, in sides of the area. */
    private static final double VILLAGE_DEPTH = 0.02;

    /** The settings of the area. */
    private final MapSettings settings;
    /** Its altitudes. */
    private final Measures measures;
    /** Its noise. */
    private final Noise noise;
    /** Its shape. */
    private final Massif massif;
    /** The sun. */
    private final Sun sun;

    /**
     * Create the shape of an area.
     * 
     * @param settings The settings of the area.
     */
    public Preview(MapSettings settings)
    {
        super();
        this.settings = settings;
        final RandomSource random = Measures.createRandom(settings);
        measures = Measures.draw(settings, random);
        noise = Terrain.createNoise(settings);
        massif = new Massif(settings, noise, random, measures.rise(), null, null);
        sun = Sun.of(settings.exposure(), 1);
    }

    /**
     * Get the settings.
     * 
     * @return The settings of the area.
     */
    public MapSettings getSettings()
    {
        return settings;
    }

    /**
     * Get the noise.
     * 
     * @return The noise of the area.
     */
    public Noise getNoise()
    {
        return noise;
    }

    /**
     * Get the direction of the sun.
     * 
     * @return The sun.
     */
    public Sun getSun()
    {
        return sun;
    }

    /**
     * Get the height of a place.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return The height over the lowest ground, in meters.
     */
    public double getHeight(double u, double v)
    {
        return massif.getHeight(u, v);
    }

    /**
     * Get the height where the forest ends.
     * 
     * @return The height over the lowest ground, in meters.
     */
    public double getTreeLine()
    {
        return measures.treeLine() - measures.base();
    }

    /**
     * Get the height of the ranges behind.
     * 
     * @return The height over the lowest ground, in meters.
     */
    public double getRanges()
    {
        return measures.rise() * measures.ranges();
    }

    /**
     * Tell whether a place is on a lake that was made by hand: the others are found only on the real ground.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return <code>true</code> on a lake.
     */
    public boolean isLake(double u, double v)
    {
        final Relief relief = settings.area().getRelief();
        return relief != null && relief.lakes().stream().anyMatch(lake -> lake.getDistance(u, v) < 1);
    }

    /**
     * Get the distance of a place from the village.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @return The distance, 1 where the houses end.
     */
    public double getVillage(double u, double v)
    {
        return new Oval(massif.getVillageU(), massif.getVillageV(), VILLAGE_WIDTH, VILLAGE_DEPTH).getDistance(u, v);
    }
}
