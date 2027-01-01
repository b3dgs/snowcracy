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
package com.b3dgs.snowcracy.visitors;

import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.school.Course;

/**
 * How well a party skis: the runs it likes, and how fast it goes down them.
 */
public enum SkiLevel
{
    // CHECKSTYLE OFF: MagicNumber (the figures of each level, from green runs to black ones and ski routes)
    /** Learns, and is afraid of steep runs. */
    BEGINNER("level.beginner", 2.5, 1, 0.45, 0.05, 0.005, 0.001),
    /** Skis on groomed runs. */
    INTERMEDIATE("level.intermediate", 4, 0.5, 1, 0.55, 0.05, 0.01),
    /** Skis nearly everywhere. */
    ADVANCED("level.advanced", 5.5, 0.25, 0.7, 1, 0.6, 0.7),
    /** Looks for the steepest runs. */
    EXPERT("level.expert", 6.5, 0.12, 0.4, 0.85, 1, 1);
    // CHECKSTYLE ON: MagicNumber

    /** The key of its name in the strings files. */
    private final String key;
    /** The speed down a run with its stops, in meters by second. */
    private final double speed;
    /** How much it likes the runs of each grade, from 0 to 1. */
    private final double[] tastes;

    /**
     * Create a level.
     * 
     * @param key The key of its name in the strings files.
     * @param speed The speed down a run with its stops, in meters by second.
     * @param tastes How much it likes the runs of each grade, from 0 to 1.
     */
    SkiLevel(String key, double speed, double... tastes)
    {
        this.key = key;
        this.speed = speed;
        this.tastes = tastes;
    }

    /**
     * Get the level of who ends a course.
     * 
     * @param badge The course.
     * @param before The level before it.
     * @return The level after it.
     */
    static SkiLevel getLevel(Course badge, SkiLevel before)
    {
        return switch (badge)
        {
            case FIRST_TURNS -> INTERMEDIATE;
            case FAST_TURNS -> ADVANCED;
            case STEEP_RUNS -> EXPERT;
            default -> before;
        };
    }

    /**
     * Get the key of its name.
     * 
     * @return The key in the strings files.
     */
    public String getKey()
    {
        return key;
    }

    /**
     * Get the speed down a run, with the stops on the way.
     * 
     * @return The speed, in meters by second.
     */
    public double getSpeed()
    {
        return speed;
    }

    /**
     * Get how much it likes a run.
     * 
     * @param grade The grade of the run.
     * @return From 0 to 1.
     */
    public double getTaste(Grade grade)
    {
        return tastes[grade.ordinal()];
    }

    /**
     * Get how much too hard a run is.
     * 
     * @param grade The grade of the run.
     * @return The grades above the one it masters, 0 for none. A ski route is as hard as a black run.
     */
    public int getExcess(Grade grade)
    {
        return Math.max(0, Math.min(grade.ordinal(), EXPERT.ordinal()) - ordinal());
    }
}
