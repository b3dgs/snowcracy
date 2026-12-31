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
package com.b3dgs.snowcracy.townlife;

import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.calendar.Rhythm;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.season.Site;
import com.b3dgs.snowcracy.town.Service;
import com.b3dgs.snowcracy.weather.Sky;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * What the town lives now: the hour, the season, the weather, and how many people are there.
 */
public final class Moment
{
    /** The hour that stands for a whole day when the days fly by. */
    static final double STEADY = 14;
    /** How many times faster than at the first speed the town moves, when the days fly by. */
    private static final double[] SEASON =
    {
        1, 1.5, 2
    };
    /** The share of the visitors on a snowboard when nobody is counted. */
    private static final double USUAL_BOARDS = 0.2;

    /** The state of the days that is read. */
    private int revision = -1;
    /** The hour, from 0 to 24. */
    private double hour = STEADY;
    /** Whether the hours are lived one by one. */
    private boolean day;
    /** How many times faster than at the first speed the town moves, 0 when the time is stopped. */
    private double haste;
    /** The visitors in the resort. */
    private int visitors;
    /** The share of the visitors on a snowboard. */
    private double boards = USUAL_BOARDS;
    /** The beds. */
    private int beds;
    /** The shuttles from the car parks. */
    private int shuttles;
    /** Whether there is somewhere to ski. */
    private boolean skiing;
    /** The temperature, in degrees Celsius. */
    private double temperature;
    /** The snow in the streets, in centimeters. */
    private double snow;
    /** The sky. */
    private Sky sky = Sky.CLEAR;
    /** Whether what falls is snow. */
    private boolean snowy;

    /**
     * Create the moment.
     */
    public Moment()
    {
        super();
    }

    /**
     * Read the days.
     * 
     * @param season The days.
     */
    public void read(Season season)
    {
        final double time = DayHours.getTime(season.getTime());
        final int speed = season.getSpeed();
        day = season.getRhythm() == Rhythm.DAY;
        hour = day ? (time - Math.floor(time)) * DayHours.HOURS : STEADY;
        // The people of a day that passes faster hurry, but not as much, so that they can be followed by the eye.
        haste = day ? Math.sqrt(season.getRules().calendar().pace().getHaste(speed)) : SEASON[speed];
        if (season.isPaused())
        {
            haste = 0;
        }
        if (revision != season.getRevision())
        {
            revision = season.getRevision();
            visitors = season.getVisitors().getSummary().getPeople();
            boards = visitors > 0 ? season.getVisitors().getSummary().getBoarding() : USUAL_BOARDS;
            shuttles = season.getRoad().getDay().shuttles();
            skiing = season.isWinter() && season.getOperation().countLifts() > 0;
            beds = season.getTownEditor().getAmenities().getCapacity(Service.BEDS);
            final Site site = season.getTown();
            set(season.getWeather(0),
                site.altitude(),
                season.getSnowpack().getDepth(site.altitude(), site.exposure()));
        }
    }

    /**
     * Take the weather.
     * 
     * @param weather The weather of the day.
     * @param altitude The altitude of the town, in meters.
     * @param depth The snow in the streets, in centimeters.
     */
    void set(Weather weather, double altitude, double depth)
    {
        temperature = weather.getTemperature(altitude);
        sky = weather.sky();
        snowy = weather.isSnow(altitude);
        snow = depth;
    }

    /**
     * Take who is there.
     * 
     * @param people The visitors.
     * @param capacity The beds.
     * @param open Whether there is somewhere to ski.
     */
    void set(int people, int capacity, boolean open)
    {
        visitors = people;
        beds = capacity;
        skiing = open;
    }

    /**
     * Take the time.
     * 
     * @param time The hour, from 0 to 24.
     * @param lived Whether the hours are lived one by one.
     * @param speed How many times faster than at the first speed the town moves, 0 when the time is stopped.
     */
    void set(double time, boolean lived, double speed)
    {
        hour = lived ? time : STEADY;
        day = lived;
        haste = speed;
    }

    /**
     * Get the hour.
     * 
     * @return The hour, from 0 to 24, always the same when the days fly by.
     */
    public double getHour()
    {
        return hour;
    }

    /**
     * Tell whether the hours are lived one by one.
     * 
     * @return <code>false</code> when the days fly by.
     */
    public boolean isDay()
    {
        return day;
    }

    /**
     * Get how fast the town moves.
     * 
     * @return How many times faster than at the first speed, 0 when the time is stopped.
     */
    public double getHaste()
    {
        return haste;
    }

    /**
     * Get who visits the resort.
     * 
     * @return The visitors.
     */
    public int getVisitors()
    {
        return visitors;
    }

    /**
     * Get the visitors on a snowboard.
     * 
     * @return Their share, from 0 to 1.
     */
    double getBoards()
    {
        return boards;
    }

    /**
     * Get the shuttles that bring people from the car parks.
     * 
     * @return The shuttles.
     */
    int getShuttles()
    {
        return shuttles;
    }

    /**
     * Get the size of the town.
     * 
     * @return Its beds.
     */
    int getBeds()
    {
        return beds;
    }

    /**
     * Tell whether there is somewhere to ski.
     * 
     * @return <code>true</code> in winter with a lift open.
     */
    public boolean isSkiing()
    {
        return skiing;
    }

    /**
     * Get the temperature in the streets.
     * 
     * @return The temperature, in degrees Celsius.
     */
    public double getTemperature()
    {
        return temperature;
    }

    /**
     * Get the snow in the streets.
     * 
     * @return Its depth, in centimeters.
     */
    public double getSnow()
    {
        return snow;
    }

    /**
     * Tell whether it rains.
     * 
     * @return <code>true</code> if it does.
     */
    public boolean isRain()
    {
        return sky.isWet() && !snowy;
    }

    /**
     * Tell whether it snows.
     * 
     * @return <code>true</code> if it does.
     */
    public boolean isSnowfall()
    {
        return sky.isWet() && snowy;
    }

    /**
     * Tell whether there is a storm.
     * 
     * @return <code>true</code> if there is.
     */
    public boolean isStorm()
    {
        return sky == Sky.STORM;
    }
}
