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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.construction.Progress;
import com.b3dgs.snowcracy.road.CarPark;
import com.b3dgs.snowcracy.road.RoadAccess;
import com.b3dgs.snowcracy.road.RoadDay;
import com.b3dgs.snowcracy.road.RoadMap;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.town.Parking;

/**
 * What the card of the road tells: the state of the road, the car parks from the lowest to the highest, and the
 * shuttles.
 */
final class RoadCardText
{
    /** The car parks: the valley, the town and the heights. */
    static final int PLACES = 3;
    /** The name of the town. */
    private static final String TOWN = "access.town";
    /** The text of a place without a car park. */
    private static final String EMPTY = "access.empty";
    /** The text of a lift near the heights. */
    private static final String LIFT = "access.lift";
    /** The text without any lift there. */
    private static final String NO_LIFT = "access.no_lift";
    /** What is between a name and an altitude. */
    private static final String GAP = "  ";
    /** The text of an altitude. */
    private static final String ALTITUDE = "access.altitude";
    /** The text of places that are only planned. */
    private static final String PLANNED = "access.planned";
    /** The text of their works. */
    private static final String WORKS = "access.works";
    /** One hundred percent. */
    private static final double PERCENT = 100;
    /** As many people as any car park takes. */
    private static final String WIDEST = "8 888 / 8 888";
    /** As high as any place. */
    private static final String HIGHEST = "8888";

    /** The texts. */
    private final StringTable strings;
    /** The lines of each car park. */
    private final List<List<String>> plates = new ArrayList<>();
    /** The part of the places of each one that are taken, from 0 to 1, negative without any place. */
    private final double[] uses = new double[PLACES];
    /** The lines under them. */
    private final List<String> notes = new ArrayList<>();
    /** The title. */
    private String title = "";

    /**
     * Create the text.
     * 
     * @param strings The texts.
     */
    RoadCardText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Read the road.
     * 
     * @param season The days.
     */
    void read(Season season)
    {
        final RoadAccess road = season.getRoad();
        final RoadDay day = road.getDay();
        final Parking town = Parking.of(season.getTownEditor(), road.getRules().walk());
        plates.clear();
        notes.clear();
        readTitle(season, day);
        add(season, CarPark.VALLEY, 0);
        add(TOWN, season.getSites().town().altitude(), town.places(), day.town(), 1);
        add(season, CarPark.HEIGHTS, 2);
        notes.add(format("access.shuttles", Integer.toString(day.shuttles()), CardText.group(day.riders())));
        notes.add(format("access.coaches", CardText.group(day.coaches())));
        notes.add(format("access.away", CardText.group(day.turned()), CardText.group(day.refused())));
    }

    /**
     * Read the title.
     * 
     * @param season The days.
     * @param day What the road is today.
     */
    private void readTitle(Season season, RoadDay day)
    {
        final String state = strings.get(day.state().getKey());
        if (!season.isWinter() || day.getPeople() + day.getAway() == 0)
        {
            title = format("access.rest", state);
        }
        else if (day.delay() < 1)
        {
            title = format("access.fluid", state);
        }
        else
        {
            title = format("access.delay", state, RoadText.getMinutes(day.delay()));
        }
    }

    /**
     * Add a car park away from the town.
     * 
     * @param season The days.
     * @param park The car park.
     * @param index Its place from the lowest one.
     */
    private void add(Season season, CarPark park, int index)
    {
        final RoadAccess road = season.getRoad();
        final RoadMap map = road.getMap();
        if (!map.has(park))
        {
            plates.add(List.of(strings.get(park.getKey()), strings.get(EMPTY)));
            uses[index] = -1;
            return;
        }
        final int built = road.getBuilt(park);
        add(park.getKey(), map.getAltitude(park), built, road.getDay().getPeople(park), index);
        final List<String> lines = plates.get(index);
        final int more = road.getPlanned(park) - built;
        if (more > 0)
        {
            lines.add(format(PLANNED, Integer.toString(more)));
            final Progress progress = road.getProgress(park);
            if (progress.isStarted())
            {
                lines.add(format(WORKS, Long.toString(Math.round(PERCENT * progress.getShare()))));
            }
        }
        if (park == CarPark.HEIGHTS)
        {
            lines.add(strings.get(road.isServed() ? LIFT : NO_LIFT));
        }
    }

    /**
     * Add a car park.
     * 
     * @param key The key of its name.
     * @param altitude Its altitude, in meters.
     * @param most The visitors whose cars it takes.
     * @param used Those who left theirs there.
     * @param index Its place from the lowest one.
     */
    private void add(String key, double altitude, int most, int used, int index)
    {
        final List<String> lines = new ArrayList<>();
        lines.add(strings.get(key) + GAP + format(ALTITUDE, Long.toString(Math.round(altitude))));
        lines.add(most == 0 ? strings.get(EMPTY) : CardText.group(used) + " / " + CardText.group(most));
        plates.add(lines);
        uses[index] = most == 0 ? -1 : Math.min(1, (double) used / most);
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

    /**
     * Get the title.
     * 
     * @return The state of the road.
     */
    String getTitle()
    {
        return title;
    }

    /**
     * Get the lines of a car park.
     * 
     * @param index Its place from the lowest one.
     * @return Its name, its places, and what else there is to know.
     */
    List<String> getPlace(int index)
    {
        return plates.get(index);
    }

    /**
     * Get the use of a car park.
     * 
     * @param index Its place from the lowest one.
     * @return The part of the places that are taken, from 0 to 1, negative without any place.
     */
    double getUse(int index)
    {
        return uses[index];
    }

    /**
     * Get the lines under the car parks.
     * 
     * @return The shuttles, the coaches and those who did not come.
     */
    List<String> getNotes()
    {
        return notes;
    }

    /**
     * Get the longest lines a car park can have.
     * 
     * @return The lines.
     */
    List<String> getWidestPlaces()
    {
        return List.of(strings.get(CarPark.VALLEY.getKey()) + GAP + format(ALTITUDE, HIGHEST),
                       strings.get(CarPark.HEIGHTS.getKey()) + GAP + format(ALTITUDE, HIGHEST),
                       strings.get(TOWN) + GAP + format(ALTITUDE, HIGHEST),
                       WIDEST,
                       strings.get(EMPTY),
                       format(PLANNED, HIGHEST),
                       format(WORKS, "99"),
                       strings.get(LIFT),
                       strings.get(NO_LIFT));
    }
}
