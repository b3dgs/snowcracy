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
 * What the cable car that links the resort to the first one costs.
 */
public interface LinkAccount
{
    /** No cable car. */
    LinkAccount NONE = new None();

    /**
     * Get what the one that is planned costs.
     * 
     * @return The cost, in Flakes, 0 if none is planned.
     */
    long getPlanned();

    /**
     * Get what the one that is built cost.
     * 
     * @return The cost, in Flakes, 0 if none is built.
     */
    long getValue();

    /**
     * Tell whether it runs today.
     * 
     * @return <code>true</code> if it does.
     */
    boolean isRunning();

    /**
     * No cable car.
     */
    record None() implements LinkAccount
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
        public boolean isRunning()
        {
            return false;
        }
    }
}
