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
package com.b3dgs.snowcracy.snowmaking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.CannonMode;
import com.b3dgs.snowcracy.resort.CannonType;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.season.SeasonRules;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.weather.Sky;
import com.b3dgs.snowcracy.weather.Snowpack;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * Test {@link Snowmaking}, {@link SnowmakingRules} and {@link CannonType}.
 */
final class SnowmakingTest
{
    /** A cold day without wind. */
    private static final Weather COLD = new Weather(Sky.CLEAR, 2, 6, 0, 0.35, 10);
    /** A day too mild to make snow. */
    private static final Weather MILD = new Weather(Sky.WET, 22, 6, 0, 0.35, 10);
    /** A day of thaw. */
    private static final Weather WARM = new Weather(Sky.CLEAR, 30, 6, 0, 0.35, 10);
    /** A cold day with a strong wind. */
    private static final Weather WINDY = new Weather(Sky.CLEAR, 2, 6, 0, 0.35, 55);
    /** A day of December. */
    private static final GameDate DECEMBER = new GameDate(340);

    /** The ground. */
    private final Terrain terrain = TestArea.TERRAIN;
    /** The line of a run. */
    private final Path path = TestArea.create(Start.DEVELOPED).getEditor().getResort().runs().get(0).path();
    /** The rules. */
    private final SnowmakingRules rules = SeasonRules.load(Game.createResources()).snowmaking();
    /** The snow making. */
    private final Snowmaking snowmaking = rules.create(terrain);
    /** The snow that fell. */
    private final Snowpack snowpack = new Snowpack(terrain.getBase(), terrain.getSettings().maxHeight());

    /**
     * Create the test.
     */
    SnowmakingTest()
    {
        super();
    }

    /**
     * Create cannons along a part of the run.
     * 
     * @param type Their model.
     * @param mode Their mode.
     * @return The cannons.
     */
    private CannonLine create(CannonType type, CannonMode mode)
    {
        final int from = path.size() / 2;
        return new CannonLine(type, mode, path, from, type.isLine() ? path.size() * 3 / 4 : from);
    }

    /**
     * Let a day pass.
     * 
     * @param line The cannons.
     * @param weather The weather of the day.
     */
    private void pass(CannonLine line, Weather weather)
    {
        snowpack.update(weather);
        snowmaking.pass(List.of(line), any -> true, new Snowmaking.Day(DECEMBER, weather, snowpack));
    }

    /**
     * Get what cannons do in a day.
     * 
     * @param line The cannons.
     * @param weather The weather.
     * @param built Whether they are built.
     * @param date The date.
     * @return Their work.
     */
    private CannonWork plan(CannonLine line, Weather weather, boolean built, GameDate date)
    {
        snowmaking.plan(List.of(line), any -> built, new Snowmaking.Day(date, weather, snowpack));
        return snowmaking.getWork(0);
    }

    /**
     * Test that dry air is colder for the water than wet air.
     */
    @Test
    void testWetBulb()
    {
        assertTrue(rules.getWetBulb(0, Sky.CLEAR) < rules.getWetBulb(0, Sky.WET));
        assertEquals(-2.88, rules.getWetBulb(0, Sky.CLEAR), 0.01);
        assertTrue(rules.getWetBulb(-20, Sky.CLEAR) < -20);
    }

    /**
     * Test that a cannon gives more in the cold, and nothing over its limit.
     */
    @Test
    void testModels()
    {
        for (final CannonType type : CannonType.values())
        {
            final CannonType.Figures figures = type.getFigures();
            assertEquals(figures.mostWater(), type.getWater(-30));
            assertEquals(figures.leastWater(), type.getWater(figures.start()), 0.001);
            assertTrue(type.getWater(-8) >= type.getWater(-5));
        }
        assertEquals(0, CannonType.LANCE.getWater(-2.9));
        assertEquals(4, CannonType.SNOW_FACTORY.getWater(25));
    }

