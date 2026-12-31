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

import java.util.function.IntPredicate;

import com.b3dgs.snowcracy.operation.Operation;

/**
 * What the player decides about the day of the visitors.
 * 
 * @param price The price of the lifts against the one that suits what is open, 1 for the same.
 * @param rough Tells which runs, by their index, are not groomed or have little snow.
 * @param mood What the opinion of the day is multiplied by, 1 when nothing happens.
 * @param arrival How they reached the lifts.
 */
public record Offer(double price, IntPredicate rough, double mood, Arrival arrival)
{
    /** What the game offers by itself: the right price, and only good runs. */
    public static final Offer USUAL = new Offer(1, index -> false, 1, Arrival.USUAL);

    /**
     * Take what the player decided.
     * 
     * @param operation What is open.
     * @param price The price of the lifts against the one that suits what is open, 1 for the same.
     * @param mood What the opinion of the day is multiplied by, 1 when nothing happens.
     * @param arrival How they reached the lifts.
     * @return What the resort offers.
     */
    public static Offer of(Operation operation, double price, double mood, Arrival arrival)
    {
        return new Offer(price, operation::isRough, mood, arrival);
    }
}
