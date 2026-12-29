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
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.SnowLines;

/**
 * The snow on the ground, by bands of altitude and by exposure. It falls, settles under its weight, thaws faster in the
 * sun and in the rain, and freezes again.
 */
public final class Snowpack
{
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
    /** The depth from which the ground is white, in centimeters. */
    private static final double WHITE = 4;
    /** The altitude the depth of the snow at the lowest band is worth on the map, in meters for a centimeter. */
    private static final double REACH = 20;
    /** The farthest the end of the snow is out of the area, in meters. */
    private static final double FARTHEST = 800;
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
        hard = new int[count];
    }

    /**
     * Let a day pass.
     * 
     * @param weather The weather of the day.
     */
    public void update(Weather weather)
    {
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
        final double place = Maths.clamp((altitude - base) / BAND, 0, bands - 1.0);
        final int band = Math.min((int) place, bands - 2);
        final int cell = exposure.ordinal() * bands + band;
        return Maths.mix(depths[cell], depths[cell + 1], place - band);
    }

    /**
     * Get how the snow is to ski on.
     * 
     * @param altitude The altitude, in meters.
     * @param exposure The exposure.
     * @return The quality.
     */
    public SnowQuality getQuality(double altitude, Exposure exposure)
    {
        final int band = Maths.clamp((int) Math.round((altitude - base) / BAND), 0, bands - 1);
        final int cell = exposure.ordinal() * bands + band;
        final SnowQuality quality;
        if (depths[cell] < 1)
        {
            quality = SnowQuality.NONE;
        }
        else if (thawed[cell] >= HEAVY)
        {
            quality = SnowQuality.WET;
        }
        else if (fresh[cell] >= 2 * COVER)
        {
            quality = SnowQuality.POWDER;
        }
        else
        {
            quality = hard[cell] > 0 ? SnowQuality.ICY : SnowQuality.PACKED;
        }
        return quality;
    }

    /**
     * Get where the ground is white.
     * 
     * @return The altitudes over which the snow is seen.
     */
    public SnowLines getLines()
    {
        return new SnowLines(getLine(Exposure.NORTH),
                             getLine(Exposure.EAST),
                             getLine(Exposure.SOUTH),
                             getLine(Exposure.WEST));
    }

    /**
     * Get where the ground is white on an exposure.
     * 
     * @param exposure The exposure.
     * @return The altitude, in meters, out of the area when it is white or bare everywhere.
     */
    private double getLine(Exposure exposure)
    {
        final int first = exposure.ordinal() * bands;
        int band = bands - 1;
        while (band >= 0 && depths[first + band] >= WHITE)
        {
            band--;
        }
        final double line;
        if (band < 0)
        {
            line = base - Math.min(FARTHEST, (depths[first] - WHITE) * REACH);
        }
        else if (band == bands - 1)
        {
            line = base + band * BAND + FARTHEST * (1 - depths[first + band] / WHITE);
        }
        else
        {
            final double under = depths[first + band];
            line = base + (band + (WHITE - under) / (depths[first + band + 1] - under)) * BAND;
        }
        return line;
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
        final double temperature = weather.getTemperature(altitude);
        // Under clouds, all the sides thaw alike.
        final double sun = weather.sky() == Sky.CLEAR ? getSun(exposure) : 1;
        final double warm = (Math.max(0, temperature + AFTERNOON * sun) + Math.max(0, temperature)) / 2 * THAW;
        final double thaw = Math.min(water[cell] + snow, warm * sun + WASH * (fallen - snow));
        final double before = water[cell];
        final double settled = depths[cell] + SETTLING * (before * OLD - depths[cell]);
        water[cell] = before + snow - thaw;
        final double deep = settled + snow * FLUFFY;
        depths[cell] = before + snow > 0 ? deep * water[cell] / (before + snow) : 0;
        fresh[cell] = Math.min(depths[cell], FRESHNESS * fresh[cell] + snow * FLUFFY);
        thawed[cell] = thaw;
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
