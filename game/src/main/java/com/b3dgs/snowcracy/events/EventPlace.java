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
package com.b3dgs.snowcracy.events;

/**
 * Where the events happen: what they need to know, and what they change once.
 */
public interface EventPlace
{
    /**
     * Get the days left before the end of the winter.
     * 
     * @return The days, the current one included, 0 out of the winter.
     */
    int getDaysLeft();

    /**
     * Tell whether an event can happen today.
     * 
     * @param type The type of the event.
     * @return <code>true</code> if the weather, the visitors and what is built allow it.
     */
    boolean isPossible(EventType type);

    /**
     * Tell whether what was accepted goes well, on the day it starts.
     * 
     * @param type The type of the event.
     * @return <code>true</code> if it does.
     */
    boolean isReady(EventType type);

    /**
     * Get the lifts of the player.
     * 
     * @return The count of lifts that are built.
     */
    int countLifts();

    /**
     * Get the money that is not set aside.
     * 
     * @return The money, in Flakes.
     */
    long getFree();

    /**
     * Receive or pay money.
     * 
     * @param amount The money, in Flakes, negative when it is paid.
     */
    void pay(long amount);

    /**
     * Change the reputation.
     * 
     * @param change What is added, out of 100.
     */
    void tell(double change);
}
