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
package com.b3dgs.snowcracy.audio;

import com.b3dgs.snowcracy.calendar.Rhythm;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.townlife.Moment;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * Tells what is around the player: the weather, and what lives and works at this hour. What the days bring stands still
 * with them, but not the weather.
 */
final class Listener
{
    /** The first hour of the light. */
    private static final int DAWN = 7;
    /** The first hour of the dark. */
    private static final int DUSK = 20;
    /** The first hour when the streets are empty. */
    private static final int LATE = 23;

    /** Tells who is there and what falls. */
    private final Moment moment = new Moment();

    /**
     * Create the listener.
     */
    Listener()
    {
        super();
    }

    /**
     * Look at what is around the player.
     * 
     * @param season The days.
     * @param town Whether the town is shown.
     * @param near How close the player looks, from 0 to 1.
     * @return What is around.
     */
    Around look(Season season, boolean town, double near)
    {
        moment.read(season);
        final Weather weather = season.getWeather(0);
        final boolean skiing = isSkiing(season);
        final double gusts = town ? weather.getGusts(season.getTown().altitude()) : weather.gusts();
        final int skiers = skiing ? moment.getVisitors() : 0;
        final int lifts = skiing ? season.getOperation().countLifts() : 0;
        final int people = isAwake() ? moment.getVisitors() : 0;
        final int cannons = isMaking(season) ? season.getSnowmaking().countWorking() : 0;
        return new Around(town,
                          near,
                          gusts,
                          moment.getTemperature(),
                          moment.getSnow(),
                          moment.isRain() || moment.isSnowfall(),
                          moment.isRain(),
                          isDark(),
                          lifts,
                          skiers,
                          people,
                          cannons);
    }

    /**
     * Tell whether it is night.
     * 
     * @return <code>false</code> when the days fly by.
     */
    private boolean isDark()
    {
        return moment.getHour() < DAWN || moment.getHour() >= DUSK;
    }

    /**
     * Tell whether the time passes.
     * 
     * @return <code>false</code> while it is stopped.
     */
    private boolean isMoving()
    {
        return moment.getHaste() > 0;
    }

    /**
     * Tell whether the lifts move.
     * 
     * @param season The days.
     * @return <code>true</code> if they do.
     */
    private boolean isSkiing(Season season)
    {
        return isMoving() && moment.isSkiing() && !season.isNight();
    }

    /**
     * Tell whether people are in the streets.
     * 
     * @return <code>true</code> if they are.
     */
    private boolean isAwake()
    {
        return isMoving() && moment.getHour() >= DAWN && moment.getHour() < LATE;
    }

    /**
     * Tell whether it is an hour for the snow cannons: they work at night.
     * 
     * @param season The days.
     * @return <code>true</code> if it is.
     */
    private boolean isMaking(Season season)
    {
        return isMoving() && (isDark() || season.getRhythm() == Rhythm.SEASON);
    }
}
