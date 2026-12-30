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

/**
 * What goes through the streets.
 */
public enum Role
{
    // CHECKSTYLE OFF: MagicNumber (the speed in meters per second, the place on the street and the length in meters)
    /** People on foot, one or several. */
    WALKERS(2, 2.9, 0.6),
    /** A car. */
    CAR(8, 0.95, 4),
    /** A delivery van. */
    VAN(7.5, 0.95, 4.8),
    /** A cyclist. */
    BIKE(5, 1.4, 1.8),
    /** The shuttle bus of the resort. */
    SHUTTLE(7, 0.95, 7.5),
    /** A coach. */
    COACH(7, 0.95, 9.5),
    /** The snow plough. */
    PLOUGH(5, 0.95, 6.5),
    /** The horse and its sleigh. */
    SLEIGH(3, 0.95, 6),
    /** The tractor of a farmer. */
    TRACTOR(5, 0.95, 6.5);
    // CHECKSTYLE ON: MagicNumber

    /** The meters of a cell. */
    static final double CELL = 10;

    /** The speed, in cells per second. */
    private final double speed;
    /** How far on the right of the middle of the street, in cells. */
    private final double side;
    /** The length, in cells. */
    private final double length;

    /**
     * Create the role.
     * 
     * @param speed The speed, in meters per second.
     * @param side How far from the middle of the street, in meters.
     * @param length The length, in meters.
     */
    Role(double speed, double side, double length)
    {
        this.speed = speed / CELL;
        this.side = side / CELL;
        this.length = length / CELL;
    }

    /**
     * Get the speed.
     * 
     * @return The speed, in cells per second.
     */
    double getSpeed()
    {
        return speed;
    }

    /**
     * Get the place on the street.
     * 
     * @return How far from its middle, in cells.
     */
    double getSide()
    {
        return side;
    }

    /**
     * Get the length.
     * 
     * @return The length, in cells.
     */
    public double getLength()
    {
        return length;
    }
}
