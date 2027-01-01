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
package com.b3dgs.snowcracy.operation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.avalanche.DangerLevel;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.maintenance.Maintenance;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.RunProfile;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.season.SeasonRules;
import com.b3dgs.snowcracy.staff.Team;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.weather.Sky;
import com.b3dgs.snowcracy.weather.SnowDay;
import com.b3dgs.snowcracy.weather.SnowQuality;
import com.b3dgs.snowcracy.weather.Snowpack;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * Test {@link Operation} and {@link Works}.
 */
final class OperationTest
{
    /** The rules of the game. */
    private static final SeasonRules RULES = SeasonRules.load(Game.createResources());
    /** A cold day without wind. */
    private static final Weather FINE = new Weather(Sky.CLEAR, 0, 6, 0, 0.35, 10);

    /** The ground. */
    private final Terrain terrain = TestArea.TERRAIN;
    /** The resort. */
    private final Resort resort = TestArea.create(Start.DEVELOPED).getEditor().getResort();
    /** What is built. */
    private final Works works = new Works(SeasonRules.load(Game.createResources()).works());
    /** What is open. */
    private final Operation operation = new Operation(terrain,
                                                      RULES.operation(),
                                                      works,
                                                      RULES.snowmaking().create(terrain),
                                                      new Maintenance(RULES.maintenance(), 1, 146));
    /** The snow. */
    private final Snowpack snowpack = new Snowpack(terrain.getBase(), terrain.getSettings().maxHeight());

    /**
     * Create the test.
     */
    OperationTest()
    {
        super();
    }

    /**
     * Let snow fall.
     * 
     * @param sea The temperature at the level of the sea.
     */
    private void snow(double sea)
    {
        for (int i = 0; i < 5; i++)
        {
            snowpack.update(new Weather(Sky.WET, sea, 6, 40, 0.35, 10));
        }
    }

    /**
     * Test that nothing is open before it is built, in summer or without snow.
     */
    @Test
    void testClosed()
    {
        assertTrue(works.isEmpty());
        operation.update(resort, true, FINE, snowpack);
        assertEquals(Status.PLANNED, operation.getLift(0));
        assertEquals(Status.PLANNED, operation.getRun(0));

        works.build(resort);
        assertFalse(works.isEmpty());
        operation.update(resort, false, FINE, snowpack);
        assertEquals(Status.SEASON, operation.getLift(0));
        assertEquals(Status.SEASON, operation.getRun(0));

        operation.update(resort, true, FINE, snowpack);
        assertEquals(0, operation.countRuns());
        assertEquals(0, operation.countLifts(), "A lift that leads to no open run stays closed");
        assertEquals(Status.SNOW, operation.getRun(0));
        assertEquals(0, operation.getDepth(0));
    }

    /**
     * Test that all is open with much snow and no wind.
     */
    @Test
    void testOpen()
    {
        works.build(resort);
        snow(0);
        operation.update(resort, true, FINE, snowpack);

        assertEquals(resort.runs().size(), operation.countRuns());
        assertEquals(resort.lifts().size(), operation.countLifts());
        assertTrue(operation.getDepth(0) >= operation.getRules().runDepth());
    }

    /**
     * Test that a strong wind closes the lifts, and with them the runs that nothing else leads to.
     */
    @Test
    void testWind()
    {
        works.build(resort);
        snow(0);
        operation.update(resort, true, new Weather(Sky.STORM, 0, 6, 20, 0.35, 200), snowpack);

        assertEquals(0, operation.countLifts());
        assertEquals(0, operation.countRuns());
        assertEquals(Status.WIND, operation.getLift(0));
        assertEquals(Status.LINK, operation.getRun(0));
    }

    /**
     * Test that with snow only high up, a part of the runs is closed and each one that is open is reached.
     */
    @Test
    void testPart()
    {
        works.build(resort);
        snow(11);
        operation.update(resort, true, FINE, snowpack);

        assertTrue(operation.countRuns() < resort.runs().size());
        for (int i = 0; i < resort.runs().size(); i++)
        {
            if (operation.getRun(i) == Status.OPEN)
            {
                assertTrue(operation.countLifts() > 0);
            }
        }
        boolean gondola = false;
        for (int i = 0; i < resort.lifts().size(); i++)
        {
            gondola |= operation.getLift(i) == Status.OPEN && resort.lifts().get(i).type() == LiftType.GONDOLA;
        }
        assertEquals(operation.countRuns() > 0, gondola, "Only a gondola brings skiers down over the bare ground");
    }

