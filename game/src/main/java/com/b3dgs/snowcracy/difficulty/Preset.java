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

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * A difficulty made for the player: it gives a value to every {@link Weight}, which can still be changed afterwards.
 */
public enum Preset
{
    /** A gentle game: more snow and money, and nothing hits hard. */
    RELAXED,
    /** The usual game. */
    BALANCED,
    /** Hard winters, tight money and demanding visitors. */
    REALISTIC;

    /**
     * Get the key of its text.
     * 
     * @return The key.
     */
    public String getKey()
    {
        return "setup." + name().toLowerCase(Locale.ENGLISH);
    }

    /**
     * Get what it gives.
     * 
     * @return The difficulty.
     */
    public Difficulty getDifficulty()
    {
        final Map<Weight, Integer> weights = new EnumMap<>(Weight.class);
        for (final Weight weight : Weight.values())
        {
            weights.put(weight, Integer.valueOf(weight.getPercent(this)));
        }
        return new Difficulty(weights);
    }
}
