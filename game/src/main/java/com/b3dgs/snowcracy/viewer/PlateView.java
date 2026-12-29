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

import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.overlay.Plate;

/**
 * Shows a picture that stays at its place when the map moves.
 */
final class PlateView
{
    /** The textures of the renderer. */
    private final TextureStore textures;
    /** The picture, <code>null</code> before the first one. */
    private Plate plate;
    /** Its texture. */
    private int texture;

    /**
     * Create the view without picture.
     * 
     * @param textures The textures of the renderer.
     */
    PlateView(TextureStore textures)
    {
        super();
        this.textures = textures;
    }

    /**
     * Take a picture.
     * 
     * @param shown The picture.
     */
    void show(Plate shown)
    {
        close();
        plate = shown;
        texture = textures.create(shown.getWidth(), shown.getHeight(), shown.getPixels());
    }

    /**
     * Forget the picture.
     */
    void close()
    {
        if (plate != null)
        {
            textures.release(texture);
            plate = null;
        }
    }

    /**
     * Draw the picture.
     * 
     * @param pen Draws it.
     * @param x The column of the left of the whole map.
     * @param y The line of the top of the whole map.
     * @param alpha How opaque it is, nothing is drawn from 0.
     */
    void draw(TilePen pen, double x, double y, double alpha)
    {
        if (plate != null)
        {
            pen.draw(texture, plate.getWidth(), plate.getHeight(), x + plate.getX(), y + plate.getY(), 1, alpha);
        }
    }
}