    /**
     * Test that a lift or a run is kept closed whoever opens the others, and opens again once asked.
     */
    @Test
    void testOrders()
    {
        works.build(resort);
        snow(0);
        final Orders orders = operation.getOrders();
        for (final Automation automation : Automation.values())
        {
            assertTrue(orders.isAutomatic(automation));
        }
        orders.setRun(resort.runs().get(0), Order.CLOSED);
        operation.update(resort, true, FINE, snowpack);
        assertEquals(Status.ORDER, operation.getRun(0));
        orders.setRun(resort.runs().get(0), Order.AUTOMATIC);
        operation.update(resort, true, FINE, snowpack);
        assertEquals(Status.OPEN, operation.getRun(0));
        assertEquals(Status.OPEN, operation.getLift(0));
        for (final Lift lift : resort.lifts())
        {
            orders.setLift(resort, lift, Order.CLOSED);
        }
        operation.update(resort, true, FINE, snowpack);
        assertEquals(0, operation.countLifts());
        assertEquals(0, operation.countRuns());
        assertEquals(Status.ORDER, operation.getLift(0));
        orders.setLift(resort, resort.lifts().get(0), Order.AUTOMATIC);
        assertEquals(Order.AUTOMATIC, orders.getLift(resort, resort.lifts().get(0)));

        resort.lifts().forEach(lift -> orders.setLift(resort, lift, Order.AUTOMATIC));
        operation.update(resort, true, FINE, snowpack);
        assertEquals(resort.lifts().size(), operation.countLifts());
    }

    /**
     * Test that ice closes the runs too steep for the skiers of their level and only these, unless the player says no.
     */
    @Test
    void testDanger()
    {
        works.build(resort);
        snow(0);
        snow(0);
        final OperationRules rules = operation.getRules();
        final SnowDay ice = freeze();
        operation.setSnowDay(ice);
        operation.update(resort, true, FINE, snowpack);
        int closed = 0;
        for (int i = 0; i < resort.runs().size(); i++)
        {
            final Run run = resort.runs().get(i);
            final boolean steep = run.profile().steepestSlope() > rules.getIcySlope(run.grade());
            final boolean icy = countIce(i, ice) >= rules.icyShare() * (ice.getClosing() - SnowDay.FIRST);
            assertEquals(steep && icy, operation.isDangerous(i));
            assertEquals(steep && icy, operation.getRun(i) == Status.DANGER);
            closed += steep && icy ? 1 : 0;
        }
        assertTrue(closed > 0);
        assertTrue(operation.countRuns() > 0);

        final Orders orders = operation.getOrders();
        orders.toggle(Automation.SAFETY);
        operation.update(resort, true, FINE, snowpack);
        assertEquals(resort.runs().size(), operation.countRuns());
        assertTrue(IntStream.range(0, resort.runs().size()).filter(operation::isDangerous).allMatch(operation::isRough));

        orders.toggle(Automation.SAFETY);
        orders.toggle(Automation.OPENING);
        resort.runs().forEach(run -> orders.setRun(run, Order.OPEN));
        operation.update(resort, true, FINE, snowpack);
        assertEquals(resort.runs().size(), operation.countRuns(), "The player opens them anyway");
    }

    /**
     * Test that frozen ruts close the steep runs the player does not groom, as ice does, on a day without sun.
     */
    @Test
    void testRuts()
    {
        works.build(resort);
        snow(0);
        for (int i = 0; i < 12; i++)
        {
            snowpack.update(new Weather(Sky.CLEAR, -8, 6, 0, 0.35, 10));
        }
        operation.setSnowDay(new SnowDay(snowpack,
                                         new Weather(Sky.WET, -8, 6, 0, 0.35, 10),
                                         new GameDate(75),
                                         17));
        operation.update(resort, true, FINE, snowpack);
        assertEquals(resort.runs().size(), operation.countRuns());

        final Orders orders = operation.getOrders();
        orders.toggle(Automation.GROOMING);
        resort.runs().forEach(orders::toggleGrooming);
        operation.update(resort, true, FINE, snowpack);
        assertTrue(operation.countRuns() < resort.runs().size());
        for (int i = 0; i < resort.runs().size(); i++)
        {
            final boolean route = resort.runs().get(i).grade().isRoute();
            assertFalse(route && operation.getRun(i) == Status.DANGER, "Nobody grooms a ski route");
        }
    }

