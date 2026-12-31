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

import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * What people who came together learn during their stay: they are in the same class.
 */
public final class Lessons
{
    /** The name in a saved game of: children. */
    private static final String CHILDREN_KEY = "children";
    /** The name in a saved game of: adults. */
    private static final String ADULTS_KEY = "adults";
    /** The name in a saved game of: course. */
    private static final String COURSE_KEY = "course";
    /** The name in a saved game of: learnt. */
    private static final String LEARNT_KEY = "learnt";
    /** The name in a saved game of: badge. */
    private static final String BADGE_KEY = "badge";
    /** What can miss once parts of days are added up. */
    private static final double NEAR = 1.0E-3;

    /** The children who learn. */
    private final int children;
    /** The adults who learn. */
    private final int adults;
    /** What they learn, <code>null</code> once they know it all. */
    private Course course;
    /** What their days of lessons counted for since the last badge. */
    private double learnt;
    /** The last badge of the stay, <code>null</code> before the first one. */
    private Course badge;
    /** Whether they are in a class today. */
    private boolean taught;

    /**
     * Create the lessons of a stay.
     * 
     * @param children The children who learn.
     * @param adults The adults who learn.
     * @param course The first course.
     */
    public Lessons(int children, int adults, Course course)
    {
        super();
        this.children = children;
        this.adults = adults;
        this.course = course;
    }

    /**
     * Create the lessons of people who take none.
     * 
     * @return The lessons.
     */
    public static Lessons none()
    {
        return new Lessons(0, 0, null);
    }

    /**
     * Read lessons from a saved game.
     * 
     * @param file What was written.
     * @return The lessons.
     * @throws IllegalArgumentException If they are not valid.
     */
    public static Lessons read(StateReader file)
    {
        final Lessons lessons = new Lessons(file.getInt(CHILDREN_KEY, 0), file.getInt(ADULTS_KEY, 0), null);
        if (file.has(COURSE_KEY))
        {
            lessons.course = file.getEnum(COURSE_KEY, Course.FIRST_SLIDES);
        }
        if (file.has(BADGE_KEY))
        {
            lessons.badge = file.getEnum(BADGE_KEY, Course.FIRST_SLIDES);
        }
        lessons.learnt = file.getDouble(LEARNT_KEY, 0);
        return lessons;
    }

    /**
     * Write the lessons for a saved game.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        file.put(CHILDREN_KEY, children);
        file.put(ADULTS_KEY, adults);
        file.put(LEARNT_KEY, learnt);
        if (course != null)
        {
            file.put(COURSE_KEY, course);
        }
        if (badge != null)
        {
            file.put(BADGE_KEY, badge);
        }
    }

    /**
     * Get the children who learn.
     * 
     * @return Their number.
     */
    public int getChildren()
    {
        return children;
    }

    /**
     * Get the adults who learn.
     * 
     * @return Their number.
     */
    public int getAdults()
    {
        return adults;
    }

    /**
     * Get those who learn.
     * 
     * @return Their number, 0 for nobody and once they know it all.
     */
    public int getPupils()
    {
        return course == null ? 0 : children + adults;
    }

    /**
     * Get whose badge to show for all of them.
     * 
     * @return The children first.
     */
    public Age getAge()
    {
        return children > 0 ? Age.CHILD : Age.ADULT;
    }

    /**
     * Get what they learn.
     * 
     * @return The course, <code>null</code> without any.
     */
    public Course getCourse()
    {
        return course;
    }

    /**
     * Get the last badge of the stay.
     * 
     * @return The course it ends, <code>null</code> before the first one.
     */
    public Course getBadge()
    {
        return badge;
    }

    /**
     * Give them a place in a class today, or none.
     * 
     * @param found Whether they have one.
     */
    public void setTaught(boolean found)
    {
        taught = found;
    }

    /**
     * Tell whether they are in a class today.
     * 
     * @return <code>true</code> if they are.
     */
    public boolean isTaught()
    {
        return taught;
    }

    /**
     * End a day of lessons.
     * 
     * @param rules How long they learn.
     * @param ground Where the classes went.
     * @return The course they end with a badge today, <code>null</code> for none.
     */
    public Course learn(SchoolRules rules, Ground ground)
    {
        final boolean learning = taught && course != null;
        learnt += learning ? rules.getPace(course, ground) : 0;
        if (!learning || learnt + NEAR < rules.getDays(course))
        {
            return null;
        }
        badge = course;
        course = course.getNext();
        learnt = 0;
        return badge;
    }

    /**
     * Get how far the next badge is.
     * 
     * @param rules How long they learn.
     * @return From 0 to 1, 1 once they know it all.
     */
    public double getProgress(SchoolRules rules)
    {
        return course == null ? 1 : learnt / rules.getDays(course);
    }
}
