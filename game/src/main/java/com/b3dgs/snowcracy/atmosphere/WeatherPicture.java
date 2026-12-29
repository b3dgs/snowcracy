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
package com.b3dgs.snowcracy.atmosphere;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.render.TextureStore;

/**
 * A picture of the weather, cut in cells of the same size.
 * 
 * @param texture The texture.
 * @param width The width of a cell, in pixels.
 * @param height The height of a cell, in pixels.
 */
record WeatherPicture(int texture, int width, int height)
{
    /** The number of cells of the pictures that have some. */
    static final int CELLS = 4;
    /** Spreads the sizes of the particles over the cells. */
    private static final double SPREAD = 7919;

    /**
     * Create a picture of cells beside each other.
     * 
     * @param textures The textures of the renderer.
     * @param pixels The picture.
     * @return The picture.
     */
    static WeatherPicture ofColumns(TextureStore textures, PixelBuffer pixels)
    {
        return new WeatherPicture(create(textures, pixels), pixels.getWidth() / CELLS, pixels.getHeight());
    }

    /**
     * Create a picture of cells under each other.
     * 
     * @param textures The textures of the renderer.
     * @param pixels The picture.
     * @return The picture.
     */
    static WeatherPicture ofRows(TextureStore textures, PixelBuffer pixels)
    {
        return new WeatherPicture(create(textures, pixels), pixels.getWidth(), pixels.getHeight() / CELLS);
    }

    /**
     * Create a picture of one cell.
     * 
     * @param textures The textures of the renderer.
     * @param pixels The picture.
     * @return The picture.
     */
    static WeatherPicture of(TextureStore textures, PixelBuffer pixels)
    {
        return new WeatherPicture(create(textures, pixels), pixels.getWidth(), pixels.getHeight());
    }

    /**
     * Get the cell of a particle, always the same one while it lives.
     * 
     * @param size Its size when it was born.
     * @return The index of the cell.
     */
    static int getCell(double size)
    {
        return (int) (size * SPREAD) % CELLS;
    }

    /**
     * Create the texture of a picture.
     * 
     * @param textures The textures of the renderer.
     * @param pixels The picture.
     * @return The texture.
     */
    private static int create(TextureStore textures, PixelBuffer pixels)
    {
        return textures.create(pixels.getWidth(), pixels.getHeight(), pixels.copyPixels());
    }
}
