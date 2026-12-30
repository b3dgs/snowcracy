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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.town.TownEditor;

/**
 * The traffic and the people in the streets. They follow the hour, the season, the weather and the number of visitors.
 * They move at the pace of real ones, even when a day is a few seconds. Nothing of the game depends on them.
 */
public final class TownLife
{
    // CHECKSTYLE OFF: MagicNumber (how many are seen, for the size of the town and the visitors)
    /** The groups on foot in the smallest town, at the best hour. */
    private static final double FEW_WALKERS = 5;
    /** The beds for one more. */
    private static final double WALKER_BEDS = 350;
    /** The visitors for one more. */
    private static final double WALKER_VISITORS = 45;
    /** The most groups on foot. */
    private static final double MOST_WALKERS = 85;
    /** The vehicles in the smallest town, at the best hour. */
    private static final double FEW_VEHICLES = 5;
    /** The beds for one more. */
    private static final double VEHICLE_BEDS = 900;
    /** The visitors for one more. */
    private static final double VEHICLE_VISITORS = 180;
    /** The most vehicles. */
    private static final double MOST_VEHICLES = 32;
    // CHECKSTYLE ON: MagicNumber
    /** The time between two departures, in seconds. */
    private static final double INTERVAL = 0.3;
    /** The haste from which those who are too many vanish, since the hours pass before they arrive. */
    private static final double QUICK = 1.9;
    /** How many more than wanted can stay. */
    private static final double MARGIN = 1.3;
    /** The groups who get off a coach. */
    private static final int COACH_PARTY = 3;
    /** The least speed of a walker, against the usual one. */
    private static final double CALM = 0.8;
    /** What is added to it at most. */
    private static final double HURRY = 0.45;

    /** The errands. */
    private static final Errand[] ERRANDS = Errand.values();

    /** The random numbers of what is seen only. */
    private final RandomSource random = new RandomSource(1);
    /** Who walks. */
    private final List<Mover> walkers = new ArrayList<>();
    /** What drives. */
    private final List<Mover> vehicles = new ArrayList<>();
    /** Makes the vehicles wait for each other. */
    private final Highway highway = new Highway();
    /** Dresses the people. */
    private final Wardrobe wardrobe = new Wardrobe(random);
    /** Chooses the vehicles. */
    private final Garage garage = new Garage(random);
    /** The town, <code>null</code> before the first one. */
    private TownEditor town;
    /** Its changes that are known. */
    private int changes;
    /** Its streets. */
    private Streets streets;
    /** The time since the last departure, in seconds. */
    private double idle;
    /** The groups that get off a coach. */
    private int passengers;
    /** The time of what moves without going anywhere, in seconds. */
    private double clock;

    /**
     * Create a town without anybody.
     */
    public TownLife()
    {
        super();
    }

    /**
     * Forget everybody: the town is filled again when it is seen again.
     */
    public void clear()
    {
        walkers.clear();
        vehicles.clear();
        garage.clear();
        passengers = 0;
        town = null;
    }

    /**
     * Follow the town and move everybody.
     * 
     * @param shown The town.
     * @param moment The moment.
     * @param seconds The duration of the step, in seconds.
     */
    public void update(TownEditor shown, Moment moment, double seconds)
    {
        if (town != shown)
        {
            clear();
            town = shown;
            open();
            fill(moment);
        }
        else if (changes != town.getChanges())
        {
            open();
        }
        final double step = seconds * moment.getHaste();
        if (step > 0)
        {
            clock += step;
            moveWalkers(step);
            moveVehicles(step);
            idle += step;
            if (idle >= INTERVAL)
            {
                idle = 0;
                start(moment);
                retire(moment);
            }
        }
    }

    /**
     * Read the streets again. Who is on one that is not there any more goes away.
     */
    private void open()
    {
        changes = town.getChanges();
        streets = new Streets(town);
        for (int i = 0; i < walkers.size(); i++)
        {
            checkWay(walkers.get(i));
        }
        for (int i = 0; i < vehicles.size(); i++)
        {
            checkWay(vehicles.get(i));
        }
    }

    /**
     * Make somebody leave whose street is not there any more.
     * 
     * @param mover Who it is.
     */
    private void checkWay(Mover mover)
    {
        if (!mover.getRoute().isOn(streets))
        {
            mover.leave();
        }
    }

    /**
     * Fill a town that is seen for the first time: everybody is already on the way.
     * 
     * @param moment The moment.
     */
    private void fill(Moment moment)
    {
        for (int i = (int) getWalkers(moment); i > 0; i--)
        {
            walk(moment);
        }
        for (int i = (int) getVehicles(moment); i > 0; i--)
        {
            drive(moment);
        }
        walkers.forEach(walker -> walker.skip(random.nextDouble()));
        vehicles.forEach(vehicle -> vehicle.skip(random.nextDouble()));
    }

