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

import java.util.Arrays;

import com.b3dgs.lionengine.RandomSource;

/**
 * Chooses the vehicles that drive and where they go, from the hour, the season and the weather.
 */
final class Garage
{
    // CHECKSTYLE OFF: MagicNumber (when each vehicle is seen, how often and for how long)
    /** The pictures of cars. */
    private static final int CARS = 6;
    /** The most shuttles that are added when the car parks need them. */
    private static final int SHUTTLES = 3;
    /** The snow for a sleigh, and against a cyclist, in centimeters. */
    private static final double SNOW = 5;
    /** The chance of a special vehicle instead of a car. */
    private static final double SPECIAL = 0.55;
    /** The chance of a car that only goes through the town. */
    private static final double THROUGH = 0.22;
    /** The hours of a day, a little more so that some come late. */
    private static final double DAY = 26;
    /** The time at a stop, in seconds. */
    private static final double STOP = 4;
    /** The least speed of a driver, against the usual one. */
    private static final double CALM = 0.85;
    /** What is added to it at most. */
    private static final double HURRY = 0.3;
    /** The vehicles that are not cars. */
    private static final Shift[] SHIFTS =
    {
        new Shift(Role.SHUTTLE, 2, 6, 24, 1, Ground.ANY),
        new Shift(Role.PLOUGH, 1, 0, 9, 0, Ground.SNOWY),
        new Shift(Role.SLEIGH, 2, 6, 21, 1, Ground.SNOWY),
        new Shift(Role.COACH, 2, 6, 21, 300, Ground.ANY),
        new Shift(Role.VAN, 3, 6, 16, 0, Ground.ANY),
        new Shift(Role.BIKE, 4, 6, 21, 0, Ground.DRY),
        new Shift(Role.TRACTOR, 1, 6, 21, 0, Ground.DRY)
    };
    // CHECKSTYLE ON: MagicNumber

    /** The random numbers. */
    private final RandomSource random;
    /** The number of each role that is on the way. */
    private final int[] driving = new int[Role.values().length];

    /**
     * Create the garage.
     * 
     * @param random The random numbers.
     */
    Garage(RandomSource random)
    {
        super();
        this.random = random;
    }

    /**
     * Forget the vehicles on the way.
     */
    void clear()
    {
        Arrays.fill(driving, 0);
    }

    /**
     * Count a vehicle.
     * 
     * @param role What it is.
     * @param change 1 when it starts, -1 when it is gone.
     */
    void count(Role role, int change)
    {
        driving[role.ordinal()] += change;
    }

    /**
     * Send a vehicle on its way.
     * 
     * @param streets The streets.
     * @param moment The moment.
     * @return The vehicle, <code>null</code> if there is no way.
     */
    Mover start(Streets streets, Moment moment)
    {
        final Role role = choose(moment);
        final Mover vehicle = new Mover(role);
        vehicle.add(role == Role.CAR ? random.nextInt(CARS) : getRow(role));
        vehicle.set(false, CALM + HURRY * random.nextDouble(), STOP);
        final Route route = vehicle.getRoute();
        final Places places = getPlaces(role);
        final boolean found = switch (role)
        {
            case SHUTTLE, COACH, PLOUGH -> stop(streets, places, route);
            case SLEIGH, BIKE -> link(streets,
                                      streets.getDoor(random, places),
                                      streets.getDoor(random, Places.ANY),
                                      route);
            case VAN -> drive(streets, places, moment, route);
            case TRACTOR -> pass(streets, route);
            default -> random.nextDouble() < THROUGH ? pass(streets, route) : drive(streets, places, moment, route);
        };
        return found ? vehicle : null;
    }

    /**
     * Get where a vehicle goes or starts.
     * 
     * @param role What it is.
     * @return The buildings.
     */
    private static Places getPlaces(Role role)
    {
        return switch (role)
        {
            case CAR -> Places.DRIVES;
            case VAN -> Places.DELIVERIES;
            case SHUTTLE, SLEIGH -> Places.LIFTS;
            case COACH -> Places.COACHES;
            case BIKE -> Places.HOMES;
            default -> Places.ANY;
        };
    }

    /**
     * Get the row of the picture of a vehicle.
     * 
     * @param role What it is.
     * @return The row in its own file.
     */
    private static int getRow(Role role)
    {
        return switch (role)
        {
            case VAN -> CARS;
            case BIKE -> CARS + 1;
            default -> role.ordinal() - Role.SHUTTLE.ordinal();
        };
    }

