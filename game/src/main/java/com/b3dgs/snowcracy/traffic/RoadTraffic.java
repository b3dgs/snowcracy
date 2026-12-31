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
package com.b3dgs.snowcracy.traffic;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;

/**
 * The vehicles on the road. They only show what the rules decide: nothing depends on them.
 */
public final class RoadTraffic
{
    /** The kinds of cars: the first rows of the pictures. */
    static final int CARS = 6;
    /** The row of the shuttle. */
    static final int SHUTTLE = CARS;
    /** The row of the coach. */
    static final int COACH = SHUTTLE + 1;
    /** The row of the snow plough. */
    static final int PLOUGH = COACH + 1;
    /** The rows of the pictures. */
    static final int ROWS = PLOUGH + 1;
    /** How fast a car goes on the map, in meters a second of the player. */
    private static final double PACE = 95;
    /** How much of it is left in a queue. */
    private static final double SLOW = 0.25;
    /** The time between two vehicles on a full road, in seconds. */
    private static final double INTERVAL = 3;
    /** The least part of the time between two of them that chance leaves. */
    private static final double LEAST = 0.75;
    /** The share of the vehicles that are ploughs when it snows. */
    private static final double PLOUGHS = 0.12;
    /** The time lived before a road is first seen, in seconds. */
    private static final double BEFORE = 70;
    /** A step of this time, in seconds. */
    private static final double STEP = 0.5;

    /** Draws the vehicles. */
    private final RandomSource random = new RandomSource(1);
    /** The vehicles on the road. */
    private final List<Vehicle> vehicles = new ArrayList<>();
    /** Those that left it, to be used again. */
    private final List<Vehicle> spare = new ArrayList<>();
    /** The road, <code>null</code> before the first one. */
    private Way way;
    /** What is on it. */
    private Rush rush;
    /** The time before the next vehicle up, in seconds. */
    private double nextUp;
    /** The time before the next one down, in seconds. */
    private double nextDown;

    /**
     * Create a road without anybody.
     */
    public RoadTraffic()
    {
        super();
    }

    /**
     * Show another road: the vehicles are already on their way.
     * 
     * @param road The road.
     * @param first What is on it.
     */
    void open(Way road, Rush first)
    {
        way = road;
        rush = first;
        vehicles.clear();
        for (double time = 0; time < BEFORE; time += STEP)
        {
            update(STEP);
        }
    }

    /**
     * Take what is on the road from now on.
     * 
     * @param next What is on it.
     */
    void follow(Rush next)
    {
        rush = next;
    }

    /**
     * Get the road.
     * 
     * @return The road, <code>null</code> before the first one.
     */
    Way getWay()
    {
        return way;
    }

    /**
     * Get the vehicles.
     * 
     * @return Those on the road.
     */
    List<Vehicle> getVehicles()
    {
        return vehicles;
    }

    /**
     * Let the vehicles drive.
     * 
     * @param seconds The time, in seconds of the player.
     */
    public void update(double seconds)
    {
        if (way == null || way.isEmpty())
        {
            return;
        }
        for (int i = vehicles.size() - 1; i >= 0; i--)
        {
            final Vehicle vehicle = vehicles.get(i);
            final double step = seconds * PACE * rush.pace();
            vehicle.distance += vehicle.up ? step * getEase(vehicle.distance) : -step;
            if (vehicle.isOver())
            {
                vehicles.remove(i);
                spare.add(vehicle);
            }
        }
        nextUp -= seconds;
        if (nextUp <= 0)
        {
            nextUp = getInterval(rush.up());
            start(true);
        }
        nextDown -= seconds;
        if (nextDown <= 0)
        {
            nextDown = getInterval(rush.down());
            start(false);
        }
    }

    /**
     * Get how much a vehicle that goes up is slowed by the queue under the town.
     * 
     * @param distance Where it is, in meters.
     * @return The part of its speed that is left.
     */
    private double getEase(double distance)
    {
        final double town = way.getTown();
        return distance < town && distance > town * (1 - rush.queue()) ? SLOW : 1;
    }

    /**
     * Get the time before another vehicle.
     * 
     * @param flow The vehicles, 1 on a full road.
     * @return The time, in seconds.
     */
    private double getInterval(double flow)
    {
        return INTERVAL * (LEAST + (1 - LEAST) * 2 * random.nextDouble()) / (flow * rush.pace());
    }

    /**
     * Send a vehicle on the road.
     * 
     * @param up Whether it goes up.
     */
    private void start(boolean up)
    {
        final Vehicle vehicle = spare.isEmpty() ? new Vehicle() : spare.remove(spare.size() - 1);
        double low = 0;
        double high = way.getTown();
        if (rush.plough() && random.nextDouble() < PLOUGHS)
        {
            vehicle.row = PLOUGH;
            high = way.getEnd();
        }
        else if (random.nextDouble() < rush.shuttles())
        {
            vehicle.row = SHUTTLE;
            low = way.getValley();
            high = random.nextDouble() < rush.heights() ? way.getEnd() : high;
        }
        else if (random.nextDouble() < rush.coaches())
        {
            vehicle.row = COACH;
        }
        else
        {
            vehicle.row = random.nextInt(CARS);
            high = getGoal(random.nextDouble());
        }
        vehicle.up = up;
        vehicle.distance = up ? low : high;
        vehicle.end = up ? high : low;
        vehicles.add(vehicle);
    }

    /**
     * Get where a car parks.
     * 
     * @param drawn A number drawn from 0 to 1.
     * @return The distance, in meters.
     */
    private double getGoal(double drawn)
    {
        final double above = drawn < rush.valley() + rush.heights() ? way.getEnd() : way.getTown();
        return drawn < rush.valley() ? way.getValley() : above;
    }
}
