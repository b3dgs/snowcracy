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

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.SnowDepths;

/**
 * The snow on the ground, by bands of altitude and by exposure. It falls, settles under its weight, thaws faster in the
 * sun and in the rain, and freezes again.
 */
public final class Snowpack
{
    /** The name in a saved game of: water. */
    private static final String WATER_KEY = "water";
    /** The name in a saved game of: depths. */
    private static final String DEPTHS_KEY = "depths";
    /** The name in a saved game of: fresh. */
    private static final String FRESH_KEY = "fresh";
    /** The name in a saved game of: thawed. */
    private static final String THAWED_KEY = "thawed";
    /** The name in a saved game of: heat. */
    private static final String HEAT_KEY = "heat";
    /** The name in a saved game of: boughs. */
    private static final String BOUGHS_KEY = "boughs";
    /** The name in a saved game of: hard. */
    private static final String HARD_KEY = "hard";
    /** The snow that makes the ground white, in centimeters. */
    private static final double WHITE = 5;
    /** The height of a band, in meters. */
    private static final double BAND = 50;
    /** The exposures. */
    private static final Exposure[] EXPOSURES = Exposure.values();
    /** The centimeters of fresh snow for a millimeter of water. */
    private static final double FLUFFY = 1.1;
    /** The centimeters of old snow for a millimeter of water. */
    private static final double OLD = 0.28;
    /** The share of the way from fresh to old snow made in a day. */
    private static final double SETTLING = 0.12;
    /** The millimeters of water that thaw in a day for each degree. */
    private static final double THAW = 3.2;
    /** How much warmer than the mean of the day the afternoon is, in degrees. */
    private static final double AFTERNOON = 3;
    /** The fresh snow that makes the trees all white, in centimeters. */
    private static final double LOAD = 18;
    /** The share of the snow on the trees still there a day later. */
    private static final double HOLDING = 0.6;
    /** The snow that stays on the trees as long as it is cold and calm. */
    private static final double REST = 0.25;
    /** The share of the snow on the trees that a warm day takes away for each degree. */
    private static final double DRIPPING = 0.2;
    /** The gusts that take all the snow off the trees, in kilometers per hour. */
    private static final double GALE = 70;
    /** The thaw that makes the snow heavy, then hard, in millimeters of water. */
    private static final double HEAVY = 4;
    /** The fresh snow that covers a hard one, in centimeters. */
    private static final double COVER = 6;
    /** The days a hard snow stays without fresh snow: the works of each night break it. */
    private static final int HARD_DAYS = 4;
    /** The share of the snow of the last days that is still fresh a day later. */
    private static final double FRESHNESS = 0.45;
    /** The snow that a millimeter of rain takes away, in millimeters of water. */
    private static final double WASH = 0.1;
    /** How much the sun thaws the snow that looks at the north. */
    private static final double SUN_NORTH = 0.6;
    /** How much the sun thaws the snow that looks at the east. */
    private static final double SUN_EAST = 0.95;
    /** How much the sun thaws the snow that looks at the south. */
    private static final double SUN_SOUTH = 1.45;
    /** How much the sun thaws the snow that looks at the west. */
    private static final double SUN_WEST = 1.1;

    /** The altitude of the lowest band, in meters. */
    private final double base;
    /** The number of bands. */
    private final int bands;
    /** The water of the snow, in millimeters, by exposure then by band. */
    private final double[] water;
    /** The depth of the snow, in centimeters. */
    private final double[] depths;
    /** The snow of the last days, in centimeters. */
    private final double[] fresh;
    /** What thawed in the day, in millimeters of water. */
    private final double[] thawed;
    /** What the last day could still thaw once the snow was gone, in millimeters of water. */
    private final double[] heat;
    /** The snow on the trees, from 0 to 1, by band. */
    private final double[] boughs;
    /** The days the snow stays hard. */
    private final int[] hard;

    /**
     * Create the ground without snow.
     * 
     * @param base The altitude of the lowest ground, in meters.
     * @param top The altitude of the highest ground, in meters.
     */
    public Snowpack(double base, double top)
    {
        super();
        this.base = base;
        bands = 2 + (int) Math.ceil((top - base) / BAND);
        final int count = bands * EXPOSURES.length;
        water = new double[count];
        depths = new double[count];
        fresh = new double[count];
        thawed = new double[count];
        heat = new double[count];
        boughs = new double[bands];
        hard = new int[count];
    }

