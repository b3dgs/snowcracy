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
package com.b3dgs.snowcracy.calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.season.SeasonRules;

/**
 * Test {@link GameDate}, {@link Period}, {@link Pace} and {@link Calendar}.
 */
final class CalendarTest
{
    /** The calendar of the game. */
    private final Calendar calendar = SeasonRules.load(Game.createResources()).calendar();

    /**
     * Create a date of the first year.
     * 
     * @param text The month and the day.
     * @return The date.
     */
    private static GameDate at(String text)
    {
        return new GameDate(GameDate.parse(text));
    }

    /**
     * Create the test.
     */
    CalendarTest()
    {
        super();
    }

    /**
     * Test the months, the days, the weeks and the years.
     */
    @Test
    void testDate()
    {
        assertEquals(0, GameDate.parse("01-01"));
        assertEquals(GameDate.YEAR - 1, GameDate.parse("12-31"));
        final GameDate last = at("12-31");
        assertEquals(12, last.getMonth());
        assertEquals(31, last.getDay());
        final GameDate next = last.plus(1);
        assertEquals(1, next.getMonth());
        assertEquals(1, next.getDay());
        assertEquals(last.getYear() + 1, next.getYear());
        assertEquals((last.getWeekday() + 1) % 7, next.getWeekday());
        assertEquals(3, at("02-28").plus(1).getMonth());
    }

    /**
     * Test a period over the end of the year, with its first and last days.
     */
    @Test
    void testPeriod()
    {
        final Period winter = calendar.winter();
        assertTrue(winter.isStart(at("12-01")));
        assertTrue(winter.contains(at("12-01")));
        assertTrue(winter.contains(at("01-01")));
        assertTrue(winter.contains(at("04-25")));
        assertFalse(winter.contains(at("04-26")));
        assertTrue(winter.isOver(at("04-26")));
        assertFalse(winter.contains(at("11-30")));
    }

    /**
     * Test that each day is in the winter or in the works, never in both.
     */
    @Test
    void testSeasons()
    {
        for (int i = 0; i < GameDate.YEAR; i++)
        {
            final GameDate date = new GameDate(i);
            assertTrue(calendar.winter().contains(date) ^ calendar.works().contains(date), "Day " + i);
        }
        assertEquals("holiday.christmas", calendar.getHoliday(at("12-25")).key());
        assertEquals("holiday.winter", calendar.getHoliday(at("02-15")).key());
        assertNull(calendar.getHoliday(at("01-20")));
    }

    /**
     * Test that each speed is faster than the one before, and that quiet days are the fastest.
     */
    @Test
    void testPace()
    {
        final Pace pace = calendar.pace();
        assertEquals(60, 7 / pace.getDays(0), 1, "A week of winter lasts about a minute");
        assertTrue(pace.getDays(1) > pace.getDays(0));
        assertTrue(pace.getDays(2) > pace.getDays(1));
        for (int i = 0; i < Pace.COUNT; i++)
        {
            assertTrue(pace.getQuietDays(i) > pace.getDays(2));
            assertEquals(pace.getDays(i), pace.getDays(Rhythm.SEASON, i));
        }
        assertEquals(Pace.COUNT, Pace.getCount(Rhythm.SEASON));
        assertEquals(Pace.DAY_COUNT, Pace.getCount(Rhythm.DAY));
        assertEquals(1, pace.getHaste(0));
        assertEquals(24 * 60, 1 / pace.getDays(Rhythm.DAY, 0), 0.001, "A day lasts 24 minutes");
        for (int i = 1; i < Pace.DAY_COUNT; i++)
        {
            assertEquals(2 * pace.getDays(Rhythm.DAY, i - 1), pace.getDays(Rhythm.DAY, i), 1e-9);
            assertEquals(2 * pace.getHaste(i - 1), pace.getHaste(i), 1e-9);
        }
        assertTrue(pace.getDays(Rhythm.DAY, Pace.DAY_COUNT - 1) < pace.getDays(0), "A day is slower than a season");
    }
}
