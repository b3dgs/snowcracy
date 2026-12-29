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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.overlay.Sketch;
import com.b3dgs.snowcracy.resort.Resort;

/**
 * The runs, the lifts and the names of a resort drawn for one closeness, in tiles.
 */
final class Drawing
{
    /** The resort. */
    private final Resort resort;
    /** The closeness. */
    private final int level;
    /** What is drawn. */
    private final Sketch sketch;
    /** The tiles. */
    private final List<Tile> tiles = new ArrayList<>();

    /**
     * Create a drawing without tiles.
     * 
     * @param resort The resort.
     * @param level The closeness.
     * @param sketch What is drawn.
     */
    Drawing(Resort resort, int level, Sketch sketch)
    {
        super();
        this.resort = resort;
        this.level = level;
        this.sketch = sketch;
    }

    /**
     * Get the resort.
     * 
     * @return The resort.
     */
    Resort getResort()
    {
        return resort;
    }

    /**
     * Get the closeness.
     * 
     * @return The level.
     */
    int getLevel()
    {
        return level;
    }

    /**
     * Get the tiles of an area that miss.
     * 
     * @param area The area.
     * @return The tiles, without pixels.
     */
    List<Tile> getMissing(TileArea area)
    {
        final List<Tile> missing = new ArrayList<>(0);
        for (int row = area.getFirstRow(); row <= area.getLastRow(); row++)
        {
            for (int column = area.getFirstColumn(); column <= area.getLastColumn(); column++)
            {
                if (!contains(column, row))
                {
                    missing.add(new Tile(column, row));
                }
            }
        }
        return missing;
    }

    /**
     * Paint tiles, on a loading worker.
     * 
     * @param missing The tiles.
     * @param pause The pauses of the painting.
     */
    void paint(List<Tile> missing, Pause pause)
    {
        for (final Tile tile : missing)
        {
            tile.pixels = sketch.paint(tile.column * TileArea.SIDE,
                                       tile.row * TileArea.SIDE,
                                       TileArea.SIDE,
                                       TileArea.SIDE,
                                       pause);
        }
    }

    /**
     * Take tiles that were painted.
     * 
     * @param painted The tiles.
     * @param textures The textures of the renderer.
     */
    void add(List<Tile> painted, TextureStore textures)
    {
        for (final Tile tile : painted)
        {
            if (tile.pixels != null)
            {
                tile.texture = Integer.valueOf(textures.create(TileArea.SIDE, TileArea.SIDE, tile.pixels));
                tile.pixels = null;
            }
            tiles.add(tile);
        }
    }

    /**
     * Forget the tiles out of an area once there are too many.
     * 
     * @param area The area.
     * @param most The most tiles to keep.
     * @param textures The textures of the renderer.
     */
    void trim(TileArea area, int most, TextureStore textures)
    {
        for (int i = tiles.size() - 1; i >= 0 && tiles.size() > most; i--)
        {
            if (!area.contains(tiles.get(i).column, tiles.get(i).row))
            {
                tiles.remove(i).release(textures);
            }
        }
    }

    /**
     * Release the textures.
     * 
     * @param textures The textures of the renderer.
     */
    void close(TextureStore textures)
    {
        for (final Tile tile : tiles)
        {
            tile.release(textures);
        }
        tiles.clear();
    }

    /**
     * Draw the tiles.
     * 
     * @param pen Draws the pictures.
     * @param camera The camera.
     * @param alpha How opaque they are, from 0 to 1.
     */
    void draw(TilePen pen, MapCamera camera, double alpha)
    {
        final boolean resting = !camera.isMoving() && level == camera.getLevel();
        final double scale = resting ? 1 : camera.getScale() / camera.getScale(level);
        final double side = TileArea.SIDE * scale;
        for (int i = 0; i < tiles.size(); i++)
        {
            final Tile tile = tiles.get(i);
            if (tile.texture != null)
            {
                pen.draw(tile.texture.intValue(),
                         TileArea.SIDE,
                         TileArea.SIDE,
                         camera.getLeft() + tile.column * side,
                         camera.getTop() + tile.row * side,
                         scale,
                         alpha);
            }
        }
    }

    /**
     * Tell whether a tile is there.
     * 
     * @param column The column, in tiles.
     * @param row The line, in tiles.
     * @return <code>true</code> if it is, even if nothing is drawn on it.
     */
    private boolean contains(int column, int row)
    {
        for (int i = 0; i < tiles.size(); i++)
        {
            if (tiles.get(i).column == column && tiles.get(i).row == row)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * A square part.
     */
    static final class Tile
    {
        /** The column, in tiles. */
        private final int column;
        /** The line, in tiles. */
        private final int row;
        /** The pixels until they are a texture, <code>null</code> if nothing is drawn there. */
        private int[] pixels;
        /** The texture, <code>null</code> if nothing is drawn there. */
        private Integer texture;

        /**
         * Create a tile.
         * 
         * @param column The column, in tiles.
         * @param row The line, in tiles.
         */
        private Tile(int column, int row)
        {
            super();
            this.column = column;
            this.row = row;
        }

        /**
         * Release its texture.
         * 
         * @param textures The textures of the renderer.
         */
        private void release(TextureStore textures)
        {
            if (texture != null)
            {
                textures.release(texture.intValue());
                texture = null;
            }
        }
    }
}
