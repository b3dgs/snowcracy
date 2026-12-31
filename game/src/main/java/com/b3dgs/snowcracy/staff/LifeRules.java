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
package com.b3dgs.snowcracy.staff;

import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * How the people of the resort live their winter.
 * 
 * @param effort What a day of work takes from the form, with nobody missing.
 * @param rest The part of the lost form that a night gives back.
 * @param learning The part of what is left to learn that a day of work teaches.
 * @param cover The work of others each one can add to theirs.
 * @param leave The chance that somebody in full form does not come, each day.
 * @param weary The chance that is added with no form left.
 * @param away The most people away together, as a part of a trade.
 * @param loyal The chance to come back the next winter in the best mood.
 * @param seniority What each winter already done adds to the pay.
 * @param welcome The opinion of the visitors that depends on the mood.
 * @param longest The most days off in a row, twice that for somebody hurt.
 * @param names The first names.
 */
public record LifeRules(double effort,
                        double rest,
                        double learning,
                        double cover,
                        double leave,
                        double weary,
                        double away,
                        double loyal,
                        double seniority,
                        double welcome,
                        int longest,
                        List<String> names)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** What a day of work takes from the form, with nobody missing. */
    private static final Parameter<Double> EFFORT_KEY = SCHEMA.real("effort")
                                                              .description("Form a day of work takes.")
                                                              .min(0.0)
                                                              .max(1.0)
                                                              .required();
    /** The part of the lost form that a night gives back. */
    private static final Parameter<Double> REST_KEY = SCHEMA.real("rest")
                                                            .description("Part of the lost form a night gives back.")
                                                            .min(0.0)
                                                            .max(1.0)
                                                            .required();
    /** The part of what is left to learn that a day of work teaches. */
    private static final Parameter<Double> LEARNING_KEY = SCHEMA.real("learning")
                                                                .description("Part of what is left to learn in a day.")
                                                                .min(0.0)
                                                                .max(1.0)
                                                                .required();
    /** The work of others each one can add to theirs. */
    private static final Parameter<Double> COVER_KEY = SCHEMA.real("cover")
                                                             .description("Work of others each one can add to theirs.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();
    /** The chance that somebody in full form does not come, each day. */
    private static final Parameter<Double> LEAVE_KEY = SCHEMA.real("leave")
                                                             .description("Chance of a day off in full form.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();
    /** The chance that is added with no form left. */
    private static final Parameter<Double> WEARY_KEY = SCHEMA.real("weary")
                                                             .description("Chance added with no form left.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();
    /** The most people away together, as a part of a trade. */
    private static final Parameter<Double> AWAY_KEY = SCHEMA.real("away")
                                                            .description("Most people away together.")
                                                            .min(0.0)
                                                            .max(1.0)
                                                            .required();
    /** The chance to come back the next winter in the best mood. */
    private static final Parameter<Double> LOYAL_KEY = SCHEMA.real("loyal")
                                                             .description("Chance to come back in the best mood.")
                                                             .min(0.0)
                                                             .max(1.0)
                                                             .required();
    /** What each winter already done adds to the pay. */
    private static final Parameter<Double> SENIORITY_KEY = SCHEMA.real("seniority")
                                                                 .description("Pay added by each winter already done.")
                                                                 .min(0.0)
                                                                 .max(1.0)
                                                                 .required();
    /** The opinion of the visitors that depends on the mood. */
    private static final Parameter<Double> WELCOME_KEY = SCHEMA.real("welcome")
                                                               .description("Opinion of a day the mood changes.")
                                                               .min(0.0)
                                                               .max(1.0)
                                                               .required();
    /** The most days off in a row. */
    private static final Parameter<Integer> LONGEST_KEY = SCHEMA.integer("longest")
                                                                .description("Most days off in a row.")
                                                                .min(1)
                                                                .required();
    /** The first names. */
    private static final Parameter<List<String>> NAMES_KEY = SCHEMA.text("names")
                                                                   .description("First names of the people.")
                                                                   .list()
                                                                   .required();

    /**
     * Create the rules.
     */
    public LifeRules
    {
        names = List.copyOf(names);
    }

    /**
     * Read the rules.
     * 
     * @param file The object.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    static LifeRules read(Configuration file)
    {
        final List<String> names = NAMES_KEY.read(file);
        if (names.isEmpty())
        {
            throw file.createError(NAMES_KEY.getName(), "Nobody has a name");
        }
        return new LifeRules(EFFORT_KEY.readDouble(file),
                             REST_KEY.readDouble(file),
                             LEARNING_KEY.readDouble(file),
                             COVER_KEY.readDouble(file),
                             LEAVE_KEY.readDouble(file),
                             WEARY_KEY.readDouble(file),
                             AWAY_KEY.readDouble(file),
                             LOYAL_KEY.readDouble(file),
                             SENIORITY_KEY.readDouble(file),
                             WELCOME_KEY.readDouble(file),
                             LONGEST_KEY.readInt(file),
                             names);
    }
}
