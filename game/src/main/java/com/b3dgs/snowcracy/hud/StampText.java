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
package com.b3dgs.snowcracy.hud;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.goals.Goal;
import com.b3dgs.snowcracy.goals.Goals;

/**
 * What the booklet of stamps tells: the name of each goal, how far the best is and what the next stamp needs.
 */
final class StampText
{
    /** The values shown in thousands of thousands. */
    private static final long MILLION = 1_000_000;
    /** The precision of the money, in Flakes. */
    private static final long STEP = 100_000;
    /** The largest money there is room for, in millions. */
    private static final double MOST_MONEY = 88.8;
    /** The largest count there is room for. */
    private static final double MOST = 888_888;
    /** The largest count of what a resort has few of. */
    private static final double FEW = 8888;

    /** The texts. */
    private final StringTable strings;

    /**
     * Create the texts.
     * 
     * @param strings The texts of the game.
     */
    StampText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Get the title.
     * 
     * @param goals What is achieved.
     * @return The title, with the number of stamps.
     */
    String getTitle(Goals goals)
    {
        return strings.get("tool.stamps") + "  ·  " + goals.count();
    }

    /**
     * Get the sentence under the stamps.
     * 
     * @param lost Whether the resort is bankrupt.
     * @return The sentence.
     */
    String getNote(boolean lost)
    {
        return strings.get(lost ? "notice.bankrupt" : "stamps.rule");
    }

    /**
     * Get the lines of a goal.
     * 
     * @param goals What is achieved.
     * @param goal The goal.
     * @return Its name, then its figures.
     */
    List<String> getLines(Goals goals, Goal goal)
    {
        return List.of(strings.get(goal.getKey()), getValue(goal, goals.getBest(goal), goals.getTarget(goal)));
    }

    /**
     * Get the widest lines of the goals.
     * 
     * @return The lines.
     */
    List<String> getWidest()
    {
        final List<String> widest = new ArrayList<>();
        for (final Goal goal : Goal.values())
        {
            widest.add(strings.get(goal.getKey()));
            final double most = switch (goal)
            {
                case PROFIT -> MOST_MONEY;
                case VISITORS, BEDS, CROWD -> MOST;
                default -> FEW;
            };
            widest.add(getValue(goal, most, most));
        }
        return widest;
    }

    /**
     * Write how far a goal is.
     * 
     * @param goal The goal.
     * @param best The best value.
     * @param target What the next level needs.
     * @return The text.
     */
    private String getValue(Goal goal, double best, double target)
    {
        return strings.append(new StringBuilder(), goal.getValueKey(), write(goal, best), write(goal, target))
                      .toString();
    }

    /**
     * Write a value, never more than what it is: a goal that is nearly reached is not shown as reached.
     * 
     * @param goal The goal.
     * @param value The value.
     * @return The text.
     */
    private static String write(Goal goal, double value)
    {
        final long shown = goal == Goal.PROFIT ? (long) Math.floor(value * MILLION / STEP) * STEP
                                               : (long) Math.floor(value);
        return CardText.group(shown);
    }
}