    /**
     * Test that the cannons make snow in the cold until there is enough, and count what they use.
     */
    @Test
    void testCold()
    {
        final CannonLine line = create(CannonType.FAN_GUN, CannonMode.AUTOMATIC);
        final CannonWork work = plan(line, COLD, true, DECEMBER);
        assertEquals(CannonStatus.WORKING, work.status());
        assertTrue(work.hours() > 0 && work.hours() < 24.001, () -> work.hours() + " h");

        pass(line, COLD);
        assertEquals(work.water(), snowmaking.getWater(), 0.001);
        assertEquals(work.energy(), snowmaking.getEnergy(), 0.001);
        final double first = snowmaking.getDepth(line, snowpack);
        assertTrue(first > 0);
        assertEquals(0, snowmaking.getDepth(path, 0), "The top of the run has no cannon");

        for (int i = 0; i < 20; i++)
        {
            pass(line, COLD);
        }
        assertEquals(rules.automaticDepth(), snowmaking.getDepth(line, snowpack), 2);
        assertEquals(CannonStatus.ENOUGH, plan(line, COLD, true, DECEMBER).status());
        assertEquals(CannonStatus.WORKING, plan(line.with(CannonMode.FULL), COLD, true, DECEMBER).status());

        snowmaking.report();
        assertEquals(0, snowmaking.getWater());
        assertEquals(0, snowmaking.getEnergy());
    }

    /**
     * Test that the volume of the snow is the one the water gives.
     */
    @Test
    void testVolume()
    {
        final CannonLine line = create(CannonType.LANCE, CannonMode.FULL);
        pass(line, COLD);
        double volume = 0;
        for (int i = 1; i < path.size(); i++)
        {
            final double depth = (snowmaking.getDepth(path, i) + snowmaking.getDepth(path, i - 1)) / 2;
            volume += depth / 100 * (path.getDistance(i) - path.getDistance(i - 1)) * rules.width();
        }
        assertEquals(rules.getSnow(snowmaking.getWater()), volume, volume / 100);
    }

    /**
     * Test that a thaw takes the snow made away.
     */
    @Test
    void testThaw()
    {
        final CannonLine line = create(CannonType.FAN_TOWER, CannonMode.FULL);
        pass(line, COLD);
        final double before = snowmaking.getDepth(line, snowpack);
        pass(line, WARM);
        assertTrue(snowmaking.getDepth(line, snowpack) < before);
    }

    /**
     * Test what stops the cannons, one after the other.
     */
    @Test
    void testStops()
    {
        final CannonLine line = create(CannonType.LANCE, CannonMode.AUTOMATIC);
        final GameDate summer = new GameDate(200);
        assertEquals(CannonStatus.PLANNED, plan(line, COLD, false, DECEMBER).status());
        assertEquals(CannonStatus.STOPPED, plan(line.with(CannonMode.STOPPED), COLD, true, DECEMBER).status());
        assertEquals(CannonStatus.RESTING, plan(line, COLD, true, summer).status());
        assertEquals(CannonStatus.WORKING, plan(line.with(CannonMode.FULL), COLD, true, summer).status());
        assertEquals(CannonStatus.WIND, plan(line, WINDY, true, DECEMBER).status());
        assertEquals(CannonStatus.MILD, plan(line, MILD, true, DECEMBER).status());
        assertEquals(0, plan(line, MILD, true, DECEMBER).water());
    }

    /**
     * Test that the factory works when it is too mild for the others, as long as they do it slowly.
     */
    @Test
    void testFactory()
    {
        final CannonLine line = create(CannonType.SNOW_FACTORY, CannonMode.AUTOMATIC);
        assertEquals(1, line.getCount());
        final CannonWork work = plan(line, MILD, true, DECEMBER);
        assertEquals(CannonStatus.WORKING, work.status());
        assertEquals(24, work.hours(), 0.001);
        assertEquals(24 * 180, work.energy(), 0.001);
        assertTrue(plan(create(CannonType.FAN_TOWER, CannonMode.AUTOMATIC), COLD, true, DECEMBER).water() > work.water());
    }
}
