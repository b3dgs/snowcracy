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

import java.util.Set;

import com.b3dgs.snowcracy.resort.Grade;

/**
 * Where the classes can go today.
 * 
 * @param grades The grades of the runs that are open.
 * @param carpet Whether a moving carpet is open.
 */
public record Ground(Set<Grade> grades, boolean carpet)
{
    /** Nothing is open. */
    static final Ground NONE = new Ground(Set.of(), false);

    /**
     * Create the ground.
     */
    public Ground
    {
        grades = Set.copyOf(grades);
    }

    /**
     * Tell whether a course has the runs it needs.
     * 
     * @param course The course.
     * @return <code>true</code> if it does. The first steps can also be made beside a moving carpet.
     */
    public boolean isFor(Course course)
    {
        return grades.contains(course.getGrade()) || isEased(course);
    }

    /**
     * Tell whether a moving carpet makes a course easier.
     * 
     * @param course The course.
     * @return <code>true</code> if it does.
     */
    boolean isEased(Course course)
    {
        return carpet && course.getGrade() == Grade.GREEN;
    }
}