    /**
     * Thaw the snow, then let it freeze.
     * 
     * @return The cold day after.
     */
    private SnowDay freeze()
    {
        for (int i = 0; i < 4; i++)
        {
            snowpack.update(new Weather(Sky.CLEAR, 16, 6, 0, 0.35, 10));
        }
        final Weather cold = new Weather(Sky.CLEAR, 5, 6, 0, 0.35, 10);
        return new SnowDay(snowpack, cold, new GameDate(75), 17);
    }

    /**
     * Count the hours of ice on a run.
     * 
     * @param index The index of the run.
     * @param snow The snow.
     * @return The hours.
     */
    private long countIce(int index, SnowDay snow)
    {
        return IntStream.range(SnowDay.FIRST, snow.getClosing())
                        .filter(hour -> operation.getQuality(index, snow, hour) == SnowQuality.ICY)
                        .count();
    }

    /**
     * Test that the player opens a run with less snow than the game, but not without snow, and that it is then rough.
     */
    @Test
    void testOpenEarly()
    {
        works.build(resort);
        operation.getOrders().toggle(Automation.OPENING);
        resort.runs().forEach(run -> operation.getOrders().setRun(run, Order.OPEN));
        operation.update(resort, true, FINE, snowpack);
        assertEquals(Status.SNOW, operation.getRun(0));
        assertEquals(RULES.operation().orderDepth(), operation.getNeeded(0));

        for (int i = 0; i < 50 && operation.getDepth(0) < RULES.operation().orderDepth(); i++)
        {
            snowpack.update(new Weather(Sky.WET, 0, 6, 5, 0.35, 10));
            operation.update(resort, true, FINE, snowpack);
        }
        assertTrue(operation.getDepth(0) < RULES.operation().runDepth());
        assertNotEquals(Status.SNOW, operation.getRun(0));
        assertTrue(operation.isRough(0));
        operation.getOrders().toggle(Automation.OPENING);
        operation.update(resort, true, FINE, snowpack);
        assertEquals(Status.SNOW, operation.getRun(0));
        assertEquals(RULES.operation().runDepth(), operation.getNeeded(0));
    }

    /**
     * Test that a run is groomed unless the player says no.
     */
    @Test
    void testGrooming()
    {
        works.build(resort);
        snow(0);
        operation.update(resort, true, FINE, snowpack);
        final Orders orders = operation.getOrders();
        orders.toggleGrooming(resort.runs().get(0));
        assertFalse(operation.isRough(0));
        orders.toggle(Automation.GROOMING);
        assertTrue(operation.isRough(0));
        assertFalse(operation.isRough(1));
        orders.toggleGrooming(resort.runs().get(0));
        assertFalse(operation.isRough(0));
    }

    /**
     * Test that without enough people the least useful lifts close first, and that what stays open is still reached.
     */
    @Test
    void testStaff()
    {
        works.build(resort);
        snow(0);
        operation.update(resort, true, FINE, snowpack);
        assertEquals(0, operation.countUnstaffed());
        final int lifts = operation.countLifts();
        final int all = resort.lifts().stream().mapToInt(lift -> RULES.staff().getCrew(lift.type())).sum();

        int last = lifts;
        for (int crew = all - 1; crew >= 0; crew -= 10)
        {
            operation.setTeam(new Team(RULES.staff(), crew, 500));
            operation.update(resort, true, FINE, snowpack);
            int used = 0;
            for (int i = 0; i < lifts; i++)
            {
                final boolean open = operation.getLift(i) == Status.OPEN;
                used += open ? RULES.staff().getCrew(resort.lifts().get(i).type()) : 0;
            }
            assertTrue(used <= crew);
            assertTrue(operation.countUnstaffed() > 0);
            assertTrue(operation.countLifts() <= last);
            assertEquals(operation.countLifts() > 0, operation.countRuns() > 0);
            last = operation.countLifts();
        }
        assertEquals(1, lifts - countAfter(all - 1), "One lift is enough to free one person");

        operation.setTeam(Team.WHOLE);
        operation.update(resort, true, FINE, snowpack);
        assertEquals(lifts, operation.countLifts());
    }

