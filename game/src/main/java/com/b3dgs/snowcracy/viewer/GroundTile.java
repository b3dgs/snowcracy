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

import com.b3dgs.lionengine.AsyncHandle;
import com.b3dgs.lionengine.AsyncState;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.painting.Look;
import com.b3dgs.snowcracy.painting.Painting;

/**
 * A square part of the mountain painted for one closeness.
 */
final class GroundTile
{
    /** How long it takes to appear, in seconds. */
    private static final double FADE = 0.12;
    /** The closeness it is painted for. */
    private final int level;
    /** The column, in tiles. */
    private final int column;
    /** The line, in tiles. */
    private final int row;
    /** The textures of the renderer. */
    private final TextureStore textures;
    /** Its painting under way, <code>null</code> before. */
    private AsyncHandle<?> work;
    /** What gives its picture under any snow, <code>null</code> when it is not kept. */
    private Painting painting;
    /** The snow and the town it shows, <code>null</code> before the first picture. */
    private Look look;
    /** The texture, <code>null</code> before the first picture. */
    private Integer texture;
    /** How long it is there, in seconds. */
    private double age;
    /** The last step it was useful. */
    private long used;

    /**
     * Create a tile without picture.
     * 
     * @param level The closeness.
     * @param column The column, in tiles.
     * @param row The line, in tiles.
     * @param textures The textures of the renderer.
     */
    GroundTile(int level, int column, int row, TextureStore textures)
    {
        super();
        this.level = level;
        this.column = column;
        this.row = row;
        this.textures = textures;
    }

    /**
     * Take its painting under way.
     * 
     * @param handle The work.
     */
    void setWork(AsyncHandle<?> handle)
    {
        work = handle;
    }

    /**
     * Take what gives its picture.
     * 
     * @param painted The painting, <code>null</code> to forget it.
     */
    void setPainting(Painting painted)
    {
        painting = painted;
    }

    /**
     * Take a picture.
     * 
     * @param pixels The pixels, row by row.
     * @param shown The snow and the town it shows.
     */
    void setPicture(int[] pixels, Look shown)
    {
        final Integer old = texture;
        texture = Integer.valueOf(textures.create(TileArea.SIDE, TileArea.SIDE, pixels));
        look = shown;
        if (old != null)
        {
            textures.release(old.intValue());
        }
    }

    /**
     * Let it appear.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     */
    void update(double stepSeconds)
    {
        if (texture != null)
        {
            age += stepSeconds;
        }
    }

    /**
     * Stop its painting and release its texture.
     */
    void close()
    {
        if (work != null)
        {
            work.cancel();
        }
        painting = null;
        if (texture != null)
        {
            textures.release(texture.intValue());
            texture = null;
        }
    }

    /**
     * Get the closeness it is painted for.
     * 
     * @return The level.
     */
    int getLevel()
    {
        return level;
    }

    /**
     * Get the column.
     * 
     * @return The column, in tiles.
     */
    int getColumn()
    {
        return column;
    }

    /**
     * Get the line.
     * 
     * @return The line, in tiles.
     */
    int getRow()
    {
        return row;
    }

    /**
     * Get what gives its picture under any snow.
     * 
     * @return The painting, <code>null</code> if it is not kept.
     */
    Painting getPainting()
    {
        return painting;
    }

    /**
     * Tell whether it shows another day than today.
     * 
     * @param today The snow and the town of today.
     * @return <code>true</code> if its picture is an old one.
     */
    boolean isOld(Look today)
    {
        return texture != null && !today.equals(look);
    }

    /**
     * Get the texture.
     * 
     * @return The texture, <code>null</code> before the first picture.
     */
    Integer getTexture()
    {
        return texture;
    }

    /**
     * Tell whether it is being painted.
     * 
     * @return <code>true</code> until its picture is ready.
     */
    boolean isPending()
    {
        return work != null && work.getState() == AsyncState.PENDING;
    }

    /**
     * Get how opaque it is.
     * 
     * @return The share, from 0 to 1.
     */
    double getAlpha()
    {
        return Math.min(1, age / FADE);
    }

    /**
     * Get the last step it was useful.
     * 
     * @return The step.
     */
    long getUsed()
    {
        return used;
    }

    /**
     * Tell that it is on the display or may be soon.
     * 
     * @param step The step, an earlier one for a tile less useful.
     */
    void use(long step)
    {
        used = step;
    }
}
