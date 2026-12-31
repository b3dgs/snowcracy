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
package com.b3dgs.snowcracy.difficulty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.season.SeasonRules;
import com.b3dgs.snowcracy.town.StructureType;
import com.b3dgs.snowcracy.town.TownRules;
import com.b3dgs.snowcracy.weather.Sky;
import com.b3dgs.snowcracy.weather.WeatherSource;
import org.junit.jupiter.api.Test;

/**
 * Test {@link Difficulty} and the rules that follow it.
 */
final class DifficultyTest
{
    /** The rules of the usual game. */
    private static final SeasonRules RULES = SeasonRules.load(Game.createResources());
    /** Days long enough to compare two climates. */
    private static final int DAYS = 3 * GameDate.YEAR;

    /**
     * Get the rules with one weight changed.
     * 
     * @param weight The weight.
     * @param percent Its value.
     * @return The rules.
     */
    private static SeasonRules weigh(Weight weight, int percent)
    {
        return RULES.weigh(new Difficulty(Map.of(weight, Integer.valueOf(percent))));
    }

    /**
     * Count the days of a sky.
     * 
     * @param rules The rules.
     * @param sky The sky.
     * @return The days.
     */
    private static int count(SeasonRules rules, Sky sky)
    {
        final WeatherSource source = new WeatherSource(rules.climate(), 5, new GameDate(0));
        int days = 0;
        for (int i = 0; i < DAYS; i++)
        {
            days += source.get(0).sky() == sky ? 1 : 0;
            source.advance();
        }
        return days;
    }

    /**
     * Get the money of the first winter of a whole resort.
     * 
     * @param rules The rules.
     * @return The season, at the end of the winter.
     */
    private static Season play(SeasonRules rules)
    {
        final PisteMap map = TestArea.create(Start.DEVELOPED);
        final Season season = new Season(rules, map.getTerrain(), map.getEditor(), 1);
        final int last = season.getDate().number() + 150;
        while (season.getDate().number() < last)
        {
            if (season.isPaused())
            {
                season.togglePause();
            }
            season.update(0.25, true);
        }
        return season;
    }

    /**
     * Create the test.
     */
    DifficultyTest()
    {
        super();
    }

    /**
     * Test that the usual weights change nothing in the rules.
     */
    @Test
    void testUsual()
    {
        assertEquals(RULES, RULES.weigh(Difficulty.USUAL));
        for (final Weight weight : Weight.values())
        {
            assertEquals(1, Difficulty.USUAL.getFactor(weight));
            assertEquals(RULES, weigh(weight, Weight.USUAL));
        }
    }

    /**
     * Test that each weight changes the rules, at both ends, so that no slider is without effect.
     */
    @Test
    void testEachCounts()
    {
        for (final Weight weight : Weight.values())
        {
            for (final int percent : List.of(weight.getLeast(), weight.getMost()))
            {
                final SeasonRules rules = weigh(weight, percent);
                assertNotEquals(List.of(RULES.climate(),
                                        RULES.visitors(),
                                        RULES.prices(),
                                        RULES.maintenance(),
                                        RULES.staff(),
                                        RULES.road(),
                                        RULES.events()),
                                List.of(rules.climate(),
                                        rules.visitors(),
                                        rules.prices(),
                                        rules.maintenance(),
                                        rules.staff(),
                                        rules.road(),
                                        rules.events()),
                                weight.name());
            }
        }
    }

    /**
     * Test that the weights are brought back in their bounds, and saved.
     */
    @Test
    void testSave()
    {
        final Difficulty difficulty = new Difficulty(Map.of(Weight.CASH,
                                                            Integer.valueOf(5000),
                                                            Weight.STORMS,
                                                            Integer.valueOf(0)));
        assertEquals(Weight.CASH.getMost(), difficulty.getPercent(Weight.CASH));
        final StateWriter writer = new StateWriter();
        difficulty.write(writer);
        final byte[] data = writer.end();
        final StateReader reader = new StateReader(new JsonReader().read(data, "test").asObject());
        final Difficulty read = Difficulty.read(reader);
        assertEquals(difficulty, read);
        assertEquals(difficulty.hashCode(), read.hashCode());
        assertNotEquals(Difficulty.USUAL, read);
    }

    /**
     * Test the weather of the weights.
     */
    @Test
    void testWeather()
    {
        assertEquals(0, count(weigh(Weight.STORMS, 0), Sky.STORM));
        final int usual = count(RULES, Sky.STORM);
        assertTrue(count(weigh(Weight.STORMS, 300), Sky.STORM) > 2 * usual);
        final int fine = count(RULES, Sky.CLEAR);
        assertTrue(count(weigh(Weight.DROUGHTS, 300), Sky.CLEAR) > fine);
    }

    /**
     * Test that the price of the buildings also counts in the town.
     */
    @Test
    void testTown()
    {
        final TownRules dear = weigh(Weight.BUILDING, 200).town();
        assertEquals(2 * RULES.town().road(), dear.road());
        assertEquals(2 * RULES.town().getPrice(StructureType.HOTEL), dear.getPrice(StructureType.HOTEL));
    }

    /**
     * Test that the presets are between the bounds, that the balanced one is the usual game, and that the others are
     * really easier and harder over a winter.
     */
    @Test
    void testPresets()
    {
        assertEquals(Difficulty.USUAL, Preset.BALANCED.getDifficulty());
        for (final Preset preset : Preset.values())
        {
            for (final Weight weight : Weight.values())
            {
                assertEquals(weight.getPercent(preset), preset.getDifficulty().getPercent(weight), weight.name());
                assertEquals(0, weight.getPercent(preset) % Weight.STEP, weight.name());
            }
        }
        final Season relaxed = play(RULES.weigh(Preset.RELAXED.getDifficulty()));
        final Season usual = play(RULES);
        final Season realistic = play(RULES.weigh(Preset.REALISTIC.getDifficulty()));
        assertTrue(relaxed.getBudget().getCash() > usual.getBudget().getCash());
        assertTrue(usual.getBudget().getCash() > realistic.getBudget().getCash());
        final double opinion = usual.getReport().getAttendance().getSatisfaction();
        assertTrue(relaxed.getReport().getAttendance().getSatisfaction() > opinion);
        assertTrue(realistic.getReport().getAttendance().getSatisfaction() < opinion);
    }

    /**
     * Test the money and the opinions of the weights over a winter.
     */
    @Test
    void testWinter()
    {
        final Season usual = play(RULES);
        final long cash = usual.getBudget().getCash();
        assertTrue(play(weigh(Weight.RUNNING, 200)).getBudget().getCash() < cash);
        assertTrue(play(weigh(Weight.SPENDING, 200)).getBudget().getCash() > cash);
        assertTrue(play(weigh(Weight.CROWDS, 200)).getReport().getAttendance().getPeople()
                   > usual.getReport().getAttendance().getPeople());
        assertTrue(play(weigh(Weight.DEMANDS, 200)).getReport().getAttendance().getSatisfaction()
                   < usual.getReport().getAttendance().getSatisfaction());
        assertEquals(0, play(weigh(Weight.ACCIDENTS, 0)).getReport().getAttendance().getAccidents());
        assertEquals(0, play(weigh(Weight.BREAKDOWNS, 0)).getReport().getBreakdowns());
        assertTrue(play(weigh(Weight.BREAKDOWNS, 300)).getReport().getBreakdowns() > usual.getReport().getBreakdowns());
    }
}