    /**
     * Count the open lifts with a crew.
     * 
     * @param crew The people.
     * @return The count.
     */
    private int countAfter(int crew)
    {
        operation.setTeam(new Team(RULES.staff(), crew, 500));
        operation.update(resort, true, FINE, snowpack);
        return operation.countLifts();
    }

    /**
     * Test that too few drivers groom the easiest runs first, and that nobody grooms without any.
     */
    @Test
    void testDrivers()
    {
        works.build(resort);
        snow(0);
        operation.setTeam(new Team(RULES.staff(), 1000, 2 * RULES.staff().reach()));
        operation.update(resort, true, FINE, snowpack);
        assertEquals(resort.runs().size(), operation.countRuns());
        double groomed = 0;
        Grade hardest = Grade.GREEN;
        Grade easiest = Grade.BLACK;
        for (int i = 0; i < resort.runs().size(); i++)
        {
            final Run run = resort.runs().get(i);
            final boolean route = run.grade().isRoute();
            assertEquals(operation.getCare().isForgotten(i), operation.isRough(i));
            assertEquals(route || operation.getCare().isForgotten(i), !operation.getCare().isGroomed(i));
            if (operation.getCare().isForgotten(i))
            {
                hardest = run.grade().compareTo(hardest) > 0 ? run.grade() : hardest;
            }
            else if (!route)
            {
                groomed += run.profile().length() / 1000;
                easiest = run.grade().compareTo(easiest) < 0 ? run.grade() : easiest;
            }
        }
        assertTrue(groomed > 0 && groomed <= 2 * RULES.staff().reach());
        assertTrue(easiest.compareTo(hardest) < 0);

        operation.setTeam(new Team(RULES.staff(), 1000, 0));
        operation.update(resort, true, FINE, snowpack);
        assertTrue(operation.getCare().isForgotten(0));
        assertEquals(resort.runs().size(), operation.countRuns(), "A rough run is open");
    }

    /**
     * Get the resort with its first runs made ski routes.
     * 
     * @param slope The slope of the steepest part of each one, in percent.
     * @return The resort.
     */
    private Resort route(double... slope)
    {
        final List<Run> runs = new ArrayList<>(resort.runs());
        for (int i = 0; i < slope.length; i++)
        {
            final Run run = runs.get(i);
            final RunProfile old = run.profile();
            runs.set(i, new Run(run.name(),
                                Grade.ROUTE,
                                run.start(),
                                run.end(),
                                run.path(),
                                new RunProfile(old.length(), old.drop(), old.averageSlope(), slope[i], old.climb())));
        }
        return new Resort(resort.name(),
                          resort.stations(),
                          resort.lifts(),
                          runs,
                          resort.services(),
                          resort.town(),
                          resort.peaks(),
                          resort.cannons());
    }

    /**
     * Test that a ski route closes when the danger of avalanches is high, and a steep one a level before, even when the
     * player opens it.
     */
    @Test
    void testRouteDanger()
    {
        final double steep = RULES.operation().routeSteep();
        final Resort marked = route(steep - 1, steep);
        works.build(marked);
        snow(0);
        operation.getOrders().toggle(Automation.OPENING);
        marked.runs().forEach(run -> operation.getOrders().setRun(run, Order.OPEN));
        for (final DangerLevel level : DangerLevel.values())
        {
            operation.setDanger(level, run -> false);
            operation.update(marked, true, FINE, snowpack);
            assertEquals(level.isAtLeast(DangerLevel.HIGH) ? Status.AVALANCHE : Status.OPEN,
                         operation.getRun(0),
                         level.name());
            assertEquals(level.isAtLeast(DangerLevel.CONSIDERABLE) ? Status.AVALANCHE : Status.OPEN,
                         operation.getRun(1),
                         level.name());
            assertNotEquals(Status.AVALANCHE, operation.getRun(2), "The groomed runs are secured");
        }
    }

