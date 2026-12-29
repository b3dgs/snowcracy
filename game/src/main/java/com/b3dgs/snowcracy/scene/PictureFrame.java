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
package com.b3dgs.snowcracy.scene;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * Where the picture of the map is in the frame, and its size: the largest place of a paper map in the middle of the
 * frame, painted with one pixel per pixel of the frame, but on a very large or a very small one.
 * 
 * @param x The first column, in pixels of the frame.
 * @param y The first line, in pixels of the frame.
 * @param width The width of the picture, in its own pixels.
 * @param height The height of the picture, in its own pixels.
 * @param scale The pixels of the frame for a pixel of the picture.
 */
record PictureFrame(float x, float y, int width, int height, float scale)
{
    /** The narrowest picture, its width for a height of 1. */
    private static final double MIN_ASPECT = 1.5;
    /** The widest picture, its width for a height of 1. */
    private static final double MAX_ASPECT = 16.0 / 9;
    /** The smallest width of a picture, in pixels: the names have no room under it. */
    private static final int MIN_WIDTH = 960;
    /** The largest width of a picture, in pixels: a larger one would take too much time and memory. */
    private static final int MAX_WIDTH = 2560;

    /**
     * Get the column of the picture at a column of the frame.
     * 
     * @param frameX The column, in pixels of the frame.
     * @return The column, in pixels of the picture.
     */
    double getPictureX(double frameX)
    {
        return (frameX - x) / scale;
    }

    /**
     * Get the line of the picture at a line of the frame.
     * 
     * @param frameY The line, in pixels of the frame.
     * @return The line, in pixels of the picture.
     */
    double getPictureY(double frameY)
    {
        return (frameY - y) / scale;
    }

    /**
     * Place the picture.
     * 
     * @param frameWidth The width of the frame, in pixels.
     * @param frameHeight The height of the frame, in pixels.
     * @return The place.
     */
    static PictureFrame of(int frameWidth, int frameHeight)
    {
        final double aspect = Maths.clamp(frameWidth / (double) frameHeight, MIN_ASPECT, MAX_ASPECT);
        final double shownWidth = Math.min(frameWidth, frameHeight * aspect);
        final int width = Maths.clamp((int) Math.round(shownWidth), MIN_WIDTH, MAX_WIDTH);
        final int height = (int) Math.round(width / aspect);
        final double scale = shownWidth / width;
        return new PictureFrame((float) Math.floor((frameWidth - width * scale) / 2),
                                (float) Math.floor((frameHeight - height * scale) / 2),
                                width,
                                height,
                                (float) scale);
    }
}