    /**
     * Let a day pass.
     * 
     * @param weather The weather of the day.
     */
    public void update(Weather weather)
    {
        for (int band = 0; band < bands; band++)
        {
            updateTrees(weather, band, base + band * BAND);
        }
        for (final Exposure exposure : EXPOSURES)
        {
            for (int band = 0; band < bands; band++)
            {
                update(weather, exposure, exposure.ordinal() * bands + band, base + band * BAND);
            }
        }
    }

    /**
     * Get the depth of the snow.
     * 
     * @param altitude The altitude, in meters.
     * @param exposure The exposure.
     * @return The depth, in centimeters.
     */
    public double getDepth(double altitude, Exposure exposure)
    {
        return read(depths, altitude, exposure);
    }

    /**
     * Get the altitude from which the ground is white.
     * 
     * @param exposure The direction the slope looks at.
     * @return The altitude, in meters, infinite without snow.
     */
    public double getLine(Exposure exposure)
    {
        for (int band = 0; band < bands; band++)
        {
            if (depths[exposure.ordinal() * bands + band] >= WHITE)
            {
                return base + band * BAND;
            }
        }
        return Double.POSITIVE_INFINITY;
    }

    /**
     * Get what the last day could still thaw once the snow that fell was gone.
     * 
     * @param altitude The altitude, in meters.
     * @param exposure The exposure.
     * @return The snow, in millimeters of water.
     */
    public double getHeat(double altitude, Exposure exposure)
    {
        return read(heat, altitude, exposure);
    }

    /**
     * Get the snow of the last days, each one counting for less than the next.
     * 
     * @param altitude The altitude, in meters.
     * @param exposure The exposure.
     * @return The snow, in centimeters.
     */
    public double getFresh(double altitude, Exposure exposure)
    {
        return read(fresh, altitude, exposure);
    }

    /**
     * Get the snow that falls in a day.
     * 
     * @param weather The weather of the day.
     * @param altitude The altitude, in meters.
     * @return The snow, in centimeters.
     */
    public static double getFall(Weather weather, double altitude)
    {
        return weather.getWater(altitude) * weather.getSnowShare(altitude) * FLUFFY;
    }

    /**
     * Get what the air and the sun can thaw in a day.
     * 
     * @param weather The weather of the day.
     * @param altitude The altitude, in meters.
     * @param exposure The exposure.
     * @return The snow, in millimeters of water.
     */
    public static double getThaw(Weather weather, double altitude, Exposure exposure)
    {
        final double temperature = weather.getTemperature(altitude);
        // Under clouds, all the sides thaw alike.
        final double sun = weather.sky() == Sky.CLEAR ? getSun(exposure) : 1;
        final double warm = (Math.max(0, temperature + AFTERNOON * sun) + Math.max(0, temperature)) / 2 * THAW;
        return warm * sun;
    }

    /**
     * Read a value between two altitudes.
     * 
     * @param values The values.
     * @param altitude The altitude, in meters.
     * @param exposure The exposure.
     * @return The value.
     */
    private double read(double[] values, double altitude, Exposure exposure)
    {
        final double place = Maths.clamp((altitude - base) / BAND, 0, bands - 1.0);
        final int band = Math.min((int) place, bands - 2);
        final int cell = exposure.ordinal() * bands + band;
        return Maths.mix(values[cell], values[cell + 1], place - band);
    }

    /**
     * Get the count of cells: a cell is a band of altitude on an exposure.
     * 
     * @return The count.
     */
    int getCells()
    {
        return depths.length;
    }

    /**
     * Get the cell of a place.
     * 
     * @param altitude The altitude, in meters.
     * @param exposure The exposure.
     * @return Its index.
     */
    int getCell(double altitude, Exposure exposure)
    {
        return exposure.ordinal() * bands + getBand(altitude);
    }

    /**
     * Get the altitude of the cell of a place.
     * 
     * @param altitude The altitude, in meters.
     * @return The altitude of the nearest band, in meters.
     */
    double getAltitude(double altitude)
    {
        return base + getBand(altitude) * BAND;
    }

    /**
     * Get the band of a place.
     * 
     * @param altitude The altitude, in meters.
     * @return The index of the nearest band.
     */
    private int getBand(double altitude)
    {
        return Maths.clamp((int) Math.round((altitude - base) / BAND), 0, bands - 1);
    }

    /**
     * Tell whether a cell has no snow.
     * 
     * @param cell The index of the cell.
     * @return <code>true</code> if it has none.
     */
    boolean isBare(int cell)
    {
        return depths[cell] < 1;
    }

    /**
     * Tell whether a cell has enough fresh snow to be powder.
     * 
     * @param cell The index of the cell.
     * @return <code>true</code> if it has.
     */
    boolean isPowder(int cell)
    {
        return fresh[cell] >= 2 * COVER;
    }

