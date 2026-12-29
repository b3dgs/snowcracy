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
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Gives the weather day after day. The same seed always gives the same days: fine weather and bad weather follow each
 * other, some fine weather lasts, and a winter may be colder or have less snow than another.
 */
public final class WeatherSource
{
    /** The name in a saved game of: next. */
    private static final String NEXT_KEY = "next";
    /** The name in a saved game of: drift. */
    private static final String DRIFT_KEY = "drift";
    /** The name in a saved game of: wet. */
    private static final String WET_KEY = "wet";
    /** The name in a saved game of: left. */
    private static final String LEFT_KEY = "left";
    /** The name in a saved game of: warmth. */
    private static final String WARMTH_KEY = "warmth";
    /** The name in a saved game of: abundance. */
    private static final String ABUNDANCE_KEY = "abundance";
    /** The name in a saved game of: days. */
    private static final String DAYS_KEY = "days";
    /** The days known after the current one. */
    public static final int FORECAST = 3;
    /** The day of the year when a winter is drawn, the first of July. */
    private static final int WINTER = 181;
    /** The warmest day of a normal year, the 25 of July. */
    private static final int WARMEST = 205;
    /** What spreads the seeds, so that near ones have other days. */
    private static final long SPREAD = 6_700_417;
    /** What parts the days from the other uses of a seed. */
    private static final long SHIFT = 643;
    /** The least water of a winter, against a normal one. */
    private static final double DRIEST = 0.6;
    /** The shortest spell and the least rain, against the mean one. */
    private static final double SHORTEST = 0.3;
    /** The longest spell and the most rain, against the mean one. */
    private static final double LONGEST = 2 - SHORTEST;
    /** The share of the dry days without clouds. */
    private static final double SUNNY = 0.65;
    /** How far from its mean the wind of a dry day goes. */
    private static final double DRY_WIND = 0.6;
    /** How much stronger than on a dry day the wind of a wet one is. */
    private static final double WET_WIND = 1.5;
    /** How far from its mean the wind of a wet day goes. */
    private static final double WET_SPREAD = 0.25;
    /** The mean of three draws. */
    private static final double MEAN = 1.5;

    /** The climate. */
    private final Climate climate;
    /** The generator of the days. */
    private final RandomSource random;
    /** What the random numbers of each day are drawn from. */
    private final long seed;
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
        this.seed = seed * SPREAD + SHIFT;
        random = new RandomSource(this.seed);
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
     * Write the days ahead and what the next ones depend on for a saved game.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        file.put(NEXT_KEY, next.number());
        file.put(DRIFT_KEY, drift);
        file.put(WET_KEY, wet);
        file.put(LEFT_KEY, left);
        file.put(WARMTH_KEY, warmth);
        file.put(ABUNDANCE_KEY, abundance);
        file.putList(DAYS_KEY, days, Weather::write);
    }

    /**
     * Read the days ahead again from a saved game.
     * 
     * @param file What was written.
     * @throws IllegalArgumentException If it does not fit.
     */
    public void read(StateReader file)
    {
        next = new GameDate(file.getInt(NEXT_KEY, next.number()));
        drift = file.getDouble(DRIFT_KEY, drift);
        wet = file.getBoolean(WET_KEY, wet);
        left = file.getInt(LEFT_KEY, left);
        warmth = file.getDouble(WARMTH_KEY, warmth);
        abundance = file.getDouble(ABUNDANCE_KEY, abundance);
        final List<StateReader> read = file.getList(DAYS_KEY);
        if (read.size() != days.size())
        {
            throw new IllegalArgumentException(read.size() + " days of weather");
        }
        for (int i = 0; i < read.size(); i++)
        {
            days.set(i, Weather.read(read.get(i), days.get(i)));
        }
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
        abundance = Math.max(DRIEST, 1 + climate.rainfall().winters() * drawDistance());
    }

    /**
     * Draw the weather of the next day.
     */
    private void draw()
    {
        // Each day has its own numbers: a saved game goes on as if it had not stopped.
        random.reseed(RandomSource.mix64(seed + next.number()));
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
        return Math.max(1, (int) Math.round(mean * random.nextDouble(SHORTEST, LONGEST)));
    }

    /**
     * Draw a day without snow or rain.
     * 
     * @param sea The temperature at the level of the sea, in degrees Celsius.
     * @return The weather.
     */
    private Weather drawDry(double sea)
    {
        final Sky sky = random.nextDouble() < SUNNY ? Sky.CLEAR : Sky.CLOUDY;
        return create(sky, sea, 0, climate.storms().breeze() * random.nextDouble(1 - DRY_WIND, 1 + DRY_WIND));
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
        final double water = climate.rainfall().water() * abundance * random.nextDouble(SHORTEST, LONGEST);
        final double wind = storm ? storms.gusts() : storms.breeze() * WET_WIND;
        final double gusts = wind * random.nextDouble(1 - WET_SPREAD, 1 + WET_SPREAD);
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
        return 2 * (random.nextDouble() + random.nextDouble() + random.nextDouble() - MEAN);
    }
}