    /**
     * Test that a ski route kept safe by a blasting line stays open whatever the danger, and not the others.
     */
    @Test
    void testShield()
    {
        final double steep = RULES.operation().routeSteep();
        final Resort marked = route(steep, steep);
        works.build(marked);
        snow(0);
        final Run safe = marked.runs().get(0);
        final DangerLevel highest = DangerLevel.values()[DangerLevel.values().length - 1];
        operation.setDanger(highest, safe::equals);
        operation.update(marked, true, FINE, snowpack);
        assertEquals(Status.OPEN, operation.getRun(0));
        assertEquals(Status.AVALANCHE, operation.getRun(1));

        operation.getOrders().setRun(safe, Order.CLOSED);
        operation.update(marked, true, FINE, snowpack);
        assertEquals(Status.ORDER, operation.getRun(0), "The player keeps it closed");
        operation.getOrders().setRun(safe, Order.AUTOMATIC);

        operation.setDanger(highest, run -> false);
        operation.update(marked, true, FINE, snowpack);
        assertEquals(Status.AVALANCHE, operation.getRun(0));
    }

    /**
     * Test that a ski route needs more snow, and that nobody grooms it.
     */
    @Test
    void testRouteSnow()
    {
        final Resort marked = route(40);
        works.build(marked);
        operation.update(marked, true, FINE, snowpack);
        for (int i = 0; i < 100 && operation.getDepth(0) < RULES.operation().runDepth(); i++)
        {
            snowpack.update(new Weather(Sky.WET, 0, 6, 5, 0.35, 10));
            operation.update(marked, true, FINE, snowpack);
        }
        assertEquals(Status.SNOW, operation.getRun(0));
        assertEquals(RULES.operation().routeDepth(), operation.getNeeded(0));

        snow(0);
        operation.update(marked, true, FINE, snowpack);
        assertEquals(Status.OPEN, operation.getRun(0));
        assertFalse(operation.getCare().isGroomed(0));
        assertFalse(operation.getCare().isForgotten(0), "It misses no driver");
        assertFalse(operation.isRough(0), "Its skiers look for this snow");
        final double groomed = operation.getCare().getGroomed();
        operation.update(resort, true, FINE, snowpack);
        assertEquals(Status.PLANNED, operation.getRun(0), "To make a run of it is one more work");
        works.build(resort);
        operation.update(resort, true, FINE, snowpack);
        assertEquals(groomed + operation.getCare().getWork(0, operation.getCare().getNightNeed(0)),
                     operation.getCare().getGroomed(),
                     1.0E-6);
    }

    /**
     * Test that the runs of a night are shared between the groomers, each run once, and that a steep or a snowy night
     * takes longer.
     */
    @Test
    void testShare()
    {
        works.build(resort);
        snow(0);
        operation.update(resort, true, FINE, snowpack);
        final SnowDay day = new SnowDay(snowpack, FINE, new GameDate(20), 17);
        final RunCare care = operation.getCare();
        assertTrue(care.share(day, 100, 0).isEmpty());
        final List<Shift> all = care.share(day, 1000, 4);
        assertEquals(4, all.size());
        final List<Integer> runs = all.stream().flatMap(shift -> shift.getRuns().stream()).sorted().toList();
        final long routes = resort.runs().stream().filter(run -> run.grade().isRoute()).count();
        assertEquals(operation.countRuns() - routes, runs.size(), "Nobody grooms the ski routes");
        assertEquals(runs.size(), runs.stream().distinct().count());
        final List<Shift> few = care.share(day, 20, 2);
        final double work = few.stream().mapToDouble(Shift::getWork).sum();
        assertTrue(work <= 20 && work > 10, "As much as they can: " + work);

        final GroomingRules rules = RULES.operation().grooming();
        assertEquals(10, 10 / rules.getWork(0.43, 20), 0.1, "A usual night");
        assertEquals(6, 10 / rules.getWork(1, 20), 0.1, "After a big snowfall");
        assertEquals(1.3, rules.getWork(0.4, 50) / rules.getWork(0.4, 20), 0.001, "On a steep run");
    }

    /**
     * Get what a whole day without any groomer makes of the first run.
     * 
     * @param weather The weather of the day.
     * @param dayOfYear The day of the year.
     * @return Its need at the end of the day, from a smooth run.
     */
    private double spoil(Weather weather, int dayOfYear)
    {
        final SnowDay day = new SnowDay(snowpack, weather, new GameDate(dayOfYear), 17);
        assertEquals(0, operation.getCare().getNeed(0, day, SnowDay.FIRST), "Groomed in the night");
        final double noon = operation.getCare().getNeed(0, day, 13);
        final double end = operation.getCare().getNeed(0, day, 17);
        assertTrue(noon > 0 && noon < end, "It comes little by little");
        assertEquals(end, operation.getCare().getNeed(0, day, 22));
        return end;
    }

