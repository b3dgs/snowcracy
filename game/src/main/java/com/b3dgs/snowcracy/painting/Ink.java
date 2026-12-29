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
package com.b3dgs.snowcracy.painting;

/**
 * The colors of the picture, opaque.
 */
final class Ink
{
    // CHECKSTYLE OFF: MagicNumber (the table of the colors)
    /** The top of the sky. */
    static final int SKY_TOP = 0xFF0860A0;
    /** The middle of the sky. */
    static final int SKY_MIDDLE = 0xFF1696C4;
    /** The sky over the mountains. */
    static final int SKY_LOW = 0xFF96D8E4;
    /** Snow in the sun. */
    static final int SNOW = 0xFFFFFFFF;
    /** Snow turned away from the sun. */
    static final int SNOW_COOL = 0xFFD6EEF8;
    /** Snow in the shade. */
    static final int SHADE = 0xFF70BEE2;
    /** Snow in the deepest shade. */
    static final int DEEP = 0xFF2880BA;
    /** The shadow of a tree or of a house on bare ground. */
    static final int DUSK = 0xFF26402E;
    /** What hides the far ranges. */
    static final int HAZE = 0xFF96D0E8;
    /** Rock in the sun. */
    static final int ROCK = 0xFFC49C62;
    /** Rock in the shade. */
    static final int ROCK_DARK = 0xFF5C504E;
    /** The strokes on the rock. */
    static final int ROCK_STROKE = 0xFF393238;
    /** The line under a ledge of rock. */
    static final int ROCK_LEDGE = 0xFF332C33;
    /** Conifers. */
    static final int TREE = 0xFF18464A;
    /** Conifers in the sun. */
    static final int TREE_LIT = 0xFF4A8076;
    /** Conifers of the driest ground. */
    static final int TREE_DRY = 0xFF707042;
    /** Water. */
    static final int WATER = 0xFF2CAAC8;
    /** The waves of the water. */
    static final int WATER_DARK = 0xFF2188B0;
    /** Roads. */
    static final int ROAD = 0xFFECDEB8;
    /** The edges of the roads. */
    static final int ROAD_EDGE = 0xFF96826E;
    /** The edges of the streets. */
    static final int STREET_EDGE = 0xFFA89C8E;
    // CHECKSTYLE ON: MagicNumber

    /**
     * Private constructor.
     */
    private Ink()
    {
        super();
    }
}
