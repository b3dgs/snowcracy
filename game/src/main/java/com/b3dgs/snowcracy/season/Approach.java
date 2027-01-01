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

import com.b3dgs.snowcracy.events.EventType;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.road.CarPark;
import com.b3dgs.snowcracy.road.Morning;
import com.b3dgs.snowcracy.road.RoadAccess;
import com.b3dgs.snowcracy.road.RoadMap;
import com.b3dgs.snowcracy.road.RoadRules;
import com.b3dgs.snowcracy.road.RoadState;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.town.Parking;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.visitors.Arrival;

/**
 * Brings the visitors of a resort from the valley to its lifts, day after day.
 */
final class Approach
{
    /** The road. */
    private final RoadAccess road;
    /** The ground. */
    private final Terrain terrain;
    /** What the player plans. */
    private final ResortEditor editor;
    /** What the resorts share: the weather and the events. */
    private final Country country;
    /** The town, with its own car parks. */
    private final TownEditor town;
    /** What is open. */
    private final Operation operation;
    /** Those who come today for the cross-country ski trails, before the road and the car parks. */
    private double gliding;
    /** Those of them who found a way. */
    private int gliders;
    /** Whether the road already brought the visitors of the day. */
    private boolean brought;

    /**
     * Create the approach.
     * 
     * @param rules What the road follows.
     * @param terrain The ground.
     * @param editor What the player plans.
     * @param country What the resorts share.
     * @param town The town.
     * @param operation What is open.
     */
    Approach(RoadRules rules,
             Terrain terrain,
             ResortEditor editor,
             Country country,
             TownEditor town,
             Operation operation)
    {
        super();
        this.terrain = terrain;
        this.editor = editor;
        this.country = country;
        this.town = town;
        this.operation = operation;
        road = new RoadAccess(rules,
                              new RoadMap(editor.getResort(), terrain),
                              () -> operation.getOrders().isAutomatic(Automation.SHUTTLES));
    }

    /**
     * Get the road.
     * 
     * @return The road, the car parks away from the town and the shuttles.
     */
    RoadAccess getRoad()
    {
        return road;
    }

    /**
     * Find the foot of a lift near the car park on the heights.
     * 
     * @param resort The resort.
     * @return The index of the station, negative if there is none.
     */
    private int findEntrance(Resort resort)
    {
        return road.getMap().findEntrance(resort, road.getRules().reach());
    }

    /**
     * Find where skiers will start other than from the town, once all that is planned is built.
     * 
     * @param resort The resort.
     * @return The index of the station, negative if there is none.
     */
    int findPlannedEntrance(Resort resort)
    {
        return road.getPlanned(CarPark.HEIGHTS) > 0 ? findEntrance(resort) : RoadMap.NOWHERE;
    }

    /**
     * Take the lifts of the day.
     * 
     * @param resort The resort.
     */
    void open(Resort resort)
    {
        final int near = findEntrance(resort);
        road.setServed(near != RoadMap.NOWHERE);
        operation.setEntrance(road.getBuilt(CarPark.HEIGHTS) > 0 ? near : RoadMap.NOWHERE);
    }

    /**
     * Get how the road is this morning.
     * 
     * @return Its state.
     */
    private RoadState getState()
    {
        final Site low = Site.of(editor.getResort().stations().get(0), terrain);
        final RoadState weather = road.getRules().getState(country.getWeather(0), low.altitude());
        return country.getEvents().isActive(EventType.ROCKFALL) ? RoadState.ROCKS : weather;
    }

    /**
     * Let nobody come.
     */
    void rest()
    {
        gliders = 0;
        brought = false;
        road.rest(getState());
    }

    /**
     * Set who comes today for the cross-country ski trails: they share the road and the car parks with the others.
     * 
     * @param people The people who want to come.
     */
    void setGliding(double people)
    {
        gliding = people;
    }

    /**
     * Get those who came for the cross-country ski trails, even on a day when nobody came for the lifts.
     * 
     * @param staying The guests of the town.
     * @return The people.
     */
    int findGliders(int staying)
    {
        if (!brought && gliding > 0)
        {
            bring(0, 0, staying);
        }
        return gliders;
    }

    /**
     * Bring the visitors of the morning.
     * 
     * @param day The people who want to come for the day.
     * @param arriving The people who come today to stay.
     * @param staying Those who are there already.
     * @return Those who come for the day, without the cross-country skiers.
     */
    int bring(double day, double arriving, double staying)
    {
        final Parking parking = Parking.of(town, road.getRules().walk());
        final double all = day + gliding;
        final int people = road.open(new Morning(getState(),
                                                 all,
                                                 arriving,
                                                 staying,
                                                 parking.places(),
                                                 parking.far(),
                                                 parking.coaches(),
                                                 // Nobody needs a shuttle to the lifts when none leads to an open run.
                                                 operation.isStart(0) || operation.countRuns() == 0,
                                                 operation.isStart(operation.getEntrance())));
        brought = true;
        gliders = all > 0 ? (int) Math.round(people * gliding / all) : 0;
        return people - gliders;
    }

    /**
     * Get how the visitors reached the lifts today.
     * 
     * @param skiers How many people ski today, the cross-country skiers included.
     * @return Their arrival.
     */
    Arrival getArrival(int skiers)
    {
        final double heights = road.getDay().heights();
        return new Arrival(road.getMark(),
                           operation.isStart(0) ? 1 : road.getShuttleMark(),
                           heights / Math.max(1, skiers));
    }
}
