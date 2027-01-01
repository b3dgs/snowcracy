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
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.painting.Look;
import com.b3dgs.snowcracy.painting.Painting;

/**
 * The mountain: the whole picture, and over it the tiles painted for the closeness where the camera goes, the nearest
 * to what the player looks at first. The workers then paint ahead what the next zooms would show. The other tiles stay
 * for a while, to be there when the player comes back.
 */
final class GroundLayer
{
    /** The levels painted ahead, against the one of the camera, the most likely first. */
    private static final int[] AHEAD =
    {
        1, -1, 2
    };
    /** How long they stay the same before what is not on the display follows it, in seconds. */
    private static final double CALM = 0.5;
    /** How long a closeness is the one asked before it is painted, in seconds: a turn of the wheel asks for several. */
    private static final double SETTLE = 0.1;
    /** How long the map and the pointer stay still before the next zooms are painted ahead, in seconds. */
    private static final double STAY = 0.2;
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
    /** The tiles the display would show after each zoom of {@link #AHEAD}. */
    private final TileArea[] nexts = new TileArea[AHEAD.length];
    /** The view, <code>null</code> before the first one. */
    private MapView view;
    /** The texture of the whole picture, <code>null</code> before the first one. */
    private Integer whole;
    /** The snow and the town this picture shows. */
    private Look wholeLook;
    /** The snow and the town of today. */
    private Look look;
    /** Their change under way, <code>null</code> if there is none. */
    private AsyncHandle<int[][]> changing;
    /** How long they are the same, in seconds. */
    private double same;
    /** The closeness asked. */
    private int asked;
    /** How long it is, in seconds. */
    private double settled;
    /** The column of the map the player looks at. */
    private double lookedX;
    /** The line of the map the player looks at. */
    private double lookedY;
    /** How long it is, in seconds. */
    private double still;
    /** The steps since the start, counted by more than the levels painted ahead. */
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
        for (int i = 0; i < nexts.length; i++)
        {
            nexts[i] = new TileArea();
        }
    }

    /**
     * Take a view.
     * 
     * @param opened The view.
     * @param pixels The whole picture.
     * @param shown The snow and the town it shows.
     */
    void open(MapView opened, int[] pixels, Look shown)
    {
        close();
        view = opened;
        look = shown;
        setWhole(pixels, shown);
    }

    /**
     * Forget the view.
     */
    void close()
    {
        if (changing != null)
        {
            changing.cancel();
            changing = null;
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
     * Take the snow and the town of today.
     * 
     * @param today The snow and the town.
     */
    void setLook(Look today)
    {
        look = today;
        same = 0;
    }

    /**
     * Get the snow and the town of today.
     * 
     * @return The snow and the town.
     */
    Look getLook()
    {
        return look;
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
     */
    void update(double stepSeconds, MapCamera camera)
    {
        steps += AHEAD.length + 1L;
        same += stepSeconds;
        for (int i = 0; i < tiles.size(); i++)
        {
            tiles.get(i).update(stepSeconds);
        }
        final int level = camera.getLevel();
        rest(stepSeconds, camera);
        area.set(camera, level, true);
        seen.set(camera, level, false);
        if (!workers.isSingle())
        {
            for (int i = 0; i < nexts.length; i++)
            {
                nexts[i].set(camera, getAhead(level, i), false);
            }
        }
        else if (camera.isMoving())
        {
            return;
        }
        useTiles(level);
        if (changing == null || changing.getState() != AsyncState.PENDING)
        {
            changeLook();
        }
        paint(level);
    }

    /**
     * Measure how long the player asks for the same thing.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     * @param camera The camera.
     */
    private void rest(double stepSeconds, MapCamera camera)
    {
        final int level = camera.getLevel();
        settled = level == asked ? settled + stepSeconds : 0;
        asked = level;
        final double x = camera.getFocusX() - camera.getLeft();
        final double y = camera.getFocusY() - camera.getTop();
        final boolean there = Double.compare(x, lookedX) == 0 && Double.compare(y, lookedY) == 0;
        still = there && !camera.isMoving() ? still + stepSeconds : 0;
        lookedX = x;
        lookedY = y;
    }

    /**
     * Get a level painted ahead.
     * 
     * @param level The closeness.
     * @param index The index in {@link #AHEAD}.
     * @return The level, the same one if there is none further.
     */
    private static int getAhead(int level, int index)
    {
        return Maths.clamp(level + AHEAD[index], 0, MapCamera.LEVELS - 1);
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
            if (!camera.isMoving() && !isPainted(camera.getScale()))
            {
                return;
            }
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
     * @param shown The snow and the town it shows.
     */
    private void setWhole(int[] pixels, Look shown)
    {
        final Integer old = whole;
        whole = Integer.valueOf(textures.create(view.getWidth(), view.getHeight(), pixels));
        wholeLook = shown;
        if (old != null)
        {
            textures.release(old.intValue());
        }
    }

    /**
     * Keep the tiles of the display, those painted ahead and the last ones seen. A single worker keeps what changes
     * their snow for those of the display only.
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
            else if (!workers.isSingle())
            {
                useAhead(tile, level);
            }
            else
            {
                tile.setPainting(null);
                if (tile.isOld(look))
                {
                    remove(i);
                }
            }
        }
        while (tiles.size() > area.getCount() + workers.getSpare())
        {
            remove(getOldest());
        }
    }

    /**
     * Keep a tile that a zoom would show.
     * 
     * @param tile The tile, not on the display.
     * @param level The closeness.
     */
    private void useAhead(GroundTile tile, int level)
    {
        for (int i = nexts.length - 1; i >= 0; i--)
        {
            if (tile.getLevel() == getAhead(level, i) && nexts[i].contains(tile.getColumn(), tile.getRow()))
            {
                tile.use(steps - 1 - i);
            }
        }
    }

    /**
     * Get the tile that was not useful for the longest time.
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
     * Give the snow and the town of today to the whole picture and to the tiles of the display, all at once.
     */
    private void changeLook()
    {
        final List<GroundTile> old = new ArrayList<>(0);
        for (int i = 0; i < tiles.size(); i++)
        {
            final GroundTile tile = tiles.get(i);
            if (tile.getUsed() == steps && tile.getPainting() != null && tile.isOld(look))
            {
                old.add(tile);
            }
        }
        if (!look.equals(wholeLook) || !old.isEmpty())
        {
            final MapView shown = view;
            final Look today = look;
            final Painting[] paintings = old.stream().map(GroundTile::getPainting).toArray(Painting[]::new);
            changing = workers.submit(() -> drawLook(shown, paintings, today), pictures ->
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
     * @param today The snow and the town.
     * @return The pictures of the tiles, then the whole one.
     */
    private static int[][] drawLook(MapView view, Painting[] paintings, Look today)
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
     * Start to paint the tiles that miss: as many as there are workers for those of the display, few at the same time
     * for those around it, then for those of the next zooms once the player stays there.
     * 
     * @param level The closeness.
     */
    private void paint(int level)
    {
        if (settled < SETTLE)
        {
            return;
        }
        if (isPainted(area.getScale()))
        {
            paint(seen, level, steps, workers.getFree());
        }
        final boolean stays = !workers.isSingle() && still >= STAY;
        if (stays)
        {
            paintNext(level, 0);
        }
        if (isPainted(area.getScale()))
        {
            paint(area, level, steps, workers.getQuiet());
        }
        for (int i = 1; stays && i < nexts.length; i++)
        {
            paintNext(level, i);
        }
    }

    /**
     * Start to paint the tiles of a next zoom.
     * 
     * @param level The closeness.
     * @param index The index in {@link #AHEAD}.
     */
    private void paintNext(int level, int index)
    {
        final int next = getAhead(level, index);
        if (next != level && isPainted(nexts[index].getScale()))
        {
            paint(nexts[index], next, steps - 1 - index, workers.getQuiet());
        }
    }

    /**
     * Start to paint the tiles of an area.
     * 
     * @param wanted The area.
     * @param level Its closeness.
     * @param use How useful its tiles are, as a step.
     * @param count The most tiles to start.
     */
    private void paint(TileArea wanted, int level, long use, int count)
    {
        for (int i = 0; i < count; i++)
        {
            final GroundTile tile = findMissing(wanted, level, use);
            if (tile == null)
            {
                return;
            }
            paint(tile, wanted.getScale());
        }
    }

    /**
     * Find the tile to paint first.
     * 
     * @param wanted The area.
     * @param level Its closeness.
     * @param use How useful its tiles are, as a step.
     * @return The nearest to what the player looks at, <code>null</code> if none misses or none more can be kept.
     */
    private GroundTile findMissing(TileArea wanted, int level, long use)
    {
        GroundTile found = null;
        int foundColumn = -1;
        int foundRow = -1;
        double best = Double.MAX_VALUE;
        for (int row = wanted.getFirstRow(); row <= wanted.getLastRow(); row++)
        {
            for (int column = wanted.getFirstColumn(); column <= wanted.getLastColumn(); column++)
            {
                final double distance = wanted.getDistance(column, row);
                final GroundTile tile = distance < best ? find(level, column, row) : null;
                if (distance < best && isMissing(tile, use))
                {
                    best = distance;
                    found = tile;
                    foundColumn = column;
                    foundRow = row;
                }
            }
        }
        if (found == null && foundColumn >= 0 && makeRoom(use))
        {
            found = new GroundTile(level, foundColumn, foundRow, textures);
            found.use(use);
            tiles.add(found);
        }
        return found;
    }

    /**
     * Make room for a tile, in place of a less useful one if there are too many.
     * 
     * @param use How useful it is, as a step.
     * @return <code>false</code> if all the others are more useful.
     */
    private boolean makeRoom(long use)
    {
        if (use == steps || tiles.size() < area.getCount() + workers.getSpare())
        {
            return true;
        }
        final int oldest = getOldest();
        final boolean old = tiles.get(oldest).getUsed() < use;
        if (old)
        {
            remove(oldest);
        }
        return old;
    }

    /**
     * Tell whether a tile has to be painted.
     * 
     * @param tile The tile, <code>null</code> if there is none.
     * @param use How useful it is, as a step.
     * @return <code>true</code> if it has to be.
     */
    private boolean isMissing(GroundTile tile, long use)
    {
        if (tile == null)
        {
            return true;
        }
        final boolean free = use == steps ? tile.getPainting() == null : same >= CALM;
        return free && tile.isOld(look) && !tile.isPending();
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
     * Start to paint a tile, or only to change its snow and its town if it was painted before.
     * 
     * @param tile The tile.
     * @param scale The pixels of the display for one of the picture at its closeness.
     */
    private void paint(GroundTile tile, double scale)
    {
        final MapView shown = view;
        final Look today = look;
        final Painting known = tile.getPainting();
        tile.setWork(workers.submit(() ->
        {
            final Painting painting = known == null ? shown.paintGround(scale,
                                                                        tile.getColumn() * TileArea.SIDE,
                                                                        tile.getRow() * TileArea.SIDE,
                                                                        TileArea.SIDE)
                                                    : known;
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
