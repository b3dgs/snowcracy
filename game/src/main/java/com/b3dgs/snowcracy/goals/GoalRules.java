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
package com.b3dgs.snowcracy.goals;

import java.util.EnumMap;
import java.util.Map;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * What the player can aim for, read from a file.
 * 
 * @param people The visitors a winter needs for their opinion to count.
 * @param goals What each goal needs.
 */
public record GoalRules(double people, Map<Goal, GoalRule> goals)
{
    /** The format of the file. */
    public static final String FORMAT = "game.goals";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** The members of the goals. */
    private static final Schema GOALS_SCHEMA = new Schema();
    /** The rule of each goal, under its name in lower case. */
    private static final Map<Goal, Parameter<Configuration>> GOALS_KEYS = createGoals();
    /** The visitors needed for an opinion. */
    private static final Parameter<Double> PEOPLE_KEY = SCHEMA.real("people")
                                                              .description("Visitors of a winter that count.")
                                                              .min(1.0)
                                                              .required();
    /** The goals. */
    private static final Parameter<Configuration> GOALS_KEY = SCHEMA.object("goals", GOALS_SCHEMA)
                                                                    .description("What each goal needs.")
                                                                    .required();

    /**
     * Create the rules.
     */
    public GoalRules
    {
        goals = Map.copyOf(goals);
    }

    /**
     * Read the rules.
     * 
     * @param root The content of the file.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    public static GoalRules read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final Configuration members = GOALS_KEY.read(file);
        final Map<Goal, GoalRule> goals = new EnumMap<>(Goal.class);
        GOALS_KEYS.forEach((goal, rule) -> goals.put(goal, GoalRule.read(rule.read(members))));
        final GoalRules rules = new GoalRules(PEOPLE_KEY.readDouble(file), goals);
        file.checkAllRead();
        return rules;
    }

    /**
     * Declare the rule of each goal.
     * 
     * @return The members.
     */
    private static Map<Goal, Parameter<Configuration>> createGoals()
    {
        final Map<Goal, Parameter<Configuration>> members = new EnumMap<>(Goal.class);
        for (final Goal goal : Goal.values())
        {
            members.put(goal,
                        GOALS_SCHEMA.object(goal.getMember(), GoalRule.SCHEMA)
                                    .description("What its levels need.")
                                    .required());
        }
        return members;
    }

    /**
     * Get what a goal needs.
     * 
     * @param goal The goal.
     * @return Its rule.
     */
    public GoalRule get(Goal goal)
    {
        return goals.get(goal);
    }
}
