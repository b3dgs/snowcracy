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
package com.b3dgs.snowcracy.viewer;

/**
 * What the hand of the player moves: the view of the map or the one of the town.
 */
public interface Movable
{
    /**
     * Follow the hand.
     * 
     * @param right How far it goes to the right, in pixels.
     * @param down How far it goes down, in pixels.
     */
    void drag(double right, double down);

    /**
     * Follow two fingers.
     * 
     * @param factor How much farther from each other they are.
     * @param x The column between them, in pixels.
     * @param y The line between them, in pixels.
     */
    void pinch(double factor, double x, double y);

    /**
     * Tell that no finger holds the view any more.
     */
    void release();

    /**
     * Take what the player looks at.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     */
    void look(double x, double y);

    /**
     * Look closer or from farther.
     * 
     * @param steps The levels, negative to look from farther.
     * @param x The column that stays in place, in pixels.
     * @param y The line that stays in place, in pixels.
     */
    void zoom(int steps, double x, double y);

    /**
     * Get the column the player looks at.
     * 
     * @return The column, in pixels.
     */
    double getFocusX();

    /**
     * Get the line the player looks at.
     * 
     * @return The line, in pixels.
     */
    double getFocusY();
}
