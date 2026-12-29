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
package com.b3dgs.snowcracy.overlay;

import java.util.ArrayList;
import java.util.List;

/**
 * The places of the picture taken by the names and the symbols, so that they never cover each other.
 */
final class Room
{
    /** The pixels kept from the edges of the picture. */
    private static final int MARGIN = 2;

    /** The width of the picture, in pixels. */
    private final int width;
    /** The height of the picture, in pixels. */
    private final int height;
    /** The places taken. */
    private final List<Box> taken = new ArrayList<>();

    /**
     * Create a free picture.
     * 
     * @param width Its width, in pixels.
     * @param height Its height, in pixels.
     */
    Room(int width, int height)
    {
        super();
        this.width = width;
        this.height = height;
    }

    /**
     * Take a place.
     * 
     * @param box The place.
     */
    void take(Box box)
    {
        taken.add(box);
    }

    /**
     * Take several places.
     * 
     * @param boxes The places.
     */
    void take(List<Box> boxes)
    {
        taken.addAll(boxes);
    }

    /**
     * Tell whether a place is free.
     * 
     * @param box The place.
     * @return <code>true</code> if it is, and is on the picture.
     */
    boolean isFree(Box box)
    {
        return Math.min(box.x(), box.y()) >= MARGIN && box.getRight() <= width - MARGIN
               && box.getBottom() <= height - MARGIN
               && taken.stream().noneMatch(box::intersects);
    }
}
