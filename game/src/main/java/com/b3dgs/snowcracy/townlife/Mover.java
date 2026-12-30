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

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * Something that goes through the streets: a vehicle, or people who walk together one behind the other.
 */
public final class Mover
{
    /** The most people who walk together. */
    static final int MOST = 6;
    /** The distance between two of them, in cells. */
    private static final double GAP = 0.1;
    /** How far from the line one of them walks, in cells. */
    private static final double BESIDE = 0.035;
    /** The distance to appear or to go in a building, in cells. */
    private static final double FADE = 0.3;
    /** How fast it brakes and starts, in shares of what is left per second. */
    private static final double REACTION = 4;
    /** The time to vanish, in seconds. */
    private static final double VANISH = 0.6;

    /** The way. */
    private final Route route = new Route();
    /** What it is. */
    private final Role role;
    /** The rows of the pictures of those who walk together, or the one of the vehicle. */
    private final int[] looks = new int[MOST];
    /** The number of people, 1 for a vehicle. */
    private int count;
    /** The distance from the start, in cells. */
    private double distance;
    /** The place on the street, in cells. */
    private double side;
    /** How fast it goes, against its usual speed. */
    private double pace = 1;
    /** The speed, in cells per second. */
    private double speed;
    /** The time left at the stop, in seconds. */
    private double waiting;
    /** The time spent behind something, in seconds. */
    private double blocked;
    /** The time left before it is gone, in seconds, 0 when it stays. */
    private double leaving;

    /**
     * Create something that does not move yet.
     * 
     * @param role What it is.
     */
    Mover(Role role)
    {
        super();
        this.role = role;
        side = role.getSide();
    }

    /**
     * Add somebody, or the picture of the vehicle.
     * 
     * @param look The row of its picture.
     */
    void add(int look)
    {
        looks[count] = look;
        count++;
    }

    /**
     * Set how it goes.
     * 
     * @param left Whether it is on the left side of the street.
     * @param quickness How fast it goes, against the usual speed.
     * @param rest The time to spend at the stop, in seconds.
     */
    void set(boolean left, double quickness, double rest)
    {
        side = left ? -role.getSide() : role.getSide();
        pace = quickness;
        waiting = rest;
        speed = role.getSpeed() * quickness;
    }

    /**
     * Go farther.
     * 
     * @param seconds The duration of the step, in seconds.
     * @param wanted The speed wanted, against its own, 0 to stop.
     * @return <code>true</code> when it just came to its stop.
     */
    boolean move(double seconds, double wanted)
    {
        final double target = wanted * pace * role.getSpeed();
        speed += (target - speed) * Math.min(1, REACTION * seconds);
        final double before = distance;
        distance += speed * seconds;
        if (leaving > 0)
        {
            leaving = Math.max(Double.MIN_VALUE, leaving - seconds);
        }
        final double stop = route.getStop();
        if (stop > 0 && waiting > 0 && distance >= stop)
        {
            distance = stop;
            speed = 0;
            waiting -= seconds;
            return before < stop;
        }
        return false;
    }

    /**
     * Go away, wherever it is.
     */
    void leave()
    {
        if (leaving <= 0)
        {
            leaving = VANISH;
        }
    }

    /**
     * Tell whether it is gone.
     * 
     * @return <code>true</code> once it is where it went.
     */
    boolean isOver()
    {
        return distance >= route.getLength() + (count - 1) * GAP || leaving > 0 && leaving <= Double.MIN_VALUE;
    }

    /**
     * Put it somewhere on its way.
     * 
     * @param share The part of the way passed, from 0 to 1.
     */
    void skip(double share)
    {
        distance = share * route.getLength();
        if (distance > route.getStop())
        {
            waiting = 0;
        }
    }

    /**
     * Count the time spent behind something.
     * 
     * @param seconds The duration of the step, less than 0 to forget.
     * @return The time, in seconds.
     */
    double block(double seconds)
    {
        blocked = seconds < 0 ? 0 : blocked + seconds;
        return blocked;
    }

    /**
     * Find where somebody is.
     * 
     * @param index Its index, 0 for the first one or for the vehicle.
     * @param spot Takes the place.
     */
    public void locate(int index, Spot spot)
    {
        double aside = 0;
        if (count > 1)
        {
            aside = index % 2 == 0 ? BESIDE : -BESIDE;
        }
        route.locate(Math.max(0, distance - index * GAP), side + aside, spot);
    }

    /**
     * Get how opaque somebody is.
     * 
     * @param index Its index, 0 for the first one or for the vehicle.
     * @return From 0 to 1.
     */
    public double getAlpha(int index)
    {
        final double place = distance - index * GAP;
        final double left = route.getLength() - place;
        final double shown = Maths.clamp(Math.min(place, left) / FADE, 0, 1);
        return leaving > 0 ? shown * leaving / VANISH : shown;
    }

    /**
     * Get what it is.
     * 
     * @return The role.
     */
    public Role getRole()
    {
        return role;
    }

    /**
     * Get how many walk together.
     * 
     * @return The people, 1 for a vehicle.
     */
    public int getCount()
    {
        return count;
    }

    /**
     * Get the picture of somebody.
     * 
     * @param index Its index, 0 for the first one or for the vehicle.
     * @return The row of the picture.
     */
    public int getLook(int index)
    {
        return looks[index];
    }

    /**
     * Get what it has done of its way.
     * 
     * @return The distance, in cells.
     */
    public double getDistance()
    {
        return distance;
    }

    /**
     * Get the way.
     * 
     * @return The route, to be filled before it moves.
     */
    Route getRoute()
    {
        return route;
    }
}
