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
 * The grains of the paper: each one has its size on a picture of the reference size, and its place in the noise of the
 * area.
 */
enum Grain
{
    /** The edge between light and shade. */
    LIGHT(41, 41, 0),
    /** The long bands of the sky. */
    SKY(190, 7, 0),
    /** The grain of the sky. */
    SKY_FINE(2.3, 2.3, 0),
    /** The waves of the water. */
    WATER(60, 9, 0),
    /** The ice of the water. */
    ICE(45, 5, 7),
    /** Where the ground is broken. */
    BROKEN(30, 21, 40),
    /** The patches of a thin snow. */
    PATCH(26, 13, 20),
    /** The details of these patches. */
    PATCH_FINE(7, 4, 60),
    /** Where the grass ends. */
    HIGH(50, 30, 0),
    /** The dry ground, the same from close. */
    DRY(90, 55, 3),
    /** The tufts of the grass. */
    TUFT(9, 6, 0),
    /** The edge of the rock. */
    FRAY(9, 6, 70),
    /** The details of this edge. */
    FRAY_FINE(3.5, 3, 0),
    /** Where the slopes turn to rock. */
    ROCK(47, 31, 0),
    /** The walls of the far ranges. */
    WALL(74, 46, 4),
    /** The details of these walls. */
    WALL_FINE(27, 20, 90),
    /** The folds of the layers of rock. */
    FOLD(70, 70, 3),
    /** The details of these folds. */
    FOLD_FINE(11, 11, 0),
    /** The warm and the cold rock. */
    WARM(38, 26, 30),
    /** The details of the warm and the cold rock. */
    WARM_FINE(9, 9, 0),
    /** The cracks along the layers. */
    CRACK(7, 5, 40),
    /** The cracks across the layers. */
    BLOCK(9, 5, 60);

    /** The width, in pixels of a picture of the reference size. */
    private final double width;
    /** The height, in pixels of a picture of the reference size. */
    private final double height;
    /** Where it is in the noise of the area. */
    private final int variety;

    /**
     * Create the grain.
     * 
     * @param width The width, in pixels of a picture of the reference size.
     * @param height The height, in pixels of a picture of the reference size.
     * @param variety Where it is in the noise of the area.
     */
    Grain(double width, double height, int variety)
    {
        this.width = width;
        this.height = height;
        this.variety = variety;
    }

    /**
     * Get the width.
     * 
     * @return The width, in pixels of a picture of the reference size.
     */
    double getWidth()
    {
        return width;
    }

    /**
     * Get the height.
     * 
     * @return The height, in pixels of a picture of the reference size.
     */
    double getHeight()
    {
        return height;
    }

    /**
     * Get where it is in the noise of the area.
     * 
     * @return The horizontal place of its first column.
     */
    int getVariety()
    {
        return variety;
    }
}
