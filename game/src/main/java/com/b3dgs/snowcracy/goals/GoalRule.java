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

import java.util.List;

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;

/**
 * What the levels of a goal need.
 * 
 * @param targets What the first levels need, the lowest first.
 * @param growth What each level after them needs, in times the one before, or 0 when there are no more.
 */
public record GoalRule(List<Double> targets, double growth)
{
    /** The members of the file. */
    static final Schema SCHEMA = new Schema();
    /** The most first levels. */
    private static final int MOST = 9;
    /** The least growth that ends the search of a level. */
    private static final double LEAST = 1.1;
    /** What the first levels need. */
    private static final Parameter<List<Double>> TARGETS_KEY = SCHEMA.real("targets")
                                                                     .min(0.0)
                                                                     .list()
                                                                     .description("What the first levels need.")
                                                                     .minCount(1)
                                                                     .maxCount(MOST)
                                                                     .required();
    /** What the next levels need. */
    private static final Parameter<Double> GROWTH_KEY = SCHEMA.real("growth")
                                                              .description("Times the level before, 0 for no more.")
                                                              .min(0.0)
                                                              .required();

    /**
     * Create the rule.
     */
    public GoalRule
    {
        targets = List.copyOf(targets);
    }

    /**
     * Read the rule.
     * 
     * @param file The object.
     * @return The rule.
     * @throws com.b3dgs.lionengine.DefinitionException If it is invalid.
     */
    static GoalRule read(Configuration file)
    {
        final List<Double> targets = TARGETS_KEY.read(file);
        for (int i = 1; i < targets.size(); i++)
        {
            if (targets.get(i).doubleValue() <= targets.get(i - 1).doubleValue())
            {
                throw file.createError(TARGETS_KEY.getName(), "Each level needs more than the one before");
            }
        }
        final double growth = GROWTH_KEY.readDouble(file);
        if (growth > 0 && growth < LEAST)
        {
            throw file.createError(GROWTH_KEY.getName(), "Neither 0 nor at least " + LEAST);
        }
        return new GoalRule(targets, growth);
    }

    /**
     * Get what a level needs.
     * 
     * @param level The level, from 1.
     * @return What it needs: the last level when there are no more.
     */
    public double getTarget(int level)
    {
        final int first = Math.min(level, targets.size());
        double target = targets.get(first - 1).doubleValue();
        if (growth > 0)
        {
            for (int i = first; i < level; i++)
            {
                target *= growth;
            }
        }
        return target;
    }

    /**
     * Tell whether there is a level.
     * 
     * @param level The level, from 1.
     * @return <code>false</code> after the last one.
     */
    public boolean hasLevel(int level)
    {
        return growth > 0 || level <= targets.size();
    }

    /**
     * Get the level of a value.
     * 
     * @param value The value.
     * @return The level, 0 before the first one.
     */
    int getLevel(double value)
    {
        int level = 0;
        while (hasLevel(level + 1) && value >= getTarget(level + 1))
        {
            level++;
        }
        return level;
    }
}
