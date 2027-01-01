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
     * Test the speeds: a day in 24 minutes, a day in 24 seconds, a week in a second and a month in a second.
     */
    @Test
    void testPace()
    {
        final Pace pace = calendar.pace();
        assertEquals(24 * 60, 1 / pace.getDays(Pace.NORMAL), 0.001);
        assertEquals(24, 1 / pace.getDays(Pace.FAST), 0.001);
        assertEquals(7, pace.getDays(Pace.FLYING));
        assertEquals(30, pace.getDays(Pace.COUNT - 1));
        assertEquals(1, pace.getHaste(Pace.NORMAL));
        assertEquals(60, pace.getHaste(Pace.FAST), 1e-9);
        assertFalse(Pace.isFlying(Pace.FAST));
        assertTrue(Pace.isFlying(Pace.FLYING));
    }

    /**
     * Test that the hours all last as long, from nine in the morning.
     */
    @Test
    void testHours()
    {
        assertEquals(0, DayHours.getPassed(DayHours.OPENING));
        assertEquals(9 * 60, DayHours.getMinute(320));
        assertEquals(1, DayHours.getPassed(40));
        for (int hour = DayHours.OPENING; hour < DayHours.OPENING + DayHours.HOURS; hour++)
        {
            final double passed = DayHours.getPassed(hour);
            assertEquals((hour - DayHours.OPENING) / 24.0, passed, 1e-9);
            assertEquals(hour, DayHours.getHour(320 + passed));
            assertEquals(hour % 24 * 60, DayHours.getMinute(320 + passed));
        }
    }
}