    /**
     * Tell whether a cell has enough fresh snow to hide a hard one.
     * 
     * @param cell The index of the cell.
     * @return <code>true</code> if it has.
     */
    boolean isCovered(int cell)
    {
        return fresh[cell] >= COVER;
    }

    /**
     * Tell whether a cell thawed in the last days, and was not covered nor broken since.
     * 
     * @param cell The index of the cell.
     * @return <code>true</code> if the frost makes it icy.
     */
    boolean isCrusted(int cell)
    {
        return hard[cell] > 0;
    }

    /**
     * Tell whether a cell thawed the day before.
     * 
     * @param cell The index of the cell.
     * @return <code>true</code> if it is wet as long as it does not freeze.
     */
    boolean isSoaked(int cell)
    {
        return thawed[cell] >= HEAVY;
    }

    /**
     * Write the snow for a saved game.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        file.put(WATER_KEY, water);
        file.put(DEPTHS_KEY, depths);
        file.put(FRESH_KEY, fresh);
        file.put(THAWED_KEY, thawed);
        file.put(HEAT_KEY, heat);
        file.put(BOUGHS_KEY, boughs);
        file.put(HARD_KEY, hard);
    }

    /**
     * Read the snow again from a saved game.
     * 
     * @param file What was written.
     * @throws IllegalArgumentException If it does not fit.
     */
    public void read(StateReader file)
    {
        file.fill(WATER_KEY, water);
        file.fill(DEPTHS_KEY, depths);
        file.fill(FRESH_KEY, fresh);
        file.fill(THAWED_KEY, thawed);
        file.fill(HEAT_KEY, heat);
        file.fill(BOUGHS_KEY, boughs);
        file.fill(HARD_KEY, hard);
    }

    /**
     * Get the snow as the map shows it.
     * 
     * @return The depths and the snow on the trees.
     */
    public SnowDepths getDepths()
    {
        return new SnowDepths(base, BAND, depths, boughs);
    }

    /**
     * Let a day pass on the trees: the wind and the first warm hours take away what fell on them.
     * 
     * @param weather The weather of the day.
     * @param band The index of the band.
     * @param altitude Its altitude, in meters.
     */
    private void updateTrees(Weather weather, int band, double altitude)
    {
        final double warm = Math.max(0, weather.getTemperature(altitude) + AFTERNOON);
        final double before = boughs[band];
        final double kept = weather.getGusts(altitude) > GALE ? 0 : Maths.clamp(REST, before * HOLDING, before);
        final double fallen = getFall(weather, altitude);
        boughs[band] = Math.min(1, (kept + fallen / LOAD) * Math.max(0, 1 - warm * DRIPPING));
    }

    /**
     * Let a day pass on a cell.
     * 
     * @param weather The weather of the day.
     * @param exposure Its exposure.
     * @param cell Its index.
     * @param altitude Its altitude, in meters.
     */
    private void update(Weather weather, Exposure exposure, int cell, double altitude)
    {
        final double fallen = weather.getWater(altitude);
        final double snow = fallen * weather.getSnowShare(altitude);
        final double strength = getThaw(weather, altitude, exposure) + WASH * (fallen - snow);
        final double thaw = Math.min(water[cell] + snow, strength);
        final double before = water[cell];
        final double settled = depths[cell] + SETTLING * (before * OLD - depths[cell]);
        water[cell] = before + snow - thaw;
        final double deep = settled + snow * FLUFFY;
        depths[cell] = before + snow > 0 ? deep * water[cell] / (before + snow) : 0;
        fresh[cell] = Math.min(depths[cell], FRESHNESS * fresh[cell] + snow * FLUFFY);
        thawed[cell] = thaw;
        heat[cell] = strength - thaw;
        if (snow * FLUFFY >= COVER)
        {
            hard[cell] = 0;
        }
        else if (thaw >= HEAVY)
        {
            hard[cell] = HARD_DAYS;
        }
        else if (hard[cell] > 0)
        {
            hard[cell]--;
        }
    }

    /**
     * Get how much the sun thaws the snow of an exposure.
     * 
     * @param exposure The exposure.
     * @return What the thaw is multiplied by.
     */
    private static double getSun(Exposure exposure)
    {
        return switch (exposure)
        {
            case NORTH -> SUN_NORTH;
            case EAST -> SUN_EAST;
            case SOUTH -> SUN_SOUTH;
            case WEST -> SUN_WEST;
        };
    }
}
