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

import java.util.Locale;

import com.b3dgs.snowcracy.resort.Grade;

/**
 * What is learnt at the school, one after the other, on skis as on a snowboard. Each one ends with a badge.
 */
public enum Course
{
    /** To stand, to slide and to stop. */
    FIRST_SLIDES(Grade.GREEN),
    /** To turn on gentle runs. */
    FIRST_TURNS(Grade.GREEN),
    /** To link the turns down a whole run. */
    LONG_TURNS(Grade.BLUE),
    /** To turn at speed. */
    FAST_TURNS(Grade.RED),
    /** To go down the steepest runs. */
    STEEP_RUNS(Grade.BLACK);

    /** The runs where it is learnt. */
    private final Grade grade;

    /**
     * Create a course.
     * 
     * @param grade The runs where it is learnt.
     */
    Course(Grade grade)
    {
        this.grade = grade;
    }

    /**
     * Get the runs where it is learnt.
     * 
     * @return Their grade.
     */
    public Grade getGrade()
    {
        return grade;
    }

    /**
     * Get the course after it.
     * 
     * @return The next one, <code>null</code> after the last one.
     */
    public Course getNext()
    {
        return this == STEEP_RUNS ? null : values()[ordinal() + 1];
    }

    /**
     * Get the key of the name of its badge.
     * 
     * @param age Who learns.
     * @return The key in the strings files.
     */
    public String getKey(Age age)
    {
        return "badge." + age.name().toLowerCase(Locale.ENGLISH) + "_" + (ordinal() + 1);
    }
}
