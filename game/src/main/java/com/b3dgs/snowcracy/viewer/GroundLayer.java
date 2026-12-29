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

import com.b3dgs.lionengine.AsyncHandle;
import com.b3dgs.lionengine.AsyncState;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.painting.Painting;
import com.b3dgs.snowcracy.terrain.SnowDepths;

/**
 * The mountain: the whole picture, and over it the tiles painted for the closeness of the camera, the nearest to the
 * middle of the display first. The tiles of the other closenesses stay for a while, to be there when the player comes
 * back.
 */
final class GroundLayer
{
    /** The tiles kept more than those of the display. */
    private static final int SPARE = 24;
    /** The textures of the renderer. */
    private final TextureStore textures;
    /** The workers. */
    private final Workers workers;
    /** The tiles. */
    private final List<GroundTile> tiles = new ArrayList<>();
    /** The tiles on the display and around it. */
    private final TileArea area = new TileArea();
    /** The tiles on the display. */
    private final TileArea seen = new TileArea();
    /** The view, <code>null</code> before the first one. */
    private MapView view;
    /** The texture of the whole picture, <code>null</code> before the first one. */
    private Integer whole;
    /** The snow this picture shows. */
    private SnowDepths wholeSnow;
    /** The snow of today. */
    private SnowDepths snow;
    /** The change of the snow under way, <code>null</code> if there is none. */
    private AsyncHandle<int[][]> snowing;
    /** The steps since the start. */
    private long steps;

    /**
     * Create the layer.
     * 
     * @param textures The textures of the renderer.
     * @param workers The workers.
     */
    GroundLayer(TextureStore textures, Workers workers)
    {
        super();
        this.textures = textures;
        this.workers = workers;
    }

    /**
     * Take a view.
     * 
     * @param opened The view.
     * @param pixels The whole picture.
     * @param shown The snow it shows.
     */
    void open(MapView opened, int[] pixels, SnowDepths shown)
    {
        close();
        view = opened;
        snow = shown;
        setWhole(pixels, shown);
    }

    /**
     * Forget the view.
     */
    void close()
    {
        if (snowing != null)
        {
            snowing.cancel();
            snowing = null;
        }
        tiles.forEach(GroundTile::close);
        tiles.clear();
        if (whole != null)
        {
            textures.release(whole.intValue());
            whole = null;
        }
    }

    /**
     * Take the snow of today.
     * 
     * @param today The snow.
     */
    void setSnow(SnowDepths today)
    {
        snow = today;
    }

    /**
     * Get the snow of today.
     * 
     * @return The snow.
     */
    SnowDepths getSnow()
    {
        return snow;
    }

    /**
     * Get the size of the marks over the view.
     * 
     * @return The pixels for one of the picture they are drawn for.
     */
    double getUnit()
    {
        return view.getUnit();
    }

    /**
     * Tell whether it shows a view.
     * 
     * @return <code>true</code> if it does.
     */
    boolean isOpen()
    {
        return whole != null;
    }

    /**
     * Prepare what the camera shows.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     * @param camera The camera.
     * @param busy <code>true</code> if the workers have something more urgent to do than a tile.
     */
    void update(double stepSeconds, MapCamera camera, boolean busy)
    {
        steps++;
        for (int i = 0; i < tiles.size(); i++)
        {
            tiles.get(i).update(stepSeconds);
        }
        if (!camera.isMoving())
        {
            area.set(camera, true);
            seen.set(camera, false);
            useTiles(camera.getLevel());
            if (snowing == null || snowing.getState() != AsyncState.PENDING)
            {
                changeSnow();
            }
            if (!busy && isPainted(area.getScale()))
            {
                paint(camera.getLevel());
            }
        }
    }

    /**
     * Draw the mountain.
     * 
     * @param pen Draws the pictures.
     * @param camera The camera.
     */
    void draw(TilePen pen, MapCamera camera)
    {
        final int level = camera.getLevel();
        if (camera.isMoving() || !isCovered(level))
        {
            final PictureFrame frame = camera.getFrame();
            pen.draw(whole.intValue(),
                     frame.width(),
                     frame.height(),
                     camera.getLeft(),
                     camera.getTop(),
                     camera.getScale(),
                     1);
            for (int distance = MapCamera.LEVELS - 1; distance > 0; distance--)
            {
                draw(pen, camera, level - distance);
                draw(pen, camera, level + distance);
            }
        }
        draw(pen, camera, level);
    }

