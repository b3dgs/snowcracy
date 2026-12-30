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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.town.Cell;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.town.TownGround;
import com.b3dgs.snowcracy.town.TownRules;
import com.b3dgs.snowcracy.weather.Sky;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * Test the traffic and the people of the town.
 */
final class TownLifeTest
{
    /** The duration of a step, in seconds. */
    private static final double STEP = 1.0 / 60;

    /** The town. */
    private final TownEditor town = new TownEditor(38, TownRules.load(Game.createResources()), 1);
    /** The moment. */
    private final Moment moment = new Moment();
    /** Its life. */
    private final TownLife life = new TownLife();

    /**
     * Create the test.
     */
    TownLifeTest()
    {
        super();
        moment.set(2000, 4000, true);
        setWeather(Sky.CLEAR, -5, 30);
    }

    /**
     * Set the weather.
     * 
     * @param sky The sky.
     * @param temperature The temperature.
     * @param snow The snow in the streets.
     */
    private void setWeather(Sky sky, double temperature, double snow)
    {
        moment.set(new Weather(sky, temperature, 0, sky.isWet() ? 10 : 0, 0, 0), 0, snow);
    }

    /**
     * Let the time pass.
     * 
     * @param seconds The seconds.
     */
    private void live(int seconds)
    {
        for (int i = 0; i < seconds * 60; i++)
        {
            life.update(town, moment, STEP);
        }
    }

    /**
     * Get what is in the streets at an hour.
     * 
     * @param hour The hour.
     * @return The groups of people, then the vehicles.
     */
    private int[] count(double hour)
    {
        moment.set(hour, true, 1);
        life.clear();
        live(1);
        return new int[]
        {
            life.getWalkers().size(), life.getVehicles().size()
        };
    }

    /**
     * Test that the town is full as soon as it is seen, less at night but never empty, and with the visitors.
     */
    @Test
    void testHours()
    {
        final int[] morning = count(9);
        final int[] night = count(3);
        assertTrue(morning[0] > 30, () -> morning[0] + " groups");
        assertTrue(morning[1] > 10, () -> morning[1] + " vehicles");
        assertTrue(night[0] >= 1 && night[0] < morning[0] / 5, () -> night[0] + " groups at night");
        assertTrue(night[1] >= 1 && night[1] < morning[1] / 3, () -> night[1] + " vehicles at night");

        setWeather(Sky.STORM, -5, 30);
        assertTrue(count(9)[0] < morning[0] / 2);
        setWeather(Sky.CLEAR, -5, 30);
        moment.set(0, 1140, false);
        final int[] quiet = count(9);
        assertTrue(quiet[0] > 2 && quiet[0] < morning[0] / 2, () -> quiet[0] + " groups without visitors");
    }

    /**
     * Test that all stay on the streets that are built, move little by little, and arrive.
     */
    @Test
    void testStreets()
    {
        moment.set(10, true, 1);
        live(1);
        final Spot spot = new Spot();
        final Spot after = new Spot();
        final List<Mover> first = new ArrayList<>(life.getWalkers());
        for (int i = 0; i < 60 * 60; i++)
        {
            final List<Mover> movers = new ArrayList<>(life.getVehicles());
            movers.addAll(life.getWalkers());
            final double[] places = new double[movers.size() * 2];
            for (int j = 0; j < movers.size(); j++)
            {
                movers.get(j).locate(0, spot);
                places[j * 2] = spot.getX();
                places[j * 2 + 1] = spot.getY();
            }
            life.update(town, moment, STEP);
            for (int j = 0; j < movers.size(); j++)
            {
                final Mover mover = movers.get(j);
                mover.locate(0, after);
                assertTrue(Math.hypot(after.getX() - places[j * 2], after.getY() - places[j * 2 + 1]) < 0.1);
                if (mover.getAlpha(0) >= 1)
                {
                    assertTrue(town.getPlan().isRoad((int) after.getX(), (int) after.getY()));
                }
            }
        }
        first.removeAll(life.getWalkers());
        assertTrue(first.size() > 10, () -> first.size() + " arrived");
    }

    /**
     * Test that the vehicles stay behind each other: two of them hardly ever are at the same place.
     */
    @Test
    void testQueue()
    {
        moment.set(17, true, 1);
        live(1);
        final Spot one = new Spot();
        final Spot two = new Spot();
        int close = 0;
        int all = 0;
        for (int i = 0; i < 120; i++)
        {
            live(1);
            final List<Mover> vehicles = life.getVehicles();
            for (int j = 0; j < vehicles.size() * vehicles.size(); j++)
            {
                final Mover first = vehicles.get(j / vehicles.size());
                final Mover second = vehicles.get(j % vehicles.size());
                first.locate(0, one);
                second.locate(0, two);
                final double way = one.getTowardX() * two.getTowardX() + one.getTowardY() * two.getTowardY();
                if (first != second && way > 0 && first.getAlpha(0) >= 1 && second.getAlpha(0) >= 1)
                {
                    all++;
                    close += Math.hypot(one.getX() - two.getX(), one.getY() - two.getY()) < 0.3 ? 1 : 0;
                }
            }
        }
        final double share = (double) close / all;
        assertTrue(share < 0.01, () -> "Too close: " + share);
    }

