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
package com.b3dgs.snowcracy.school;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.season.SeasonRules;

/**
 * Test {@link Lessons}, {@link SchoolDay} and {@link BadgeBook}.
 */
final class SchoolTest
{
    /** The rules of the game. */
    private static final SchoolRules RULES = SeasonRules.load(Game.createResources()).visitors().school();
    /** A resort with every grade, without a carpet. */
    private static final Ground WHOLE = new Ground(EnumSet.allOf(Grade.class), false);
    /** A resort with every grade and a carpet. */
    private static final Ground CARPET = new Ground(EnumSet.allOf(Grade.class), true);

    /**
     * Count the days of lessons before the next badge.
     * 
     * @param course The course.
     * @param ground Where the classes go.
     * @return The days.
     */
    private static int count(Course course, Ground ground)
    {
        final Lessons lessons = new Lessons(2, 0, course);
        lessons.setTaught(true);
        int days = 1;
        while (lessons.learn(RULES, ground) == null)
        {
            days++;
        }
        assertEquals(course, lessons.getBadge());
        assertEquals(course.getNext(), lessons.getCourse());
        return days;
    }

    /**
     * Test that each course leads to the next one, and that each badge has its own name for each age.
     */
    @Test
    void testCourses()
    {
        final Set<String> keys = new HashSet<>();
        Course course = Course.FIRST_SLIDES;
        while (course != null)
        {
            for (final Age age : Age.values())
            {
                keys.add(course.getKey(age));
            }
            assertEquals((int) RULES.getDays(course), count(course, WHOLE));
            course = course.getNext();
        }
        assertEquals(Course.values().length * Age.values().length, keys.size());
    }

    /**
     * Test that beginners learn faster beside a moving carpet, and the others not.
     */
    @Test
    void testCarpet()
    {
        assertEquals(2, count(Course.FIRST_SLIDES, CARPET));
        assertEquals(3, count(Course.FIRST_TURNS, CARPET));
        assertEquals(count(Course.LONG_TURNS, WHOLE), count(Course.LONG_TURNS, CARPET));
        assertEquals(2, count(Course.FIRST_SLIDES, new Ground(Set.of(), true)), "The carpet is enough");
    }

    /**
     * Test that a course without its runs takes twice the time.
     */
    @Test
    void testElsewhere()
    {
        final Ground small = new Ground(Set.of(Grade.GREEN), false);
        assertEquals(3, count(Course.FIRST_SLIDES, small));
        assertEquals(12, count(Course.STEEP_RUNS, small));
    }

    /**
     * Test that nothing is learnt without a class, nor after the last badge.
     */
    @Test
    void testLearn()
    {
        final Lessons lessons = new Lessons(0, 1, Course.STEEP_RUNS);
        assertNull(lessons.learn(RULES, WHOLE));
        assertEquals(0, lessons.getProgress(RULES));
        lessons.setTaught(true);
        assertNull(lessons.learn(RULES, WHOLE));
        assertEquals(1 / RULES.getDays(Course.STEEP_RUNS), lessons.getProgress(RULES));
        while (lessons.getCourse() != null)
        {
            lessons.learn(RULES, WHOLE);
        }
        assertEquals(0, lessons.getPupils());
        assertEquals(1, lessons.getAdults());
        assertEquals(Course.STEEP_RUNS, lessons.getBadge());
        assertEquals(1, lessons.getProgress(RULES));
        assertNull(lessons.learn(RULES, WHOLE));
        assertEquals(0, Lessons.none().getPupils());
    }

    /**
     * Test the classes of a day: one more every eight pupils, by course and by age.
     */
    @Test
    void testDay()
    {
        final SchoolDay day = new SchoolDay(RULES, new Ground(Set.of(Grade.GREEN), false));
        assertNull(day.getStray());
        assertFalse(day.isCarpetMissed());
        for (int i = 0; i < 3; i++)
        {
            final Lessons lessons = new Lessons(3, 1, Course.FIRST_SLIDES);
            lessons.setTaught(true);
            day.add(lessons);
        }
        assertEquals(12, day.getTaught());
        assertEquals(3, day.countClasses(), "9 children in two classes, 3 adults in one");
        assertNull(day.getStray());
        assertTrue(day.isCarpetMissed());

        final Lessons harder = new Lessons(0, 2, Course.FAST_TURNS);
        harder.setTaught(true);
        day.add(harder);
        assertEquals(Course.FAST_TURNS, day.getStray());
        day.add(new Lessons(4, 0, Course.FIRST_SLIDES));
        assertEquals(4, day.getMissing());
        assertEquals(14, day.getTaught());
    }

    /**
     * Test that the badges are counted apart by course, by age and by equipment, and that each winter starts anew.
     */
    @Test
    void testBadges()
    {
        final BadgeBook book = new BadgeBook();
        book.add(Course.FIRST_SLIDES, Age.CHILD, false, 3);
        book.add(Course.FIRST_SLIDES, Age.CHILD, true, 2);
        book.add(Course.FIRST_SLIDES, Age.ADULT, false, 1);
        assertEquals(3, book.get(Course.FIRST_SLIDES, Age.CHILD, false));
        assertEquals(2, book.get(Course.FIRST_SLIDES, Age.CHILD, true));
        assertEquals(0, book.get(Course.FIRST_TURNS, Age.CHILD, false));
        assertEquals(6, book.count());
        book.start();
        assertEquals(0, book.count());
        assertEquals(6, book.getTotal());
    }
}
