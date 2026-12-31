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

import com.b3dgs.lionengine.RandomSource;

/**
 * Who comes together.
 */
public enum PartyKind
{
    // CHECKSTYLE OFF: MagicNumber (the figures of each kind)
    /** Parents and children. */
    FAMILY("party.family", 0.4, 3, 5, 0.75, 0.6),
    /** Two people. */
    COUPLE("party.couple", 0.25, 2, 2, 1.15, 0.9),
    /** Friends, or a club. */
    FRIENDS("party.friends", 0.2, 3, 6, 1, 1.6),
    /** One person. */
    ALONE("party.alone", 0.15, 1, 1, 1.1, 1.2);
    // CHECKSTYLE ON: MagicNumber

    /** The key of the form of its name in the strings files. */
    private final String key;
    /** The share of the parties that are of this kind. */
    private final double share;
    /** The least people. */
    private final int least;
    /** The most people. */
    private final int most;
    /** What each one spends against the others. */
    private final double wealth;
    /** How likely each one is on a snowboard, against the others. */
    private final double boards;

    /**
     * Create a kind.
     * 
     * @param key The key of the form of its name in the strings files.
     * @param share The share of the parties that are of this kind.
     * @param least The least people.
     * @param most The most people.
     * @param wealth What each one spends against the others.
     * @param boards How likely each one is on a snowboard, against the others.
     */
    PartyKind(String key, double share, int least, int most, double wealth, double boards)
    {
        this.key = key;
        this.share = share;
        this.least = least;
        this.most = most;
        this.wealth = wealth;
        this.boards = boards;
    }

    /**
     * Draw a kind.
     * 
     * @param random The random numbers.
     * @return The kind.
     */
    static PartyKind draw(RandomSource random)
    {
        double left = random.nextDouble();
        for (final PartyKind kind : values())
        {
            left -= kind.share;
            if (left < 0)
            {
                return kind;
            }
        }
        return ALONE;
    }

    /**
     * Draw how many people come together.
     * 
     * @param random The random numbers.
     * @return The people.
     */
    int drawSize(RandomSource random)
    {
        return random.nextInt(least, most);
    }

    /**
     * Get what each one spends.
     * 
     * @return The share of the budget of the others.
     */
    double getWealth()
    {
        return wealth;
    }

    /**
     * Get the key of the form of its name.
     * 
     * @return The key in the strings files.
     */
    public String getKey()
    {
        return key;
    }

    /**
     * Get how likely each one is on a snowboard.
     * 
     * @return The factor of the usual chance.
     */
    double getBoards()
    {
        return boards;
    }
}
