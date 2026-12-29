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

/**
 * The tiles of a level that the display shows, and a few around it.
 */
final class TileArea
{
    /** The side of a tile, in pixels. */
    static final int SIDE = 512;
    /** The pixels around the display whose tiles are prepared too: they are there when the map moves. */
    private static final int MARGIN = 200;
    /** The size of the map at this level. */
    private double scale = 1;
    /** The first column on the display. */
    private int firstColumn;
    /** The last column on the display. */
    private int lastColumn = -1;
    /** The first line on the display. */
    private int firstRow;
    /** The last line on the display. */
    private int lastRow = -1;
    /** The column of the map the player looks at, in pixels. */
    private double focusX;
    /** The line of the map the player looks at, in pixels. */
    private double focusY;

    /**
     * Create an empty area.
     */
    TileArea()
    {
        super();
    }

    /**
     * Create the same area as another one.
     * 
     * @param other The other one.
     */
    TileArea(TileArea other)
    {
        super();
        scale = other.scale;
        firstColumn = other.firstColumn;
        lastColumn = other.lastColumn;
        firstRow = other.firstRow;
        lastRow = other.lastRow;
        focusX = other.focusX;
        focusY = other.focusY;
    }

    /**
     * Create the area of the whole map.
     * 
     * @param frame The place of the whole map.
     */
    TileArea(PictureFrame frame)
    {
        super();
        scale = frame.scale();
        focusX = frame.width() * scale / 2;
        focusY = frame.height() * scale / 2;
        lastColumn = getLast(2 * focusX, 2 * focusX);
        lastRow = getLast(2 * focusY, 2 * focusY);
    }

    /**
     * Take what a camera shows once it rests at a level.
     * 
     * @param camera The camera.
     * @param level The level: the one where it rests or goes, or another one it could go to next.
     * @param around <code>true</code> to take the tiles around the display too.
     */
    void set(MapCamera camera, int level, boolean around)
    {
        final int margin = around ? MARGIN : 0;
        final PictureFrame frame = camera.getFrame();
        final double left = camera.getLeft(level);
        final double top = camera.getTop(level);
        scale = camera.getScale(level);
        firstColumn = getFirst(-left - margin);
        firstRow = getFirst(-top - margin);
        lastColumn = getLast(camera.getWidth() - left + margin, frame.width() * scale);
        lastRow = getLast(camera.getHeight() - top + margin, frame.height() * scale);
        focusX = camera.getFocusX() - left;
        focusY = camera.getFocusY() - top;
    }

    /**
     * Get the size of the map at this level.
     * 
     * @return The pixels of the display for one of the picture.
     */
    double getScale()
    {
        return scale;
    }

    /**
     * Get the first column.
     * 
     * @return The column, in tiles.
     */
    int getFirstColumn()
    {
        return firstColumn;
    }

    /**
     * Get the last column.
     * 
     * @return The column, in tiles.
     */
    int getLastColumn()
    {
        return lastColumn;
    }

    /**
     * Get the first line.
     * 
     * @return The line, in tiles.
     */
    int getFirstRow()
    {
        return firstRow;
    }

    /**
     * Get the last line.
     * 
     * @return The line, in tiles.
     */
    int getLastRow()
    {
        return lastRow;
    }

    /**
     * Get the number of tiles.
     * 
     * @return The count.
     */
    int getCount()
    {
        return (lastColumn - firstColumn + 1) * (lastRow - firstRow + 1);
    }

    /**
     * Tell whether a tile of this level is in the area.
     * 
     * @param column The column, in tiles.
     * @param row The line, in tiles.
     * @return <code>true</code> if it is.
     */
    boolean contains(int column, int row)
    {
        return column >= firstColumn && column <= lastColumn && row >= firstRow && row <= lastRow;
    }

    /**
     * Get how far a tile is from what the player looks at.
     * 
     * @param column The column, in tiles.
     * @param row The line, in tiles.
     * @return The square of the distance, in pixels.
     */
    double getDistance(int column, int row)
    {
        final double x = (column + 0.5) * SIDE - focusX;
        final double y = (row + 0.5) * SIDE - focusY;
        return x * x + y * y;
    }

    /**
     * Get the tile where the display starts.
     * 
     * @param start The first pixel.
     * @return The tile.
     */
    private static int getFirst(double start)
    {
        return (int) Math.floor(Math.max(0, start) / SIDE);
    }

    /**
     * Get the tile where the display or the map ends.
     * 
     * @param end The pixel after the last one of the display.
     * @param size The size of the map, in pixels.
     * @return The tile.
     */
    private static int getLast(double end, double size)
    {
        return (int) Math.ceil(Math.min(end, size) / SIDE) - 1;
    }
}
