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

/**
 * How the visitors reached the lifts today.
 * 
 * @param way What those who come today think of their way, from nearly 0 to 1.
 * @param stay What those who stay think of their way to the lifts, from nearly 0 to 1.
 * @param heights The share of the skiers who start from the car park on the heights, from 0 to 1.
 */
public record Arrival(double way, double stay, double heights)
{
    /** Everybody comes without any trouble, and starts from the town. */
    public static final Arrival USUAL = new Arrival(1, 1, 0);
}