    /**
     * Get what is seen for some time.
     * 
     * @return The vehicles.
     */
    private Set<Role> look()
    {
        final Set<Role> seen = EnumSet.noneOf(Role.class);
        life.clear();
        for (int i = 0; i < 90; i++)
        {
            live(1);
            life.getVehicles().forEach(vehicle -> seen.add(vehicle.getRole()));
        }
        return seen;
    }

    /**
     * Test that the vehicles follow the season: the sleigh and the plough on the snow, bikes and tractors without.
     */
    @Test
    void testSeasons()
    {
        moment.set(8, true, 1);
        final Set<Role> winter = look();
        assertTrue(winter.containsAll(EnumSet.of(Role.CAR, Role.VAN, Role.SHUTTLE, Role.COACH, Role.PLOUGH, Role.SLEIGH)),
                   winter::toString);
        assertFalse(winter.contains(Role.BIKE) || winter.contains(Role.TRACTOR), winter::toString);
        setWeather(Sky.CLEAR, 20, 0);
        final Set<Role> summer = look();
        assertTrue(summer.containsAll(EnumSet.of(Role.CAR, Role.BIKE, Role.TRACTOR)), summer::toString);
        assertFalse(summer.contains(Role.PLOUGH) || summer.contains(Role.SLEIGH), summer::toString);
    }

    /**
     * Test what people wear: skis when the lifts run, umbrellas under the rain, summer clothes when it is warm.
     */
    @Test
    void testLooks()
    {
        moment.set(9, true, 1);
        live(1);
        assertTrue(life.getWalkers().stream().anyMatch(people -> isLook(people, Look.SKIER)));
        assertTrue(life.getWalkers().stream().noneMatch(people -> isLook(people, Look.UMBRELLA)));
        moment.set(2000, 4000, false);
        setWeather(Sky.WET, 9, 0);
        life.clear();
        live(1);
        assertTrue(life.getWalkers().stream().noneMatch(people -> isLook(people, Look.SKIER)));
        assertTrue(life.getWalkers().stream().anyMatch(people -> isLook(people, Look.UMBRELLA)));
        setWeather(Sky.CLEAR, 22, 0);
        life.clear();
        live(1);
        assertTrue(life.getWalkers().stream().anyMatch(people -> isLook(people, Look.SUMMER)));
        assertTrue(life.getWalkers().stream().noneMatch(people -> isLook(people, Look.WINTER)));
    }

    /**
     * Tell whether the first one of a group has a look.
     * 
     * @param people The group.
     * @param look The look.
     * @return <code>true</code> if it has.
     */
    private static boolean isLook(Mover people, Look look)
    {
        for (int i = 0; i < Look.ROWS; i++)
        {
            if (look.getRow(i) == people.getLook(0))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Test that nothing moves while the time is stopped, and that those of a street taken away leave.
     */
    @Test
    void testStop()
    {
        moment.set(10, true, 1);
        live(5);
        moment.set(10, true, 0);
        final double clock = life.getClock();
        final double[] before = life.getWalkers().stream().mapToDouble(Mover::getDistance).toArray();
        live(2);
        assertEquals(clock, life.getClock());
        assertArrayEquals(before,
                                                           life.getWalkers()
                                                               .stream()
                                                               .mapToDouble(Mover::getDistance)
                                                               .toArray());
    }

    /**
     * Test that the crowd goes away when the evening passes fast.
     */
    @Test
    void testRetire()
    {
        moment.set(17, true, 2.8);
        live(3);
        final int evening = life.getWalkers().size();
        moment.set(3, true, 2.8);
        live(20);
        assertTrue(life.getWalkers().size() < evening / 3);
    }

    /**
     * Test the ways: they join two doors by the streets, and turn back at the end of the one of a stop.
     */
    @Test
    void testRoute()
    {
        final Streets streets = new Streets(town);
        final RandomSource random = new RandomSource(3);
        final Streets.Door gate = streets.getGate(random, null);
        final Streets.Door other = streets.getGate(random, gate);
        assertEquals(TownGround.SIZE - 1, Math.abs(gate.streetY() - other.streetY()));
        final Route route = new Route();
        assertTrue(Garage.link(streets, gate, other, route));
        assertEquals(TownGround.SIZE, route.getLength());
        assertTrue(route.isOn(streets));
        assertFalse(Garage.link(streets, null, other, route));
        assertNotNull(streets.getDoor(random, Places.LIFTS));

        route.clear(false);
        for (final int tx : new int[]
        {
            0, 1, 2, 1, 0
        })
        {
            route.add(tx, 5);
        }
        route.end(false);
        final Spot spot = new Spot();
        route.locate(1.5, 0.1, spot);
        assertEquals(2.42, spot.getX(), 0.01);
        assertEquals(5.5, spot.getY(), 0.01);
        route.locate(2, 0.1, spot);
        assertEquals(new Cell(2, 5), new Cell((int) Math.round(spot.getX()), (int) spot.getY()));
        assertEquals(5.6, spot.getY(), 0.01);
        assertTrue(spot.getTowardX() < 0);
    }
}
