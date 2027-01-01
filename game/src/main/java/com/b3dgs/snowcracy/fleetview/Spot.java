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
package com.b3dgs.snowcracy.fleetview;

/**
 * Where a snow groomer is, reused from one to another.
 */
final class Spot
{
    /** The column, in pixels of the picture. */
    double x; // CHECKSTYLE IGNORE LINE: VisibilityModifier|TrailingComment
    /** The line, in pixels of the picture. */
    double y; // CHECKSTYLE IGNORE LINE: VisibilityModifier|TrailingComment
    /** Where it goes from left to right, 1 at most. */
    double headX; // CHECKSTYLE IGNORE LINE: VisibilityModifier|TrailingComment
    /** Where it goes from top to bottom, 1 at most. */
    double headY; // CHECKSTYLE IGNORE LINE: VisibilityModifier|TrailingComment
    /** The pass of the run under way, 0 for the first one and on the way to a run. */
    int pass; // CHECKSTYLE IGNORE LINE: VisibilityModifier|TrailingComment
    /** Whether the snow is groomed. */
    boolean work; // CHECKSTYLE IGNORE LINE: VisibilityModifier|TrailingComment
    /** Whether nothing hides it. */
    boolean visible; // CHECKSTYLE IGNORE LINE: VisibilityModifier|TrailingComment

    /**
     * Create a place.
     */
    Spot()
    {
        super();
    }
}
