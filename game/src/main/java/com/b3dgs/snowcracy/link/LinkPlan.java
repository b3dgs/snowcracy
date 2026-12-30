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
package com.b3dgs.snowcracy.link;

import java.util.List;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Station;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.terrain.Ridge;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * A cable car or a gondola lift between two resorts, which carries skiers both ways.
 * 
 * @param stations Its station in the first resort, its mast on the ridge if it goes over it, and its station in the
 *            neighbor, all on the ground of the first resort.
 * @param end Its station in the neighbor, on the ground of the neighbor.
 * @param type Its type.
 */
public record LinkPlan(List<Station> stations, GroundPoint end, LiftType type)
{
    /** Saved places. */
    private static final String STATIONS_KEY = "stations";
    /** Saved station in the neighbor. */
    private static final String END_KEY = "end";
    /** Saved type. */
    private static final String TYPE_KEY = "type";
    /** The most meters skiers do between two lifts without a cable. */
    private static final double PATH = 150;
    /** The figures of a station. */
    private static final int FIGURES = 3;

    /**
     * Create the plan.
     */
    public LinkPlan
    {
        stations = List.copyOf(stations);
    }

    /**
     * Read a plan.
     * 
     * @param file The saved plan.
     * @return The plan.
     */
    public static LinkPlan read(StateReader file)
    {
        final double[] places = file.getDoubles(STATIONS_KEY);
        final Station[] stations = new Station[places.length / FIGURES];
        for (int i = 0; i < stations.length; i++)
        {
            final int index = i * FIGURES;
            stations[i] = new Station(places[index], places[index + 1], places[index + 2]);
        }
        final double[] end = new double[2];
        file.fill(END_KEY, end);
        return new LinkPlan(List.of(stations),
                            new GroundPoint(end[0], end[1]),
                            file.getEnum(TYPE_KEY, LiftType.CABLE_CAR));
    }

    /**
     * Write the plan.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        final double[] places = new double[stations.size() * FIGURES];
        for (int i = 0; i < stations.size(); i++)
        {
            places[i * FIGURES] = stations.get(i).x();
            places[i * FIGURES + 1] = stations.get(i).y();
            places[i * FIGURES + 2] = stations.get(i).altitude();
        }
        file.put(STATIONS_KEY, places);
        file.put(END_KEY, end.x(), end.y());
        file.put(TYPE_KEY, type);
    }

    /**
     * Get its station in the first resort.
     * 
     * @return The place, on the ground of the first resort.
     */
    public GroundPoint getStart()
    {
        return stations.get(0).getPoint();
    }

    /**
     * Get the part of the cable on the side of the first resort.
     * 
     * @return Its station in the first resort, and its mast on the ridge or its other station.
     */
    public List<Station> getFront()
    {
        return stations.subList(0, 2);
    }

    /**
     * Get the part of the cable in the opposite valley, when it goes over the ridge.
     * 
     * @return Its station in the neighbor and its mast on the ridge, on the ground of the neighbor.
     */
    public List<Station> getBack()
    {
        return List.of(turn(stations.get(2)), turn(stations.get(1)));
    }

    /**
     * Get a station seen from the opposite valley.
     * 
     * @param station The station.
     * @return The same one, on the other ground.
     */
    private static Station turn(Station station)
    {
        return new Station(Ridge.getOtherU(station.x() / Terrain.SIZE) * Terrain.SIZE,
                           Ridge.getOtherV(station.y() / Terrain.SIZE) * Terrain.SIZE,
                           station.altitude());
    }

    /**
     * Get the length of the cable.
     * 
     * @return The length, in meters.
     */
    public double getLength()
    {
        double length = 0;
        for (int i = 1; i < stations.size(); i++)
        {
            length += getLength(stations.get(i - 1), stations.get(i));
        }
        return length;
    }

    /**
     * Tell whether the lifts of both resorts are so near that skiers go from one to the other by themselves.
     * 
     * @return <code>true</code> if a path links the resorts, and no cable.
     */
    public boolean isPath()
    {
        return getLength() < PATH;
    }

    /**
     * Get the altitude of its highest point, where the wind is the strongest.
     * 
     * @return The altitude, in meters.
     */
    public double getTop()
    {
        return stations.stream().mapToDouble(Station::altitude).max().orElse(0);
    }

    /**
     * Tell whether it goes over the ridge.
     * 
     * @return <code>true</code> if it has a mast there.
     */
    public boolean isBent()
    {
        return stations.size() > 2;
    }

    /**
     * Get the length of the cable between two stations.
     * 
     * @param from The first one.
     * @param to The second one.
     * @return The length, in meters.
     */
    public static double getLength(Station from, Station to)
    {
        return Maths.length(from.getPoint().getDistance(to.getPoint()), to.altitude() - from.altitude());
    }
}