    /**
     * Get the groups wanted on foot.
     * 
     * @param moment The moment.
     * @return The groups.
     */
    private static double getWalkers(Moment moment)
    {
        final double all = FEW_WALKERS + moment.getBeds() / WALKER_BEDS + moment.getVisitors() / WALKER_VISITORS;
        return Math.min(MOST_WALKERS, all) * Agenda.getWalking(moment);
    }

    /**
     * Get the vehicles wanted.
     * 
     * @param moment The moment.
     * @return The vehicles.
     */
    private static double getVehicles(Moment moment)
    {
        final double all = FEW_VEHICLES + moment.getBeds() / VEHICLE_BEDS + moment.getVisitors() / VEHICLE_VISITORS;
        return Math.min(MOST_VEHICLES, all) * Agenda.getDriving(moment);
    }

    /**
     * Send somebody on the way if there are not enough of them.
     * 
     * @param moment The moment.
     */
    private void start(Moment moment)
    {
        if (passengers > 0)
        {
            passengers--;
            final Errand errand = moment.isSkiing() ? Errand.SKI_DAY : Errand.VISIT;
            walk(moment, errand, streets.getDoor(random, Places.COACHES));
        }
        else if (walkers.size() < getWalkers(moment))
        {
            walk(moment);
        }
        if (vehicles.size() < getVehicles(moment))
        {
            drive(moment);
        }
    }

    /**
     * Make some vanish if there are too many of them for an hour that passes fast.
     * 
     * @param moment The moment.
     */
    private void retire(Moment moment)
    {
        if (moment.isDay() && moment.getHaste() > QUICK)
        {
            if (walkers.size() > getWalkers(moment) * MARGIN + 1)
            {
                walkers.get(random.nextInt(walkers.size())).leave();
            }
            if (vehicles.size() > getVehicles(moment) * MARGIN + 1)
            {
                vehicles.get(random.nextInt(vehicles.size())).leave();
            }
        }
    }

    /**
     * Send people on an errand.
     * 
     * @param moment The moment.
     */
    private void walk(Moment moment)
    {
        double sum = 0;
        Errand chosen = null;
        for (final Errand errand : ERRANDS)
        {
            final double weight = errand.getWeight(moment);
            sum += weight;
            if (weight > 0 && random.nextDouble() * sum < weight)
            {
                chosen = errand;
            }
        }
        if (chosen != null)
        {
            walk(moment, chosen, streets.getDoor(random, chosen.getFrom()));
        }
    }

    /**
     * Send people from a place.
     * 
     * @param moment The moment.
     * @param errand Why they walk.
     * @param from Where they start, <code>null</code> for nowhere.
     */
    private void walk(Moment moment, Errand errand, Streets.Door from)
    {
        final Mover people = new Mover(Role.WALKERS);
        if (Garage.link(streets, from, streets.getDoor(random, errand.getTo()), people.getRoute()))
        {
            wardrobe.dress(people, errand, moment);
            people.set(random.nextBoolean(), CALM + HURRY * random.nextDouble(), 0);
            walkers.add(people);
        }
    }

    /**
     * Send a vehicle.
     * 
     * @param moment The moment.
     */
    private void drive(Moment moment)
    {
        final Mover vehicle = garage.start(streets, moment);
        if (vehicle != null)
        {
            garage.count(vehicle.getRole(), 1);
            vehicles.add(vehicle);
        }
    }

    /**
     * Move the people.
     * 
     * @param seconds The duration of the step, in seconds.
     */
    private void moveWalkers(double seconds)
    {
        for (int i = walkers.size() - 1; i >= 0; i--)
        {
            walkers.get(i).move(seconds, 1);
            if (walkers.get(i).isOver())
            {
                walkers.remove(i);
            }
        }
    }

    /**
     * Move the vehicles.
     * 
     * @param seconds The duration of the step, in seconds.
     */
    private void moveVehicles(double seconds)
    {
        highway.read(vehicles, walkers);
        for (int i = vehicles.size() - 1; i >= 0; i--)
        {
            final Mover vehicle = vehicles.get(i);
            final boolean stopped = vehicle.move(seconds, highway.getPace(streets, vehicle, i, seconds));
            if (stopped && vehicle.getRole() == Role.COACH)
            {
                passengers += COACH_PARTY;
            }
            if (vehicle.isOver())
            {
                garage.count(vehicle.getRole(), -1);
                vehicles.remove(i);
                highway.read(vehicles, walkers);
            }
        }
    }

    /**
     * Get who walks.
     * 
     * @return The groups, not to be changed.
     */
    public List<Mover> getWalkers()
    {
        return walkers;
    }

    /**
     * Get what drives.
     * 
     * @return The vehicles, not to be changed.
     */
    public List<Mover> getVehicles()
    {
        return vehicles;
    }

    /**
     * Get the time of what moves without going anywhere. It stops with the time of the game.
     * 
     * @return The time, in seconds.
     */
    public double getClock()
    {
        return clock;
    }
}
