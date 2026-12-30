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
package com.b3dgs.snowcracy.economy;

/**
 * What the budget needs to know about the town.
 */
public interface TownAccount
{
    /** No town: nothing to pay, and visitors who find all they want. */
    TownAccount NONE = new None();

    /**
     * Get what the works in the town will cost.
     * 
     * @return The cost of what is not built yet, in Flakes.
     */
    long getPlanned();

    /**
     * Get what the built town cost.
     * 
     * @return The cost, in Flakes.
     */
    long getValue();

    /**
     * Get what a bed brings.
     * 
     * @return The mean for a night, in Flakes.
     */
    double getRent();

    /**
     * Get the part of what the visitors look for in the town that they find.
     * 
     * @return From 0 to 1.
     */
    double getServices();

    /**
     * No town.
     */
    record None() implements TownAccount
    {
        @Override
        public long getPlanned()
        {
            return 0;
        }

        @Override
        public long getValue()
        {
            return 0;
        }

        @Override
        public double getRent()
        {
            return 0;
        }

        @Override
        public double getServices()
        {
            return 1;
        }
    }
}
