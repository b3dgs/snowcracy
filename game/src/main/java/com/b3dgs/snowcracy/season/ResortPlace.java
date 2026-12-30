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
package com.b3dgs.snowcracy.season;

import java.util.List;

import com.b3dgs.snowcracy.calendar.Calendar;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.events.EventPlace;
import com.b3dgs.snowcracy.events.EventType;
import com.b3dgs.snowcracy.visitors.Summary;
import com.b3dgs.snowcracy.visitors.Visitors;
import com.b3dgs.snowcracy.weather.Sky;
import com.b3dgs.snowcracy.weather.SnowQuality;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * The resorts of the player, where the events happen: all of them live the same one, and the first one pays.
 */
final class ResortPlace implements EventPlace
{
    /** The temperature in town from which the rocks come off, in degrees. */
    private static final double THAW = 2;
    /** The snow of a day that slides, in millimeters of water at the highest station. */
    private static final double HEAVY = 12;
    /** The temperature in town under which the electricity is short, in degrees. */
    private static final double FROST = -5;
    /** The lifts from which there is a staff to stop working. */
    private static final int STAFF = 4;
    /** The people from which a resort is talked about. */
    private static final int KNOWN = 100;
    /** The people from which an illness spreads. */
    private static final int CROWD = 300;
    /** The last month of the illnesses. */
    private static final int FEBRUARY = 2;
    /** The money under which the region helps, in Flakes. */
    private static final long POOR = 1_000_000;
    /** The satisfaction the journalists like, from 0 to 1. */
    private static final double PLEASED = 0.6;
    /** The days between two looks at the holidays. */
    private static final int WEEK = GameDate.WEEK;
    /** The weeks school classes need out of the holidays, the answer and the wait included. */
    private static final int WEEKS = 3;

    /** The days, the weather and the snow. */
    private final Country country;
    /** The resorts, the first one first. */
    private final List<ResortDays> resorts;

    /**
     * Create the place.
     * 
     * @param country The days, the weather and the snow.
     * @param resorts The resorts of the player, which can grow.
     */
    ResortPlace(Country country, List<ResortDays> resorts)
    {
        super();
        this.country = country;
        this.resorts = resorts;
    }

    @Override
    public int getDaysLeft()
    {
        final GameDate date = country.getDate();
        final Calendar calendar = country.getCalendar();
        return calendar.winter().contains(date)
               ? Math.floorMod(calendar.winter().last() - date.getDayOfYear(), GameDate.YEAR) + 1
               : 0;
    }

    @Override
    public boolean isPossible(EventType type)
    {
        return countLifts() > 0 && (type.isOffer() ? isOffered(type) : isHappening(type));
    }

    @Override
    public boolean isReady(EventType type)
    {
        return switch (type)
        {
            case PRESS -> getSatisfaction() >= PLEASED;
            case RACE -> isSteep();
            case CONCERT -> country.getWeather(0).sky() != Sky.STORM;
            default -> isOpen();
        };
    }

    @Override
    public int countLifts()
    {
        return resorts.stream().mapToInt(ResortDays::countLifts).sum();
    }

    @Override
    public long getFree()
    {
        return resorts.get(0).getFree();
    }

    @Override
    public void pay(long amount)
    {
        resorts.get(0).getBudget().happen(amount);
    }

    @Override
    public void tell(double change)
    {
        resorts.forEach(resort -> resort.getVisitors().change(change));
    }

    /**
     * Tell whether something can be proposed today.
     * 
     * @param type The type of the event.
     * @return <code>true</code> if it can.
     */
    private boolean isOffered(EventType type)
    {
        return isOpen() && switch (type)
        {
            case RACE -> isSteep();
            case CLASSES -> isQuiet();
            case FILM -> true;
            default -> countPeople() > KNOWN;
        };
    }

