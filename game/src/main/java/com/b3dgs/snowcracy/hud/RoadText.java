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
package com.b3dgs.snowcracy.hud;

import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.road.CarPark;
import com.b3dgs.snowcracy.road.ParkProblem;
import com.b3dgs.snowcracy.road.RoadAccess;
import com.b3dgs.snowcracy.road.RoadDay;
import com.b3dgs.snowcracy.road.RoadRules;
import com.b3dgs.snowcracy.season.Season;

/**
 * The texts of the road, of the car parks and of the shuttles.
 */
final class RoadText
{
    /** The time lost from which it is told with the news of the day, in minutes. */
    private static final double LONG = 15;
    /** The time spent waiting for a shuttle from which it is told, in minutes. */
    private static final double WAIT = 5;

    /** The texts. */
    private final StringTable strings;

    /**
     * Create the texts.
     * 
     * @param strings The texts.
     */
    RoadText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Tell what is wrong on the road today. Nothing is told when all goes well.
     * 
     * @param lines The lines to add to.
     * @param season The days.
     */
    void addResort(List<String> lines, Season season)
    {
        final RoadDay day = season.getRoad().getDay();
        if (season.isWinter() && day.getPeople() + day.getAway() > 0)
        {
            if (day.delay() >= LONG)
            {
                lines.add(format("info.road", strings.get(day.state().getKey()), getMinutes(day.delay())));
            }
            if (day.turned() > 0)
            {
                lines.add(format("info.road_turned", CardText.group(day.turned())));
            }
            if (day.refused() > 0)
            {
                lines.add(format("info.road_refused", CardText.group(day.refused())));
            }
            if (day.waiting() >= WAIT)
            {
                lines.add(format("info.road_shuttles", getMinutes(day.waiting())));
            }
        }
    }

    /**
     * Tell what the player can do about the road.
     * 
     * @param lines The lines to add to.
     * @param season The days.
     */
    void addAccess(List<String> lines, Season season)
    {
        final RoadAccess road = season.getRoad();
        final RoadRules rules = road.getRules();
        addResort(lines, season);
        lines.add(strings.get("hint.access"));
        if (road.getMap().has(CarPark.HEIGHTS))
        {
            lines.add(strings.get("hint.access_high"));
        }
        lines.add(format("info.access_price",
                         Integer.toString(rules.step()),
                         CardText.group(rules.getPrice(CarPark.VALLEY, rules.step())),
                         CardText.group(rules.getPrice(CarPark.HEIGHTS, rules.step()))));
        lines.add(format("info.access_shuttle",
                         CardText.group(Math.round(rules.shuttle().price())),
                         Integer.toString(rules.shuttle().seats() * rules.shuttle().trips())));
        for (final CarPark park : CarPark.values())
        {
            // The full ground needs no words as long as nobody looks for more.
            final ParkProblem problem = check(season, park, 1);
            if (problem == ParkProblem.MONEY || problem == ParkProblem.FULL)
            {
                lines.add(strings.get(park.getKey()) + " - " + strings.get(problem.getKey()));
            }
        }
    }

    /**
     * Tell why a car park cannot be made larger or smaller today.
     * 
     * @param season The days.
     * @param park The car park.
     * @param steps How many steps larger, negative for smaller.
     * @return The reason.
     */
    private static ParkProblem check(Season season, CarPark park, int steps)
    {
        return season.getRoad().check(park, steps);
    }

    /**
     * Get why a button of the road does nothing today.
     * 
     * @param command Its command, other than the one of more shuttles.
     * @param season The days.
     * @return The name of the text.
     */
    static String getProblem(Command command, Season season)
    {
        final ParkProblem problem = switch (command)
        {
            case SHUTTLES_LESS -> ParkProblem.EMPTY;
            case VALLEY_LESS -> check(season, CarPark.VALLEY, -1);
            case VALLEY_MORE -> check(season, CarPark.VALLEY, 1);
            case HEIGHTS_LESS -> check(season, CarPark.HEIGHTS, -1);
            default -> check(season, CarPark.HEIGHTS, 1);
        };
        return problem.getKey();
    }

    /**
     * Tell whether a button of the road can do something today.
     * 
     * @param command Its command.
     * @param season The days.
     * @return <code>true</code> if it can.
     */
    static boolean canChange(Command command, Season season)
    {
        final RoadAccess road = season.getRoad();
        return switch (command)
        {
            case SHUTTLES_LESS -> road.getShuttles() > 0;
            case SHUTTLES_MORE -> road.getShuttles() < road.getRules().shuttle().most();
            case VALLEY_LESS -> check(season, CarPark.VALLEY, -1) == ParkProblem.NONE;
            case VALLEY_MORE -> check(season, CarPark.VALLEY, 1) == ParkProblem.NONE;
            case HEIGHTS_LESS -> check(season, CarPark.HEIGHTS, -1) == ParkProblem.NONE;
            default -> check(season, CarPark.HEIGHTS, 1) == ParkProblem.NONE;
        };
    }

    /**
     * Get a time as it is told.
     * 
     * @param minutes The time, in minutes.
     * @return The whole minutes.
     */
    static String getMinutes(double minutes)
    {
        return Long.toString(Math.round(minutes));
    }

    /**
     * Fill the places of a text.
     * 
     * @param key The key of the text.
     * @param values What goes in each place.
     * @return The text.
     */
    private String format(String key, String... values)
    {
        return strings.append(new StringBuilder(), key, values).toString();
    }
}
