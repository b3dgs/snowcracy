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

import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.terrain.Exposure;

/**
 * How the snow is to ski on through a day of the game, hour by hour. The frost of the night makes it hard, or icy where
 * it had thawed. The skiers and the sun loosen it, then the sun and the mild air make it soft and heavy: on the east
 * first, on the south after noon, on the west later, and rarely on the north. It is found again from the snow and the
 * weather, so nothing of it is saved.
 */
public final class SnowDay
{
    /** The first hour told, when the lifts open. */
    public static final int FIRST = DayHours.OPENING;
    /** The hours told, until the lifts open again. */
    private static final int COUNT = DayHours.HOURS;
    /** The hour the count of the warmth starts, before the sun. */
    private static final int DAWN = 6;
    /** The middle of an hour. */
    private static final double HALF = 0.5;
    /** The hour the air is the warmest. */
    private static final double WARMEST = 15;
    /** How much warmer or colder than its mean the air gets under any sky, in degrees. */
    private static final double SWING = 2;
    /** How much more it does under a clear sky, in degrees. */
    private static final double CLEAR_SWING = 2;
    /** How much the snow in the shade gets colder than the air under a clear sky, in degrees. */
    private static final double COOLING = 3;
    /** The light from which the snow is no longer in the shade. */
    private static final double SHADE = 0.25;
    /** How much warmer the snow that faces the sun is, in degrees. */
    private static final double SUN = 10;
    /** The hardest frost that counts, in degrees under 0. */
    private static final double FROST = 12;
    /** The warmth that each degree of frost takes before the snow can thaw, in degrees by hour. */
    private static final double COLD = 0.8;
    /** The hours of skiing that loosen the snow for each degree of frost. */
    private static final double HARDENING = 0.2;
    /** The same where the snow had thawed before. */
    private static final double CRUST = 0.6;
    /** The hours of skiing left from which a snow that had thawed is icy, not only hard. */
    private static final double ICE = 2.4;
    /** The hours of skiing that an hour of full sun is worth. */
    private static final double LOOSENING = 3;
    /** The warmth that makes the snow soft, in degrees by hour. */
    private static final double SOFT = 7;
    /** The warmth that makes it wet. */
    private static final double WET = 18;
    /** The warmth an hour gets for each millimeter of rain of the day. */
    private static final double RAIN = 0.2;

    /** The snow at the start of the day. */
    private final Snowpack snowpack;
    /** The weather of the day. */
    private final Weather weather;
    /** The hour the lifts close. */
    private final int closing;
    /** The light of each hour from the dawn, by exposure. */
    private final double[][] lights = new double[Exposure.values().length][FIRST + COUNT - DAWN];
    /** The snow of each hour, by cell of the snow, <code>null</code> until it is asked. */
    private final SnowQuality[][] cells;

    /**
     * Create the day.
     * 
     * @param snowpack The snow at its start.
     * @param weather Its weather.
     * @param date Its date.
     * @param closing The hour the lifts close.
     */
    public SnowDay(Snowpack snowpack, Weather weather, GameDate date, double closing)
    {
        super();
        this.snowpack = snowpack;
        this.weather = weather;
        this.closing = (int) Math.ceil(closing);
        cells = new SnowQuality[snowpack.getCells()][];
        for (final Exposure exposure : Exposure.values())
        {
            final double[] light = lights[exposure.ordinal()];
            for (int i = 0; i < light.length; i++)
            {
                light[i] = Sunshine.getLight(date, DAWN + i + HALF, exposure);
            }
        }
    }

    /**
     * Get the weather.
     * 
     * @return The weather of the day.
     */
    public Weather getWeather()
    {
        return weather;
    }

    /**
     * Get the hour the lifts close.
     * 
     * @return The hour after the last one of skiing.
     */
    public int getClosing()
    {
        return closing;
    }

    /**
     * Get the hour whose snow is shown.
     * 
     * @param time The time of the day.
     * @param flying Whether the days fly by.
     * @return The hour of the time, the one after the last of skiing when the days fly by.
     */
    public int getHour(double time, boolean flying)
    {
        return flying ? closing : DayHours.getHour(time);
    }

    /**
     * Get the sun on a side while the lifts run.
     * 
     * @param exposure The exposure.
     * @return The mean of its light, from 0 under clouds or in the shade to 1 right under the sun.
     */
    public double getSunlight(Exposure exposure)
    {
        final double[] light = lights[exposure.ordinal()];
        double sum = 0;
        for (int hour = FIRST; hour < closing; hour++)
        {
            sum += light[hour - DAWN];
        }
        return getOpen() * sum / Math.max(1, closing - FIRST);
    }

    /**
     * Get the heat of the afternoon.
     * 
     * @param altitude The altitude, in meters.
     * @return The warmest temperature, in degrees over 0, 0 when it freezes all day.
     */
    public double getHeat(double altitude)
    {
        return Math.max(0, weather.getTemperature(altitude) + getSwing(getOpen()));
    }

    /**
     * Get the part of the sky without clouds.
     * 
     * @return The part, from 0 to 1.
     */
    private double getOpen()
    {
        return 1 - weather.sky().getClouds();
    }

    /**
     * Get how much warmer or colder than its mean the air gets.
     * 
     * @param open The part of the sky without clouds, from 0 to 1.
     * @return The difference, in degrees.
     */
    private static double getSwing(double open)
    {
        return SWING + CLEAR_SWING * open;
    }

