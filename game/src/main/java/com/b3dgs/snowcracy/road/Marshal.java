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
package com.b3dgs.snowcracy.road;

/**
 * Sends the cars of a morning where there is a place: up to the resort as long as the road is fluid, then to the
 * valley, then up again in the queue.
 */
final class Marshal
{
    /** The halvings to find how many turn back. */
    private static final int HALVINGS = 20;
    /** How many more people than the seats of the shuttles wait for one in the valley. */
    private static final double CROWDED = 1.5;
    /** The time lost when there are twice as many people as seats, in minutes. */
    private static final double WAIT = 60;
    /** The share of the snow of the road that slows a shuttle. */
    private static final double CHAINS = 0.5;

    /** What the road follows. */
    private final RoadRules rules;
    /** What the road has to bring up. */
    private final Morning morning;
    /** What the state of the road does. */
    private final StateRule state;
    /** The places in the valley. */
    private final int valleyPlaces;
    /** The places on the heights. */
    private final int heightPlaces;
    /** The shuttles there can be. */
    private final int fleet;
    /** Whether only the shuttles that are needed go out. */
    private final boolean automatic;
    /** Those who go up by car. */
    private double up;
    /** Those who stop in the valley. */
    private double valley;
    /** Those who come by coach. */
    private double coaches;
    /** The cars against those that go up without any queue. */
    private double load;
    /** The time lost on the road, in minutes. */
    private double delay;

    /**
     * Create the marshal.
     * 
     * @param rules What the road follows.
     * @param morning What the road has to bring up.
     * @param valleyPlaces The visitors whose cars the valley takes.
     * @param heightPlaces The visitors whose cars the heights take.
     * @param chosen The shuttles the player chose, negative to take those that are needed.
     */
    Marshal(RoadRules rules, Morning morning, int valleyPlaces, int heightPlaces, int chosen)
    {
        super();
        this.rules = rules;
        this.morning = morning;
        this.valleyPlaces = valleyPlaces;
        this.heightPlaces = heightPlaces;
        automatic = chosen < 0;
        fleet = automatic ? rules.shuttle().most() : chosen;
        state = rules.states().get(morning.state());
    }

    /**
     * Let the cars come.
     * 
     * @return What the morning was.
     */
    RoadDay open()
    {
        share();
        final double refused = Math.max(0, morning.day() - up - valley - coaches);
        final double back = turnBack();
        final double turned = back * (up + coaches);
        up -= back * up;
        coaches -= back * coaches;
        final double onHeights = getHeights();
        final double inTown = up - onHeights;
        final double riders = getRiders(inTown, onHeights);
        final double seats = rules.shuttle().getPeople();
        final int shuttles = automatic ? Math.min(fleet, (int) Math.ceil(riders / seats)) : fleet;
        final double wait = getWait(riders, shuttles * seats);
        return new RoadDay(morning.state(),
                           (int) Math.round(inTown),
                           (int) Math.round(valley),
                           (int) Math.round(onHeights),
                           (int) Math.round(coaches),
                           (int) Math.round(turned),
                           (int) Math.round(refused),
                           load,
                           delay,
                           getLost(riders, wait),
                           wait,
                           (int) Math.round(riders),
                           shuttles);
    }

    /**
     * Get those who go up to the car park on the heights: all when only its lift runs, those the town has no place
     * for when no lift is near it.
     * 
     * @return The people.
     */
    private double getHeights()
    {
        final double share;
        if (!morning.heights())
        {
            share = up - morning.parked();
        }
        else if (morning.low())
        {
            share = up * heightPlaces / Math.max(1.0, (double) morning.parked() + heightPlaces);
        }
        else
        {
            share = up;
        }
        final double least = Math.max(0, up - morning.parked());
        final double there = Math.min(share, heightPlaces);
        return Math.max(least, there);
    }

    /**
     * Get those who need a shuttle.
     * 
     * @param inTown Those who parked in the town.
     * @param onHeights Those who parked on the heights.
     * @return The people.
     */
    private double getRiders(double inTown, double onHeights)
    {
        final double lower = morning.low()
                                           ? inTown * morning.far() / Math.max(1, morning.parked())
                                           : inTown + coaches + morning.guests() + morning.arriving();
        return valley + lower + (morning.heights() ? 0 : onHeights);
    }

    /**
     * Send everybody somewhere.
     */
    private void share()
    {
        final TrafficRule traffic = rules.traffic();
        final double places = (double) morning.parked() + heightPlaces;
        coaches = Math.min(morning.coaches(), morning.day() * traffic.coaches());
        double left = morning.day() - coaches;
        final double free = getFlow() - morning.arriving() / traffic.people() - traffic.getCoachCars(coaches);
        up = Math.min(left, Math.min(places, Math.max(0, free) * traffic.people()));
        left -= up;
        valley = Math.min(left, Math.min(valleyPlaces, CROWDED * fleet * rules.shuttle().getPeople()));
        left -= valley;
        final double queued = Math.min(left, places - up);
        up += queued;
        left -= queued;
        coaches += Math.min(left, morning.coaches() - coaches);
    }

    /**
     * Get the cars that go up without any queue.
     * 
     * @return The cars.
     */
    private double getFlow()
    {
        return rules.traffic().cars() * state.flow();
    }

    /**
     * Find how many turn back: the more do, the shorter the queue is for the others.
     * 
     * @return Their share, from 0 to 1.
     */
    private double turnBack()
    {
        double least = 0;
        double most = 1;
        for (int i = 0; i < HALVINGS; i++)
        {
            final double share = (least + most) / 2;
            measure(share);
            if (rules.traffic().getTurningBack(delay) > share)
            {
                least = share;
            }
            else
            {
                most = share;
            }
        }
        // Nobody turns back on a fluid road, not even a millionth of them.
        measure(least);
        return least;
    }

    /**
     * Measure the queue.
     * 
     * @param back The share of the day visitors on the road who turn back.
     */
    private void measure(double back)
    {
        final TrafficRule traffic = rules.traffic();
        final double rides = valley / rules.shuttle().seats();
        final double cars = (morning.arriving() + (1 - back) * up) / traffic.people()
                            + traffic.getCoachCars((1 - back) * coaches)
                            + TrafficRule.getShuttleCars(rides);
        load = cars / getFlow();
        delay = traffic.getDelay(load, state.delay());
    }

    /**
     * Get the time those who take a shuttle wait for it.
     * 
     * @param riders Those who need a shuttle.
     * @param seats The people the shuttles take up.
     * @return The time, in minutes.
     */
    private static double getWait(double riders, double seats)
    {
        return riders > seats ? Math.min(WAIT, WAIT * (riders / Math.max(1, seats) - 1)) : 0;
    }

    /**
     * Get the time those who came today lost.
     * 
     * @param riders Those who need a shuttle.
     * @param wait The time they wait for it, in minutes.
     * @return The mean time, in minutes.
     */
    private double getLost(double riders, double wait)
    {
        final double queued = up + coaches + morning.arriving();
        final double all = queued + valley;
        final double ride = rules.shuttle().ride() + CHAINS * state.delay();
        return all > 0 ? (queued * delay + valley * ride + Math.min(all, riders) * wait) / all : 0;
    }
}