    /**
     * Get the number of tiles.
     * 
     * @return The count, those being painted included.
     */
    int getCount()
    {
        return tiles.size();
    }

    /**
     * Tell whether all the tiles on the display are there.
     * 
     * @param level The closeness.
     * @return <code>true</code> if nothing is seen under them.
     */
    boolean isCovered(int level)
    {
        if (!isPainted(seen.getScale()))
        {
            return false;
        }
        int count = 0;
        for (int i = 0; i < tiles.size(); i++)
        {
            final GroundTile tile = tiles.get(i);
            if (tile.getLevel() == level && tile.getAlpha() >= 1 && seen.contains(tile.getColumn(), tile.getRow()))
            {
                count++;
            }
        }
        return count >= seen.getCount();
    }

    /**
     * Tell whether a size has its tiles.
     * 
     * @param scale The pixels of the display for one of the picture.
     * @return <code>false</code> if the whole picture is large enough.
     */
    private static boolean isPainted(double scale)
    {
        return scale > 1;
    }

    /**
     * Take the whole picture.
     * 
     * @param pixels The pixels, row by row.
     * @param shown The snow it shows.
     */
    private void setWhole(int[] pixels, SnowDepths shown)
    {
        final Integer old = whole;
        whole = Integer.valueOf(textures.create(view.getWidth(), view.getHeight(), pixels));
        wholeSnow = shown;
        if (old != null)
        {
            textures.release(old.intValue());
        }
    }

    /**
     * Keep the tiles of the display and the last ones seen, and what changes their snow for those of the display only,
     * as it takes much memory.
     * 
     * @param level The closeness.
     */
    private void useTiles(int level)
    {
        for (int i = tiles.size() - 1; i >= 0; i--)
        {
            final GroundTile tile = tiles.get(i);
            if (tile.getLevel() == level && area.contains(tile.getColumn(), tile.getRow()))
            {
                tile.use(steps);
            }
            else
            {
                tile.setPainting(null);
                if (tile.isOld(snow))
                {
                    remove(i);
                }
            }
        }
        while (tiles.size() > area.getCount() + SPARE)
        {
            remove(getOldest());
        }
    }

    /**
     * Get the tile that was not on the display for the longest time.
     * 
     * @return Its index.
     */
    private int getOldest()
    {
        int oldest = 0;
        for (int i = 1; i < tiles.size(); i++)
        {
            if (tiles.get(i).getUsed() < tiles.get(oldest).getUsed())
            {
                oldest = i;
            }
        }
        return oldest;
    }

    /**
     * Remove a tile.
     * 
     * @param index Its index.
     */
    private void remove(int index)
    {
        tiles.remove(index).close();
    }

    /**
     * Give the snow of today to the whole picture and to the tiles of the display, all at once.
     */
    private void changeSnow()
    {
        final List<GroundTile> old = new ArrayList<>(0);
        for (int i = 0; i < tiles.size(); i++)
        {
            final GroundTile tile = tiles.get(i);
            if (tile.getPainting() != null && tile.isOld(snow))
            {
                old.add(tile);
            }
        }
        if (!snow.equals(wholeSnow) || !old.isEmpty())
        {
            final MapView shown = view;
            final SnowDepths today = snow;
            final Painting[] paintings = old.stream().map(GroundTile::getPainting).toArray(Painting[]::new);
            snowing = workers.submit(() -> drawSnow(shown, paintings, today), pictures ->
            {
                setWhole(pictures[old.size()], today);
                for (int i = 0; i < paintings.length; i++)
                {
                    if (old.get(i).getPainting() != null)
                    {
                        old.get(i).setPicture(pictures[i], today);
                    }
                }
            });
        }
    }

    /**
     * Draw the pictures of a day, on a loading worker.
     * 
     * @param view The view.
     * @param paintings The tiles.
     * @param today The snow.
     * @return The pictures of the tiles, then the whole one.
     */
    private static int[][] drawSnow(MapView view, Painting[] paintings, SnowDepths today)
    {
        final int[][] pictures = new int[paintings.length + 1][];
        for (int i = 0; i < paintings.length; i++)
        {
            pictures[i] = paintings[i].draw(today);
        }
        pictures[paintings.length] = view.drawGround(today);
        return pictures;
    }

