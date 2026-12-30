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
package com.b3dgs.snowcracy.setup;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * A number the player chooses between two bounds.
 */
public final class Setting
{
    /** The key of its text. */
    private final String key;
    /** What the number is. */
    private final Unit unit;
    /** The values. */
    private final Range range;
    /** The value of the usual game. */
    private int usual;
    /** The value. */
    private int value;

    /**
     * Create a setting with its usual value.
     * 
     * @param key The key of its text.
     * @param unit What the number is.
     * @param range The values.
     * @param usual The value of the usual game.
     */
    Setting(String key, Unit unit, Range range, int usual)
    {
        super();
        this.key = key;
        this.unit = unit;
        this.range = range;
        this.usual = usual;
        value = usual;
    }

    /**
     * Go to a value some steps away, or to the bound before it.
     * 
     * @param steps The steps, negative to go down.
     */
    public void move(int steps)
    {
        set(value + steps * range.step());
    }

    /**
     * Go to the value at a place between the bounds.
     * 
     * @param share The place, from 0 for the least to 1 for the most.
     */
    public void setShare(double share)
    {
        final int steps = (range.most() - range.least()) / range.step();
        set(range.least() + (int) Math.round(Maths.clamp(share, 0, 1) * steps) * range.step());
    }

    /**
     * Go back to the value of the usual game.
     */
    void reset()
    {
        value = usual;
    }

    /**
     * Give a value.
     * 
     * @param wished The value, brought back between the bounds.
     */
    void set(int wished)
    {
        value = Maths.clamp(wished, range.least(), range.most());
    }

    /**
     * Change the usual value.
     * 
     * @param number The value.
     */
    void setUsual(int number)
    {
        usual = number;
    }

    /**
     * Get the value.
     * 
     * @return The value.
     */
    public int getValue()
    {
        return value;
    }

    /**
     * Get the value as a part of a hundred.
     * 
     * @return The value, 1 for 100.
     */
    double getHundredth()
    {
        return value / (double) Range.SHARE.most();
    }

    /**
     * Get the least value.
     * 
     * @return The value.
     */
    public int getLeast()
    {
        return range.least();
    }

    /**
     * Get the most.
     * 
     * @return The value.
     */
    public int getMost()
    {
        return range.most();
    }

    /**
     * Get the place of the value between the bounds.
     * 
     * @return The place, from 0 for the least to 1 for the most.
     */
    public double getShare()
    {
        return getShare(value);
    }

    /**
     * Get the place of the value of the usual game.
     * 
     * @return The place, from 0 for the least to 1 for the most.
     */
    public double getUsualShare()
    {
        return getShare(usual);
    }

    /**
     * Check if the value is not the one of the usual game. A number without unit has no usual value.
     * 
     * @return <code>true</code> if it is another.
     */
    public boolean isChanged()
    {
        return unit != Unit.NUMBER && value != usual;
    }

    /**
     * Get the key of its text. The one of its explanation is the same with <code>.help</code>.
     * 
     * @return The key.
     */
    public String getKey()
    {
        return key;
    }

    /**
     * Get what the number is.
     * 
     * @return The unit.
     */
    public Unit getUnit()
    {
        return unit;
    }

    /**
     * Get the place of a value.
     * 
     * @param number The value.
     * @return The place, from 0 for the least to 1 for the most.
     */
    private double getShare(int number)
    {
        return (number - range.least()) / (double) (range.most() - range.least());
    }
}
