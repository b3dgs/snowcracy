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
    // CHECKSTYLE OFF: MagicNumber (the values of each preset)
    /** The snow and the rain that fall. */
    SNOWFALL(WeightGroup.WEATHER, Percent.HALF, Percent.DOUBLE, 120, 100),
    /** How far from normal the warm and the cold days go. */
    SPELLS(WeightGroup.WEATHER, Percent.NONE, Percent.DOUBLE, 70, 120),
    /** How often the fine weather lasts, without snow. */
    DROUGHTS(WeightGroup.WEATHER, Percent.NONE, Percent.TRIPLE, 50, 130),
    /** How often a day of bad weather is a storm. */
    STORMS(WeightGroup.WEATHER, Percent.NONE, Percent.TRIPLE, 50, 130),
    /** How different the winters are. */
    WINTERS(WeightGroup.WEATHER, Percent.NONE, Percent.TRIPLE, 50, 150),
    /** The money at the start. */
    CASH(WeightGroup.MONEY, Percent.HALF, Percent.TRIPLE, 150, 80),
    /** The price of all that is built. */
    BUILDING(WeightGroup.MONEY, Percent.HALF, Percent.DOUBLE, 80, 120),
    /** What it costs to run the resort. */
    RUNNING(WeightGroup.MONEY, Percent.HALF, Percent.DOUBLE, 80, 110),
    /** What the visitors may spend. */
    SPENDING(WeightGroup.MONEY, Percent.HALF, Percent.DOUBLE, 120, 100),
    /** What the bank asks for its loans. */
    INTEREST(WeightGroup.MONEY, Percent.NONE, Percent.TRIPLE, 50, 150),
    /** How long the bank waits for a resort in debt. */
    PATIENCE(WeightGroup.MONEY, Percent.NONE, Percent.TRIPLE, 300, 50),
    /** How many people think of coming. */
    CROWDS(WeightGroup.VISITORS, Percent.HALF, Percent.DOUBLE, 120, 100),
    /** How much what is wrong counts in their opinion. */
    DEMANDS(WeightGroup.VISITORS, Percent.NONE, Percent.DOUBLE, 70, 130),
    /** How much the price of the lifts keeps them away. */
    PRICE(WeightGroup.VISITORS, Percent.NONE, Percent.DOUBLE, 70, 120),
    /** How much the snow and the traffic slow the road to the resort. */
    ROAD(WeightGroup.VISITORS, Percent.NONE, Percent.TRIPLE, 60, 130),
    /** How often they hurt themselves. */
    ACCIDENTS(WeightGroup.VISITORS, Percent.NONE, Percent.TRIPLE, 50, 130),
    /** How fast the lifts wear. */
    WEAR(WeightGroup.LIFTS, Percent.HALF, Percent.DOUBLE, 70, 130),
    /** How often the lifts break down. */
    BREAKDOWNS(WeightGroup.LIFTS, Percent.NONE, Percent.TRIPLE, 50, 150),
    /** What the repairs and the overhauls cost. */
    REPAIRS(WeightGroup.LIFTS, Percent.HALF, Percent.TRIPLE, 70, 130),
    /** How often few people look for work in winter. */
    HIRING(WeightGroup.LIFTS, Percent.NONE, Percent.TRIPLE, 50, 140),
    /** How often something happens. */
    EVENTS(WeightGroup.EVENTS, Percent.NONE, Percent.TRIPLE, 80, 120),
    /** How long the troubles last, and what it costs to end them. */
    TROUBLES(WeightGroup.EVENTS, Percent.HALF, Percent.TRIPLE, 70, 130);
    // CHECKSTYLE ON: MagicNumber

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
    /** The value of a relaxed game, in percent. */
    private final int relaxed;
    /** The value of a realistic game, in percent. */
    private final int realistic;

    /**
     * Create a weight.
     * 
     * @param group What it is about.
     * @param least The least, in percent.
     * @param most The most, in percent.
     * @param relaxed The value of a relaxed game, in percent.
     * @param realistic The value of a realistic game, in percent.
     */
    Weight(WeightGroup group, int least, int most, int relaxed, int realistic)
    {
        this.group = group;
        this.least = least;
        this.most = most;
        this.relaxed = relaxed;
        this.realistic = realistic;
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
     * Get its value in a preset.
     * 
     * @param preset The preset.
     * @return The weight, in percent.
     */
    public int getPercent(Preset preset)
    {
        return switch (preset)
        {
            case RELAXED -> relaxed;
            case BALANCED -> USUAL;
            case REALISTIC -> realistic;
        };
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