    /**
     * Start to paint the tiles that miss, as many as there are workers.
     * 
     * @param level The closeness.
     */
    private void paint(int level)
    {
        int free = workers.getCount();
        for (int i = 0; i < tiles.size(); i++)
        {
            if (tiles.get(i).isPending())
            {
                free--;
            }
        }
        while (free > 0)
        {
            final GroundTile tile = findMissing(level);
            if (tile == null)
            {
                return;
            }
            paint(tile);
            free--;
        }
    }

    /**
     * Find the tile to paint first.
     * 
     * @param level The closeness.
     * @return The nearest to the middle of the display, <code>null</code> if none misses.
     */
    private GroundTile findMissing(int level)
    {
        GroundTile found = null;
        int foundColumn = -1;
        int foundRow = -1;
        double best = Double.MAX_VALUE;
        for (int row = area.getFirstRow(); row <= area.getLastRow(); row++)
        {
            for (int column = area.getFirstColumn(); column <= area.getLastColumn(); column++)
            {
                final double distance = area.getDistance(column, row);
                final GroundTile tile = find(level, column, row);
                if (distance < best && isMissing(tile))
                {
                    best = distance;
                    found = tile;
                    foundColumn = column;
                    foundRow = row;
                }
            }
        }
        if (found == null && foundColumn >= 0)
        {
            found = new GroundTile(level, foundColumn, foundRow, textures);
            found.use(steps);
            tiles.add(found);
        }
        return found;
    }

    /**
     * Tell whether a tile has to be painted.
     * 
     * @param tile The tile, <code>null</code> if there is none.
     * @return <code>true</code> if it has to be.
     */
    private boolean isMissing(GroundTile tile)
    {
        return tile == null || tile.isOld(snow) && tile.getPainting() == null && !tile.isPending();
    }

    /**
     * Find a tile.
     * 
     * @param level The closeness.
     * @param column The column, in tiles.
     * @param row The line, in tiles.
     * @return The tile, <code>null</code> if there is none.
     */
    private GroundTile find(int level, int column, int row)
    {
        for (int i = 0; i < tiles.size(); i++)
        {
            final GroundTile tile = tiles.get(i);
            if (tile.getLevel() == level && tile.getColumn() == column && tile.getRow() == row)
            {
                return tile;
            }
        }
        return null;
    }

    /**
     * Start to paint a tile.
     * 
     * @param tile The tile.
     */
    private void paint(GroundTile tile)
    {
        final MapView shown = view;
        final SnowDepths today = snow;
        final double scale = area.getScale();
        tile.setWork(workers.submit(() ->
        {
            final Painting painting = shown.paintGround(scale,
                                                        tile.getColumn() * TileArea.SIDE,
                                                        tile.getRow() * TileArea.SIDE,
                                                        TileArea.SIDE);
            return new Painted(painting, painting.draw(today));
        }, painted ->
        {
            tile.setPainting(painted.painting);
            tile.setPicture(painted.pixels, today);
        }));
    }

    /**
     * Draw the tiles of a closeness.
     * 
     * @param pen Draws the pictures.
     * @param camera The camera.
     * @param level The closeness.
     */
    private void draw(TilePen pen, MapCamera camera, int level)
    {
        final boolean resting = !camera.isMoving() && level == camera.getLevel();
        final double scale = resting ? 1 : camera.getScale() / camera.getScale(level);
        final double side = TileArea.SIDE * scale;
        for (int i = 0; i < tiles.size(); i++)
        {
            final GroundTile tile = tiles.get(i);
            if (tile.getLevel() == level && tile.getTexture() != null)
            {
                pen.draw(tile.getTexture().intValue(),
                         TileArea.SIDE,
                         TileArea.SIDE,
                         camera.getLeft() + tile.getColumn() * side,
                         camera.getTop() + tile.getRow() * side,
                         scale,
                         tile.getAlpha());
            }
        }
    }

    /**
     * A tile just painted.
     */
    private static final class Painted
    {
        /** What gives its picture under any snow. */
        private final Painting painting;
        /** Its picture. */
        private final int[] pixels;

        /**
         * Create the result.
         * 
         * @param painting What gives its picture under any snow.
         * @param pixels Its picture.
         */
        private Painted(Painting painting, int[] pixels)
        {
            super();
            this.painting = painting;
            this.pixels = pixels;
        }
    }
}
