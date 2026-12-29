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
package com.b3dgs.snowcracy.map;

import com.b3dgs.snowcracy.painting.Painting;

/**
 * Paints a part of the mountain closer than the whole picture. Several threads can use it at the same time.
 */
@FunctionalInterface
public interface GroundSource
{
    /**
     * Paint a square part.
     * 
     * @param zoom The size against the whole picture.
     * @param left The first column, in pixels of this size.
     * @param top The first line, in pixels of this size.
     * @param side The width and the height, in pixels.
     * @return The part.
     */
    Painting paint(double zoom, int left, int top, int side);
}
