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
package com.b3dgs.snowcracy.difficulty;

import java.util.Locale;

/**
 * Something the player can make count less or more than in the usual game. Each one is used by the rules it changes, in
 * their method that takes a {@link Difficulty}.
 */
public enum Weight
{
    /** The snow and the rain that fall. */
    SNOWFALL(WeightGroup.WEATHER, Percent.HALF, Percent.DOUBLE),
    /** How far from normal the warm and the cold days go. */
    SPELLS(WeightGroup.WEATHER, Percent.NONE, Percent.DOUBLE),
    /** How often the fine weather lasts, without snow. */
    DROUGHTS(WeightGroup.WEATHER, Percent.NONE, Percent.TRIPLE),
    /** How often a day of bad weather is a storm. */
    STORMS(WeightGroup.WEATHER, Percent.NONE, Percent.TRIPLE),
    /** How different the winters are. */
    WINTERS(WeightGroup.WEATHER, Percent.NONE, Percent.TRIPLE),
    /** The money at the start. */
    CASH(WeightGroup.MONEY, Percent.HALF, Percent.TRIPLE),
    /** The price of all that is built. */
    BUILDING(WeightGroup.MONEY, Percent.HALF, Percent.DOUBLE),
    /** What it costs to run the resort. */
    RUNNING(WeightGroup.MONEY, Percent.HALF, Percent.DOUBLE),
    /** What the visitors may spend. */
    SPENDING(WeightGroup.MONEY, Percent.HALF, Percent.DOUBLE),
    /** What the bank asks for its loans. */
    INTEREST(WeightGroup.MONEY, Percent.NONE, Percent.TRIPLE),
    /** How many people think of coming. */
    CROWDS(WeightGroup.VISITORS, Percent.HALF, Percent.DOUBLE),
    /** How much what is wrong counts in their opinion. */
    DEMANDS(WeightGroup.VISITORS, Percent.NONE, Percent.DOUBLE),
    /** How much the price of the lifts keeps them away. */
    PRICE(WeightGroup.VISITORS, Percent.NONE, Percent.DOUBLE),
    /** How often they hurt themselves. */
    ACCIDENTS(WeightGroup.VISITORS, Percent.NONE, Percent.TRIPLE),
    /** How fast the lifts wear. */
    WEAR(WeightGroup.LIFTS, Percent.HALF, Percent.DOUBLE),
    /** How often the lifts break down. */
    BREAKDOWNS(WeightGroup.LIFTS, Percent.NONE, Percent.TRIPLE),
    /** What the repairs and the overhauls cost. */
    REPAIRS(WeightGroup.LIFTS, Percent.HALF, Percent.TRIPLE);

    /** What each weight is changed by, in percent. */
    public static final int STEP = 10;
    /** The weight in the usual game, in percent. */
    public static final int USUAL = Percent.USUAL;

    /** What it is about. */
    private final WeightGroup group;
    /** The least, in percent. */
    private final int least;
    /** The most, in percent. */
    private final int most;

    /**
     * Create a weight.
     * 
     * @param group What it is about.
     * @param least The least, in percent.
     * @param most The most, in percent.
     */
    Weight(WeightGroup group, int least, int most)
    {
        this.group = group;
        this.least = least;
        this.most = most;
    }

    /**
     * Get what it is about.
     * 
     * @return The group.
     */
    public WeightGroup getGroup()
    {
        return group;
    }

    /**
     * Get the least it can be.
     * 
     * @return The weight, in percent.
     */
    public int getLeast()
    {
        return least;
    }

    /**
     * Get the most it can be.
     * 
     * @return The weight, in percent.
     */
    public int getMost()
    {
        return most;
    }

    /**
     * Get the key of its text.
     * 
     * @return The key.
     */
    public String getKey()
    {
        return "weight." + name().toLowerCase(Locale.ENGLISH);
    }
}
