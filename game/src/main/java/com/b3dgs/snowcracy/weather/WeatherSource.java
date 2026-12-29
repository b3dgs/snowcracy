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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.numeric.Maths;

/**
 * Gives the weather day after day. The same seed always gives the same days: fine weather and bad weather follow each
 * other, some fine weather lasts, and a winter may be colder or have less snow than another.
 */
public final class WeatherSource
{
    // CHECKSTYLE OFF: MagicNumber (weights of the weather, each read once beside what it weighs)

    /** The days known after the current one. */
    public static final int FORECAST = 3;
    /** The day of the year when a winter is drawn, the first of July. */
    private static final int WINTER = 181;
    /** The warmest day of a normal year, the 25 of July. */
    private static final int WARMEST = 205;

    /** The climate. */
    private final Climate climate;
    /** The generator of the days. */
    private final RandomSource random;
    /** The weather of the current day and of the next ones. */
    private final List<Weather> days = new ArrayList<>();
    /** The day after the last one drawn. */
    private GameDate next;
    /** How far from normal the temperature is, in degrees Celsius. */
    private double drift;
    /** Whether the weather is bad. */
    private boolean wet;
    /** The days left before the weather changes. */
    private int left;
    /** How far from normal the temperature of the winter is, in degrees Celsius. */
    private double warmth;
    /** How many times more water than normal falls in the winter. */
    private double abundance;

    /**
     * Create the weather.
     * 
     * @param climate The climate.
     * @param seed The seed.
     * @param first The first day.
     */
    public WeatherSource(Climate climate, long seed, GameDate first)
    {
        super();
        this.climate = climate;
        random = new RandomSource(seed * 6_700_417 + 641);
        next = first;
        drawWinter();
        while (days.size() <= FORECAST)
        {
            draw();
        }
    }

    /**
     * Go to the next day.
     */
    public void advance()
    {
        days.remove(0);
        draw();
    }

    /**
     * Get the weather of the current day or of one of the next ones.
     * 
     * @param ahead The days after the current one, from 0 to {@link #FORECAST}.
     * @return The weather.
     */
    public Weather get(int ahead)
    {
        return days.get(ahead);
    }

    /**
     * Draw what makes the winter different from another.
     */
    private void drawWinter()
    {
        warmth = climate.temperatures().winters() * drawDistance();
        abundance = Math.max(0.3, 1 + climate.rainfall().winters() * drawDistance());
    }

    /**
     * Draw the weather of the next day.
     */
    private void draw()
    {
        if (next.getDayOfYear() == WINTER)
        {
            drawWinter();
        }
        if (left == 0)
        {
            wet = !wet;
            left = drawLength();
        }
        left--;
        final Temperatures temperatures = climate.temperatures();
        final double memory = temperatures.memory();
        drift = memory * drift + Math.sqrt(1 - memory * memory) * temperatures.spread() * drawDistance();
        final double season = Maths.cos(2 * Math.PI * (next.getDayOfYear() - WARMEST) / GameDate.YEAR);
        final double sea = temperatures.mean() + temperatures.swing() * season + drift + warmth;
        days.add(wet ? drawWet(sea) : drawDry(sea));
        next = next.plus(1);
    }

    /**
     * Draw how long the weather stays.
     * 
     * @return The length, in days.
     */
    private int drawLength()
    {
        final Rainfall rainfall = climate.rainfall();
        final double mean;
        if (wet)
        {
            mean = rainfall.wetDays();
        }
        else
        {
            mean = random.nextDouble() < rainfall.droughts() ? rainfall.droughtDays() : rainfall.dryDays();
        }
        return Math.max(1, (int) Math.round(mean * random.nextDouble(0.3, 1.7)));
    }

    /**
     * Draw a day without snow or rain.
     * 
     * @param sea The temperature at the level of the sea, in degrees Celsius.
     * @return The weather.
     */
    private Weather drawDry(double sea)
    {
        final Sky sky = random.nextDouble() < 0.65 ? Sky.CLEAR : Sky.CLOUDY;
        return create(sky, sea, 0, climate.storms().breeze() * random.nextDouble(0.4, 1.6));
    }

    /**
     * Draw a day of snow or rain.
     * 
     * @param sea The temperature at the level of the sea, in degrees Celsius.
     * @return The weather.
     */
    private Weather drawWet(double sea)
    {
        final Storms storms = climate.storms();
        final boolean storm = random.nextDouble() < storms.chance();
        final double water = climate.rainfall().water() * abundance * random.nextDouble(0.3, 1.7);
        final double gusts = (storm ? storms.gusts() : storms.breeze() * 1.5) * random.nextDouble(0.75, 1.25);
        return create(storm ? Sky.STORM : Sky.WET, sea, storm ? water * storms.water() : water, gusts);
    }

    /**
     * Create the weather of a day.
     * 
     * @param sky What the sky does.
     * @param sea The temperature at the level of the sea, in degrees Celsius.
     * @param water What falls, in millimeters of water.
     * @param gusts The strongest gusts, in kilometers per hour.
     * @return The weather.
     */
    private Weather create(Sky sky, double sea, double water, double gusts)
    {
        return new Weather(sky, sea, climate.temperatures().lapse(), water, climate.rainfall().gain(), gusts);
    }

    /**
     * Draw a distance to normal, seldom far.
     * 
     * @return The distance, about from -2.5 to 2.5 and 1 from normal on average.
     */
    private double drawDistance()
    {
        return 2 * (random.nextDouble() + random.nextDouble() + random.nextDouble() - 1.5);
    }
}
