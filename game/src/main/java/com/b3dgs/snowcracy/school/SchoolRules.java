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
import java.util.Locale;
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * How long the pupils learn.
 * 
 * @param days The days of lessons before the badge of each course.
 * @param carpet What a day of the first courses counts for with a moving carpet, 1 without.
 * @param elsewhere What a day counts for without the runs the course needs.
 * @param pupils The most pupils in a class.
 */
public record SchoolRules(Map<Course, Double> days, double carpet, double elsewhere, int pupils)
{
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The members of the days. */
    private static final Schema DAYS_SCHEMA = new Schema();
    /** The days of each course, under its name in lower case. */
    private static final Map<Course, Parameter<Double>> DAYS_KEYS = createDays();
    /** The days. */
    private static final Parameter<Configuration> DAYS_KEY = SCHEMA.object("days", DAYS_SCHEMA)
                                                                   .description("Days of lessons before each badge.")
                                                                   .required();
    /** A day with a moving carpet. */
    private static final Parameter<Double> CARPET_KEY = SCHEMA.real("carpet")
                                                              .description("Worth of a first day with a carpet.")
                                                              .min(1.0)
                                                              .required();
    /** A day without the runs needed. */
    private static final Parameter<Double> ELSEWHERE_KEY = SCHEMA.real("elsewhere")
                                                                 .description("Worth of a day without its runs.")
                                                                 .min(0.0)
                                                                 .max(1.0)
                                                                 .required();
    /** The size of a class. */
    private static final Parameter<Integer> PUPILS_KEY = SCHEMA.integer("pupils")
                                                               .description("Most pupils in a class.")
                                                               .min(1)
                                                               .required();

    /**
     * Create the rules.
     */
    public SchoolRules
    {
        days = Map.copyOf(days);
    }

    /**
     * Declare the days of each course.
     * 
     * @return The members.
     */
    private static Map<Course, Parameter<Double>> createDays()
    {
        final Map<Course, Parameter<Double>> members = new EnumMap<>(Course.class);
        for (final Course course : Course.values())
        {
            members.put(course,
                        DAYS_SCHEMA.real(course.name().toLowerCase(Locale.ENGLISH))
                                   .description("Days of lessons before its badge.")
                                   .min(1.0)
                                   .required());
        }
        return members;
    }

    /**
     * Read the rules.
     * 
     * @param file The object.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    public static SchoolRules read(Configuration file)
    {
        final Configuration members = DAYS_KEY.read(file);
        final Map<Course, Double> days = new EnumMap<>(Course.class);
        DAYS_KEYS.forEach((course, member) -> days.put(course, member.read(members)));
        return new SchoolRules(days,
                               CARPET_KEY.readDouble(file),
                               ELSEWHERE_KEY.readDouble(file),
                               PUPILS_KEY.readInt(file));
    }

    /**
     * Get what a day of lessons counts for.
     * 
     * @param course The course.
     * @param ground Where the classes can go.
     * @return 1 for a usual day.
     */
    double getPace(Course course, Ground ground)
    {
        final double usual = ground.isFor(course) ? 1 : elsewhere;
        return ground.isEased(course) ? carpet : usual;
    }

    /**
     * Get the days of lessons before a badge.
     * 
     * @param course The course.
     * @return The days, on the runs it needs.
     */
    public double getDays(Course course)
    {
        return days.get(course).doubleValue();
    }
}
