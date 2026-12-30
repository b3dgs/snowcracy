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

import java.util.List;

/**
 * Makes the vehicles slow down in the turns, and stop behind each other and before the people who cross.
 */
final class Highway
{
    // CHECKSTYLE OFF: MagicNumber (distances in cells, a cell is 10 meters, and shares of the speed)
    /** The distance kept before something. */
    private static final double ROOM = 0.22;
    /** The width of what a vehicle takes of the street, on each side. */
    private static final double WIDTH = 0.14;
    /** The width in which people are waited for. */
    private static final double CROSSING = 0.17;
    /** The time after which it goes on, whatever is before it, in seconds. */
    private static final double PATIENCE = 7;
    /** The time during which it does so. */
    private static final double INSISTENCE = 2;
    /** The speed in a turn. */
    private static final double TURNING = 0.5;
    /** How far a turn is seen. */
    private static final double SIGHT = 0.5;
    /** The speed in the country. */
    private static final double COUNTRY = 1.7;
    /** The least speed that shows a direction. */
    private static final double STILL = 1e-6;
    /** How much alike two directions are for one to be before the other. */
    private static final double ALIKE = 0.3;
    // CHECKSTYLE ON: MagicNumber
    /** The values kept for each place. */
    private static final int VALUES = 5;
    /** The row of a place. */
    private static final int Y = 1;
    /** The direction along the columns. */
    private static final int TOWARD_X = 2;
    /** The direction along the rows. */
    private static final int TOWARD_Y = 3;
    /** Half the length of what is there. */
    private static final int HALF = 4;

    /** The place read. */
    private final Spot spot = new Spot();
    /** Where everything is: the vehicles, then the first one of each group of people. */
    private double[] places = new double[VALUES];
    /** The number of vehicles. */
    private int vehicles;
    /** The number of places. */
    private int count;

    /**
     * Create an empty street.
     */
    Highway()
    {
        super();
    }

    /**
     * Read where everything is.
     * 
     * @param driving The vehicles.
     * @param walking The people.
     */
    void read(List<Mover> driving, List<Mover> walking)
    {
        vehicles = driving.size();
        count = 0;
        if (places.length < (vehicles + walking.size()) * VALUES)
        {
            places = new double[(vehicles + walking.size()) * VALUES * 2];
        }
        for (int i = 0; i < vehicles; i++)
        {
            add(driving.get(i));
        }
        for (int i = 0; i < walking.size(); i++)
        {
            add(walking.get(i));
        }
    }

    /**
     * Read where something is.
     * 
     * @param mover What it is.
     */
    private void add(Mover mover)
    {
        mover.locate(0, spot);
        final double length = Math.max(STILL, Math.sqrt(spot.towardX * spot.towardX + spot.towardY * spot.towardY));
        final int index = count * VALUES;
        places[index] = spot.x;
        places[index + Y] = spot.y;
        places[index + TOWARD_X] = spot.towardX / length;
        places[index + TOWARD_Y] = spot.towardY / length;
        places[index + HALF] = mover.getRole().getLength() / 2;
        count++;
    }

    /**
     * Get how fast a vehicle can go.
     * 
     * @param streets The streets.
     * @param vehicle The vehicle.
     * @param index Its index in the ones read.
     * @param seconds The duration of the step, in seconds.
     * @return The speed, against its own, 0 to stop.
     */
    double getPace(Streets streets, Mover vehicle, int index, double seconds)
    {
        final double distance = vehicle.getDistance();
        final Route route = vehicle.getRoute();
        double pace = streets.isCountry(route.getColumn(distance), route.getRow(distance)) ? COUNTRY : 1;
        if (route.isTurn(distance) || route.isTurn(distance + SIGHT))
        {
            pace = TURNING;
        }
        if (!isBlocked(index))
        {
            vehicle.block(-1);
        }
        else
        {
            final double waited = vehicle.block(seconds);
            if (waited < PATIENCE)
            {
                pace = 0;
            }
            else if (waited > PATIENCE + INSISTENCE)
            {
                vehicle.block(-1);
            }
        }
        return pace;
    }

    /**
     * Tell whether something is before a vehicle.
     * 
     * @param index Its index.
     * @return <code>true</code> if it has to stop.
     */
    private boolean isBlocked(int index)
    {
        final int own = index * VALUES;
        for (int i = 0; i < count; i++)
        {
            final int other = i * VALUES;
            final boolean before = i < vehicles ? isBefore(own, other, WIDTH) && isAlike(own, other)
                                                : isBefore(own, other, CROSSING);
            if (before && i != index)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Tell whether something is just before a vehicle.
     * 
     * @param own The place of the vehicle.
     * @param other The place of what may be before it.
     * @param width How far aside it matters.
     * @return <code>true</code> if it is.
     */
    private boolean isBefore(int own, int other, double width)
    {
        final double x = places[other] - places[own];
        final double y = places[other + Y] - places[own + Y];
        final double ahead = x * places[own + TOWARD_X] + y * places[own + TOWARD_Y];
        final double aside = Math.abs(x * places[own + TOWARD_Y] - y * places[own + TOWARD_X]);
        final double reach = places[own + HALF] + places[other + HALF] + ROOM;
        return ahead > 0 && ahead < reach && aside < width;
    }

    /**
     * Tell whether two vehicles go more or less the same way: those that cross do not wait for each other.
     * 
     * @param first The place of the first one.
     * @param second The place of the second one.
     * @return <code>true</code> if they do.
     */
    private boolean isAlike(int first, int second)
    {
        return places[first + TOWARD_X] * places[second + TOWARD_X]
               + places[first + TOWARD_Y] * places[second + TOWARD_Y] > ALIKE;
    }
}
