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
import java.util.Map;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * How heavily each thing weighs on a game. It never changes: another one is made instead.
 */
public final class Difficulty
{
    /** The usual game, which leaves the rules as they are in their files. */
    public static final Difficulty USUAL = new Difficulty(Map.of());

    /** The weights that are not the usual ones, in percent. */
    private final Map<Weight, Integer> weights = new EnumMap<>(Weight.class);

    /**
     * Read a difficulty from a saved game.
     * 
     * @param file What was written.
     * @return The difficulty, with the usual weight of what is missing.
     */
    public static Difficulty read(StateReader file)
    {
        final Map<Weight, Integer> weights = new EnumMap<>(Weight.class);
        for (final Weight weight : Weight.values())
        {
            weights.put(weight, Integer.valueOf(file.getInt(weight.name(), Weight.USUAL)));
        }
        return new Difficulty(weights);
    }

    /**
     * Create a difficulty.
     * 
     * @param weights The weights in percent, brought back in their bounds. What is missing has its usual weight.
     */
    public Difficulty(Map<Weight, Integer> weights)
    {
        super();
        weights.forEach((weight, percent) ->
        {
            final int value = Maths.clamp(percent.intValue(), weight.getLeast(), weight.getMost());
            if (value != Weight.USUAL)
            {
                this.weights.put(weight, Integer.valueOf(value));
            }
        });
    }

    /**
     * Write the difficulty for a saved game.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        weights.forEach((weight, percent) -> file.put(weight.name(), percent.longValue()));
    }

    /**
     * Get how heavily something weighs.
     * 
     * @param weight The thing.
     * @return Its weight, in percent of the usual one.
     */
    public int getPercent(Weight weight)
    {
        final Integer percent = weights.get(weight);
        return percent == null ? Weight.USUAL : percent.intValue();
    }

    /**
     * Get what a value of the rules is multiplied by.
     * 
     * @param weight What the value is about.
     * @return The factor, 1 in the usual game.
     */
    public double getFactor(Weight weight)
    {
        return getPercent(weight) / (double) Weight.USUAL;
    }

    @Override
    public int hashCode()
    {
        return weights.hashCode();
    }

    @Override
    public boolean equals(Object object)
    {
        return object instanceof final Difficulty other && weights.equals(other.weights);
    }
}
