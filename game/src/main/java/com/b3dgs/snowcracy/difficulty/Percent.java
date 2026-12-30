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
package com.b3dgs.snowcracy.difficulty;

/**
 * The bounds of the weights, in percent of the usual game.
 */
final class Percent
{
    /** It does not count. */
    static final int NONE = 0;
    /** Half as much. */
    static final int HALF = 50;
    /** The usual game. */
    static final int USUAL = 100;
    /** Twice as much. */
    static final int DOUBLE = 200;
    /** Three times as much. */
    static final int TRIPLE = 300;

    /**
     * Private constructor.
     */
    private Percent()
    {
        throw new UnsupportedOperationException();
    }
}
