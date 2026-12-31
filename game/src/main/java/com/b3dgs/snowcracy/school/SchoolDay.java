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

import java.util.EnumMap;
import java.util.Map;

/**
 * The school on a day: who looks for a lesson, who finds one, and where the classes go.
 */
public final class SchoolDay
{
    /** The ages. */
    private static final Age[] AGES = Age.values();

    /** Where the classes can go. */
    private final Ground ground;
    /** The most pupils in a class. */
    private final int most;
    /** The pupils of each course, by age. */
    private final Map<Course, int[]> classes = new EnumMap<>(Course.class);
    /** The people who look for a lesson. */
    private int wanted;
    /** The people who find one. */
    private int taught;

    /**
     * Create a day without pupils.
     * 
     * @param rules The rules of the school.
     * @param ground Where the classes can go.
     */
    public SchoolDay(SchoolRules rules, Ground ground)
    {
        super();
        this.ground = ground;
        most = rules.pupils();
    }

    /**
     * Count people who look for a lesson, once they know whether there is a place.
     * 
     * @param lessons What they learn.
     */
    public void add(Lessons lessons)
    {
        wanted += lessons.getPupils();
        if (lessons.isTaught())
        {
            taught += lessons.getPupils();
            final int[] pupils = classes.computeIfAbsent(lessons.getCourse(), course -> new int[AGES.length]);
            pupils[Age.CHILD.ordinal()] += lessons.getChildren();
            pupils[Age.ADULT.ordinal()] += lessons.getAdults();
        }
    }

    /**
     * Get where the classes can go.
     * 
     * @return The ground.
     */
    public Ground getGround()
    {
        return ground;
    }

    /**
     * Get who has a lesson.
     * 
     * @return The pupils.
     */
    public int getTaught()
    {
        return taught;
    }

    /**
     * Get who finds no place.
     * 
     * @return The people.
     */
    public int getMissing()
    {
        return wanted - taught;
    }

    /**
     * Count the classes, each with its instructor.
     * 
     * @return Their number.
     */
    public int countClasses()
    {
        int count = 0;
        for (final int[] pupils : classes.values())
        {
            for (final int people : pupils)
            {
                count += (people + most - 1) / most;
            }
        }
        return count;
    }

    /**
     * Find the first course whose pupils miss the runs they need.
     * 
     * @return The course, <code>null</code> if all have them.
     */
    public Course getStray()
    {
        for (final Course course : classes.keySet())
        {
            if (!ground.isFor(course))
            {
                return course;
            }
        }
        return null;
    }

    /**
     * Tell whether a moving carpet would help pupils of the day.
     * 
     * @return <code>true</code> if some learn the first steps without any.
     */
    public boolean isCarpetMissed()
    {
        return !ground.carpet() && classes.keySet().stream().anyMatch(course -> course.getGrade()
                                                                               == Course.FIRST_SLIDES.getGrade());
    }
}