    /**
     * Choose a vehicle.
     * 
     * @param moment The moment.
     * @return What it is.
     */
    private Role choose(Moment moment)
    {
        if (random.nextDouble() < SPECIAL)
        {
            final Shift shift = SHIFTS[random.nextInt(SHIFTS.length)];
            if (driving[shift.role.ordinal()] < getMost(shift, moment) && shift.isOn(moment))
            {
                return shift.role;
            }
        }
        return Role.CAR;
    }

    /**
     * Get the most vehicles of a kind at once: more shuttles when the car parks away from the town need them.
     * 
     * @param shift When the vehicle is seen.
     * @param moment What the town lives now.
     * @return The most.
     */
    private static int getMost(Shift shift, Moment moment)
    {
        return shift.role == Role.SHUTTLE ? shift.most + Math.min(SHUTTLES, moment.getShuttles()) : shift.most;
    }

    /**
     * Go through the town.
     * 
     * @param streets The streets.
     * @param route Takes the way.
     * @return <code>false</code> if there is no way.
     */
    private boolean pass(Streets streets, Route route)
    {
        final Streets.Door from = streets.getGate(random, null);
        final Streets.Door to = streets.getGate(random, from);
        return from != to && link(streets, from, to, route);
    }

    /**
     * Come in the town and stay there, or leave it: more of them come in the morning.
     * 
     * @param streets The streets.
     * @param places Where it goes.
     * @param moment The moment.
     * @param route Takes the way.
     * @return <code>false</code> if there is no way.
     */
    private boolean drive(Streets streets, Places places, Moment moment, Route route)
    {
        final Streets.Door gate = streets.getGate(random, null);
        final Streets.Door door = streets.getDoor(random, places);
        final boolean coming = random.nextDouble() * DAY > moment.getHour();
        return coming ? link(streets, gate, door, route) : link(streets, door, gate, route);
    }

    /**
     * Join two places.
     * 
     * @param streets The streets.
     * @param from Where it comes from, <code>null</code> for nowhere.
     * @param to Where it goes, <code>null</code> for nowhere.
     * @param route Takes the way.
     * @return <code>false</code> if there is no way.
     */
    static boolean link(Streets streets, Streets.Door from, Streets.Door to, Route route)
    {
        if (from == null || to == null || from.tx() == to.tx() && from.ty() == to.ty())
        {
            return false;
        }
        route.clear(from.type() != null);
        route.add(from.tx(), from.ty());
        final boolean found = streets.find(from, to, route, false);
        route.add(to.tx(), to.ty());
        route.end(to.type() != null);
        return found;
    }

    /**
     * Come in the town, stop beside a building, then leave.
     * 
     * @param streets The streets.
     * @param places Where it stops.
     * @param route Takes the way.
     * @return <code>false</code> if there is no way.
     */
    private boolean stop(Streets streets, Places places, Route route)
    {
        final Streets.Door gate = streets.getGate(random, null);
        final Streets.Door door = streets.getDoor(random, places);
        if (gate == null || door == null)
        {
            return false;
        }
        route.clear(false);
        route.add(gate.tx(), gate.ty());
        final boolean in = streets.find(gate, door, route, false);
        route.addStop();
        final Streets.Door exit = streets.getGate(random, gate);
        final boolean out = streets.find(door, exit, route, true);
        route.add(exit.tx(), exit.ty());
        return in && out;
    }

    /** What a vehicle needs on the streets. */
    private enum Ground
    {
        /** Nothing. */
        ANY,
        /** Snow. */
        SNOWY,
        /** No snow and no rain. */
        DRY
    }

    /**
     * When a vehicle is seen.
     * 
     * @param role What it is.
     * @param most The most of them at once.
     * @param first The first hour.
     * @param last The last hour.
     * @param visitors The least visitors.
     * @param ground What it needs on the streets.
     */
    private record Shift(Role role, int most, double first, double last, int visitors, Ground ground)
    {
        /**
         * Tell whether the vehicle is seen.
         * 
         * @param moment The moment.
         * @return <code>true</code> if it is.
         */
        private boolean isOn(Moment moment)
        {
            // The plough works as long as it snows.
            final boolean called = role == Role.PLOUGH && moment.isSnowfall();
            final boolean hour = moment.getHour() >= first && moment.getHour() < last;
            return (called || hour) && moment.getVisitors() >= visitors && isGood(moment);
        }

        /**
         * Tell whether the streets suit.
         * 
         * @param moment The moment.
         * @return <code>true</code> if they do.
         */
        private boolean isGood(Moment moment)
        {
            final boolean snowy = moment.getSnow() > SNOW;
            return switch (ground)
            {
                case SNOWY -> snowy;
                case DRY -> !snowy && !moment.isRain();
                default -> true;
            };
        }
    }
}