    /**
     * Tell whether something can happen by itself today.
     * 
     * @param type The type of the event.
     * @return <code>true</code> if it can.
     */
    private boolean isHappening(EventType type)
    {
        return switch (type)
        {
            case ROCKFALL -> getTownTemperature() > THAW;
            case AVALANCHE -> isSliding();
            case POWER_CUT -> country.getWeather(0).sky() == Sky.STORM;
            case STRIKE -> isTense();
            case FLU -> isIll();
            case ENERGY -> countLifts() >= STAFF && getTownTemperature() < FROST;
            case VIDEO -> isBeautiful();
            default -> resorts.get(0).getBudget().getCash() < POOR;
        };
    }

    /**
     * Tell whether the staff has a reason to stop working.
     * 
     * @return <code>true</code> when there is a lot to do in the holidays.
     */
    private boolean isTense()
    {
        return countLifts() >= STAFF && isHoliday(0) && countPeople() > KNOWN;
    }

    /**
     * Tell whether an illness can spread.
     * 
     * @return <code>true</code> among a crowd in the middle of the winter.
     */
    private boolean isIll()
    {
        return country.getDate().getMonth() <= FEBRUARY && countPeople() > CROWD;
    }

    /**
     * Get the temperature in the first town.
     * 
     * @return The temperature, in degrees.
     */
    private double getTownTemperature()
    {
        return country.getWeather(0).getTemperature(resorts.get(0).getTown().altitude());
    }

    /**
     * Tell whether the snow that falls today can slide on steep runs.
     * 
     * @return <code>true</code> if it can.
     */
    private boolean isSliding()
    {
        final Weather weather = country.getWeather(0);
        final double top = resorts.get(0).getTop().altitude();
        return weather.isSnow(top) && weather.getWater(top) > HEAVY && isSteep();
    }

    /**
     * Tell whether the day makes beautiful pictures.
     * 
     * @return <code>true</code> under a clear sky with powder snow at the top.
     */
    private boolean isBeautiful()
    {
        final ResortDays first = resorts.get(0);
        final Site top = first.getTop();
        return country.getWeather(0).sky() == Sky.CLEAR && isOpen()
               && first.getSnowDay().getMain(top.altitude(), top.exposure()) == SnowQuality.POWDER;
    }

    /**
     * Tell whether a steep run could open today.
     * 
     * @return <code>true</code> if one could, avalanches aside.
     */
    private boolean isSteep()
    {
        return isOpen() && resorts.stream().anyMatch(resort -> resort.getOperation().countSteep() > 0);
    }

    /**
     * Tell whether a run is open today.
     * 
     * @return <code>true</code> if one is.
     */
    private boolean isOpen()
    {
        return resorts.stream().anyMatch(resort -> resort.getOperation().countRuns() > 0);
    }

    /**
     * Get the visitors of the last day.
     * 
     * @return The people who stay tonight, in all the resorts.
     */
    private int countPeople()
    {
        return resorts.stream().mapToInt(resort -> resort.getVisitors().getSummary().getPeople()).sum();
    }

    /**
     * Get what the visitors think.
     * 
     * @return The mean satisfaction, from 0 to 1, 0 without anybody.
     */
    private double getSatisfaction()
    {
        double sum = 0;
        for (final ResortDays resort : resorts)
        {
            final Visitors visitors = resort.getVisitors();
            final Summary summary = visitors.getSummary();
            sum += summary.getSatisfaction() * summary.getPeople();
        }
        return sum / Math.max(1, countPeople());
    }

    /**
     * Tell whether a day is in the school holidays.
     * 
     * @param ahead The days after the current one.
     * @return <code>true</code> if it is.
     */
    private boolean isHoliday(int ahead)
    {
        return country.getCalendar().getHoliday(country.getDate().plus(ahead)) != null;
    }

    /**
     * Tell whether the next weeks are out of the school holidays.
     * 
     * @return <code>true</code> if they are.
     */
    private boolean isQuiet()
    {
        boolean quiet = true;
        for (int week = 0; week <= WEEKS; week++)
        {
            quiet = quiet && !isHoliday(week * WEEK);
        }
        return quiet;
    }
}
