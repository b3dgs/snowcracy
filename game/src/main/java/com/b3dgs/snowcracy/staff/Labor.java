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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.calendar.Period;
import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The people who look for work each winter. The same area always has the same winters, and the coming one is known as
 * soon as the last one is over.
 */
public final class Labor
{
    /** What makes these numbers other than those of the weather, of the lifts and of the events. */
    private static final long SALT = 0x5354_4146_4657_4F52L;

    /** The rules. */
    private final StaffRules rules;
    /** What makes this area different from another. */
    private final long seed;
    /** The winter season. */
    private final Period winter;
    /** The numbers of a winter. */
    private final RandomSource random = new RandomSource(SALT);

    /**
     * Create the people who look for work.
     * 
     * @param rules The rules.
     * @param seed What makes this area different from another.
     * @param winter The winter season.
     */
    public Labor(StaffRules rules, long seed, Period winter)
    {
        super();
        this.rules = rules;
        this.seed = seed ^ SALT;
        this.winter = winter;
    }

    /**
     * Get the people who can be hired for a winter, the first one of the game always having enough.
     * 
     * @param date A day of this winter, or before it since the end of the last one.
     * @return The part of the people wanted who come at the usual pay, over 1 when there are more than wanted.
     */
    public double getWorkers(GameDate date)
    {
        final int index = Math.floorDiv(date.number() - winter.last() - 1, GameDate.YEAR);
        // Each winter has its own numbers: a saved game goes on as if it had not stopped.
        random.reseed(RandomSource.mix64(seed + index));
        final boolean few = random.nextDouble() < rules.chance() && index > 0;
        final double share = random.nextDouble();
        return few ? Maths.mix(rules.worst(), rules.best(), share) : Maths.mix(1, rules.plenty(), share);
    }
}
