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

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.map.Elevations;
import com.b3dgs.snowcracy.map.Neighbor;

/**
 * The ground of a panel of the map as the shaders read it: its heights, and the directions its slopes look at. It is
 * drawn over the panel, wherever the camera is.
 */
public final class GroundPicture
{
    /** The textures. */
    private final TextureStore textures;
    /** The ground. */
    private final Elevations ground;
    /** Where the panel is. */
    private final MapCamera camera;
    /** The number of the panel, 0 for the first one. */
    private final int panel;
    /** The heights. */
    private final int heights;
    /** The directions of the slopes, <code>null</code> if they are not needed. */
    private final Integer slopes;

    /**
     * Create the pictures.
     * 
     * @param textures The textures.
     * @param ground The ground.
     * @param camera Where the panel is.
     * @param panel The number of the panel, 0 for the first one.
     * @param facing Whether the directions of the slopes are needed.
     */
    public GroundPicture(TextureStore textures, Elevations ground, MapCamera camera, int panel, boolean facing)
    {
        super();
        this.textures = textures;
        this.ground = ground;
        this.camera = camera;
        // The other side of the map stands alone.
        this.panel = panel == Neighbor.OPPOSITE ? 0 : panel;
        heights = textures.create(ground.getWidth(), ground.getHeight(), ground.getPixels());
        slopes = facing ? Integer.valueOf(textures.create(ground.getWidth(), ground.getHeight(), ground.getSlopes()))
                        : null;
    }

    /**
     * Release the pictures.
     */
    public void close()
    {
        textures.release(heights);
        if (slopes != null)
        {
            textures.release(slopes.intValue());
        }
    }

    /**
     * Tell whether the panel is on the display.
     * 
     * @return <code>true</code> if it is.
     */
    public boolean isShown()
    {
        return camera.isShown(0, 0);
    }

    /**
     * Get the number of the panel.
     * 
     * @return The number, 0 for the first one.
     */
    public int getPanel()
    {
        return panel;
    }

    /**
     * Get the ground.
     * 
     * @return The ground.
     */
    public Elevations getGround()
    {
        return ground;
    }

    /**
     * Get the directions of the slopes, for a ground that has them.
     * 
     * @return The texture.
     */
    public int getSlopes()
    {
        return slopes.intValue();
    }

    /**
     * Draw the heights over the panel. A material can follow.
     * 
     * @param commands The frame.
     */
    public void draw(CommandBuffer commands)
    {
        final double scale = camera.getScale() * ground.getStep();
        commands.add(heights, 0, 0, ground.getWidth(), ground.getHeight())
                .position((float) camera.getLeft(), (float) camera.getTop())
                .scale((float) (scale * ground.getStretch()), (float) scale);
    }
}