    /**
     * Get how the snow is at an hour.
     * 
     * @param altitude The altitude, in meters.
     * @param exposure The exposure.
     * @param hour The hour, from {@link #FIRST} to the same one of the next day, over 24 after midnight.
     * @return The quality.
     */
    public SnowQuality getQuality(double altitude, Exposure exposure, int hour)
    {
        final int cell = snowpack.getCell(altitude, exposure);
        return snowpack.isBare(cell) ? SnowQuality.NONE : read(cell, altitude, exposure)[getIndex(hour)];
    }

    /**
     * Get how the snow of an open run is at an hour: without natural snow, it has the one of the cannons.
     * 
     * @param altitude The altitude, in meters.
     * @param exposure The exposure.
     * @param hour The hour, from {@link #FIRST} to the same one of the next day, over 24 after midnight.
     * @return The quality, never {@link SnowQuality#NONE}.
     */
    public SnowQuality getRunQuality(double altitude, Exposure exposure, int hour)
    {
        return read(snowpack.getCell(altitude, exposure), altitude, exposure)[getIndex(hour)];
    }

    /**
     * Get how the snow is most of the time while the lifts run.
     * 
     * @param altitude The altitude, in meters.
     * @param exposure The exposure.
     * @return The quality.
     */
    public SnowQuality getMain(double altitude, Exposure exposure)
    {
        final int[] hours = new int[SnowQuality.values().length];
        SnowQuality main = SnowQuality.NONE;
        for (int hour = FIRST; hour < closing; hour++)
        {
            final SnowQuality quality = getQuality(altitude, exposure, hour);
            hours[quality.ordinal()]++;
            if (hours[quality.ordinal()] >= hours[main.ordinal()])
            {
                main = quality;
            }
        }
        return main;
    }

    /**
     * Get the index of an hour.
     * 
     * @param hour The hour.
     * @return The index, brought back in the day.
     */
    private static int getIndex(int hour)
    {
        return Maths.clamp(hour - FIRST, 0, COUNT - 1);
    }

    /**
     * Get the hours of a cell.
     * 
     * @param cell The index of the cell.
     * @param altitude Its altitude, in meters.
     * @param exposure Its exposure.
     * @return The snow of each hour.
     */
    private SnowQuality[] read(int cell, double altitude, Exposure exposure)
    {
        if (cells[cell] == null)
        {
            cells[cell] = create(cell, snowpack.getAltitude(altitude), lights[exposure.ordinal()]);
        }
        return cells[cell];
    }

    /**
     * Let the hours of a day pass on a cell.
     * 
     * @param cell The index of the cell.
     * @param altitude Its altitude, in meters.
     * @param light The light of each hour.
     * @return The snow of each hour.
     */
    private SnowQuality[] create(int cell, double altitude, double[] light)
    {
        final double open = getOpen();
        final double mean = weather.getTemperature(altitude);
        final double swing = getSwing(open);
        final double low = mean - swing - COOLING * open;
        final double rain = weather.getWater(altitude) * (1 - weather.getSnowShare(altitude)) * RAIN;
        final double hardening = snowpack.isCrusted(cell) ? CRUST : HARDENING;
        final double frost = Maths.clamp(-low, 0, FROST);
        double hard = snowpack.isCovered(cell) ? 0 : hardening * frost;
        // Without frost, what thawed the day before is still wet.
        double warmth = low > 0 && snowpack.isSoaked(cell) ? WET : -COLD * frost;
        boolean thawed = false;
        final SnowQuality[] hours = new SnowQuality[COUNT];
        for (int i = 0; i < light.length; i++)
        {
            final int hour = DAWN + i;
            thawed |= warmth >= SOFT;
            if (hour >= FIRST)
            {
                hours[hour - FIRST] = thawed ? getThawed(warmth) : getCold(cell, hard);
            }
            final double air = mean + swing * Maths.cos(2 * Math.PI * (hour + HALF - WARMEST) / DayHours.HOURS);
            final double shade = 1 - Math.min(1, light[i] / SHADE);
            warmth = Math.max(-COLD * frost, warmth + air + (SUN * light[i] - COOLING * shade) * open + rain);
            hard -= LOOSENING * light[i] * open + (hour >= FIRST && hour < closing ? 1 : 0);
        }
        return hours;
    }

    /**
     * Get how a snow that thawed in the day is.
     * 
     * @param warmth The warmth it keeps, in degrees by hour.
     * @return The quality: it freezes again in the evening.
     */
    private static SnowQuality getThawed(double warmth)
    {
        final SnowQuality quality;
        if (warmth >= SOFT)
        {
            quality = warmth >= WET ? SnowQuality.WET : SnowQuality.SOFT;
        }
        else
        {
            quality = warmth > 0 ? SnowQuality.HARD : SnowQuality.ICY;
        }
        return quality;
    }

    /**
     * Get how a snow that did not thaw in the day is.
     * 
     * @param cell The index of the cell.
     * @param hard The hours of skiing that would loosen it.
     * @return The quality.
     */
    private SnowQuality getCold(int cell, double hard)
    {
        final SnowQuality quality;
        if (hard > 0)
        {
            // Never under enough fresh snow for powder.
            quality = hard > ICE && snowpack.isCrusted(cell) ? SnowQuality.ICY : SnowQuality.HARD;
        }
        else
        {
            quality = snowpack.isPowder(cell) ? SnowQuality.POWDER : SnowQuality.PACKED;
        }
        return quality;
    }
}