    /**
     * Test that snow, rain, sun and heat make a run need the groomers a lot more than a cold grey day.
     */
    @Test
    void testNeed()
    {
        works.build(resort);
        snow(0);
        operation.update(resort, true, FINE, snowpack);
        final double quiet = spoil(new Weather(Sky.CLOUDY, 0, 6, 0, 0.35, 10), 15);
        assertEquals(Need.LOW, Need.of(quiet));
        assertEquals(Need.URGENT, Need.of(spoil(new Weather(Sky.WET, 0, 6, 12, 0.35, 10), 15)), "Snow");
        assertEquals(Need.URGENT, Need.of(spoil(new Weather(Sky.WET, 20, 6, 8, 0.35, 10), 15)), "Rain");
        assertTrue(spoil(new Weather(Sky.CLOUDY, 18, 6, 0, 0.35, 10), 15) > quiet + 0.2, "Heat");
        final double spring = spoil(new Weather(Sky.CLEAR, 0, 6, 0, 0.35, 10), 80);
        assertTrue(spring > quiet, "Sun");
        assertTrue(spring > spoil(new Weather(Sky.CLEAR, 0, 6, 0, 0.35, 10), 1), "The sun of March is stronger");
    }

    /**
     * Test that a run nobody grooms gets rough after some days, that the drivers then go there first, and that the needs
     * are in the saved game.
     */
    @Test
    void testCare()
    {
        works.build(resort);
        snow(0);
        operation.update(resort, true, FINE, snowpack);
        final SnowDay quiet = new SnowDay(snowpack, new Weather(Sky.CLOUDY, 0, 6, 0, 0.35, 10), new GameDate(15), 17);
        operation.getCare().endDay(quiet);
        operation.setTeam(new Team(RULES.staff(), 1000, 0));
        operation.update(resort, true, FINE, snowpack);
        assertTrue(operation.getCare().isForgotten(0));
        assertFalse(operation.isRough(0), "Still good after one day");
        final double once = operation.getCare().getNightNeed(0);
        operation.getCare().endDay(quiet);
        operation.getCare().endDay(quiet);
        operation.update(resort, true, FINE, snowpack);
        assertTrue(operation.getCare().getNightNeed(0) > once);
        assertTrue(operation.isRough(0));

        final StateWriter file = new StateWriter();
        operation.getCare().write(resort, file);
        final double kept = operation.getCare().getNightNeed(0);
        operation.getCare().endDay(quiet);
        operation.getCare()
                 .read(resort, new StateReader(new JsonReader().read(file.end(), "test").asObject()));
        assertEquals(kept, operation.getCare().getNightNeed(0), 1.0E-3);

        operation.setTeam(Team.WHOLE);
        operation.update(resort, true, FINE, snowpack);
        operation.getCare().endDay(quiet);
        int last = resort.runs().size() - 1;
        while (resort.runs().get(last).grade() != Grade.RED && resort.runs().get(last).grade() != Grade.BLACK)
        {
            last--;
        }
        operation.getOrders().toggle(Automation.GROOMING);
        operation.getOrders().toggleGrooming(resort.runs().get(last));
        for (int i = 0; i < 3; i++)
        {
            operation.update(resort, true, FINE, snowpack);
            operation.getCare().endDay(quiet);
        }
        operation.getOrders().toggle(Automation.GROOMING);
        final double work = operation.getCare().getWork(last, operation.getCare().getNightNeed(last));
        assertTrue(work > operation.getCare().getWork(last, 0));
        operation.setTeam(new Team(RULES.staff(), 1000, work));
        operation.update(resort, true, FINE, snowpack);
        assertTrue(operation.getCare().isGroomed(last), "Hard, but it needs it most");
        assertEquals(work, operation.getCare().getGroomed(), 1.0E-9);

        operation.update(resort, false, FINE, snowpack);
        operation.getCare().endDay(quiet);
        assertEquals(RULES.operation().grooming().start(), operation.getCare().getNightNeed(last), "Forgotten in summer");
    }
}
