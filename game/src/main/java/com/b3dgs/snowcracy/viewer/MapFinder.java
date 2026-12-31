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

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * Moves the map, and brings it closer if needed, until a place of it is not under a button or a panel.
 */
public final class MapFinder
{
    /** The most levels it comes closer at once. */
    private static final int CLOSER = 3;
    /** The columns tried on the display. */
    private static final int COLUMNS = 48;
    /** The lines tried on the display. */
    private static final int LINES = 27;
    /** The number of moves before it gives up. */
    private static final int TRIES = 3;
    /** How fast the map moves, in shares of what is left per second. */
    private static final double SPEED = 8;
    /** What is left of a move when it ends, in pixels. */
    private static final double END = 0.5;

    /** The moves left. */
    private int moves;
    /** What is left to the right, in pixels. */
    private double right;
    /** What is left to the bottom, in pixels. */
    private double down;
    /** Where the map was left, not a number when it is not known. */
    private double last = Double.NaN;

    /**
     * Create the finder, which looks for nothing.
     */
    public MapFinder()
    {
        super();
    }

    /**
     * Look for a new place.
     */
    public void start()
    {
        moves = TRIES;
        right = 0;
        down = 0;
        last = Double.NaN;
    }

    /**
     * Move the map while the place is hidden. Once it was seen, or once the player moves the map, the player does it
     * alone.
     * 
     * @param seconds The time passed.
     * @param camera Where the map is seen.
     * @param place The place to see.
     * @param room Tells where the map is seen.
     */
    public void update(double seconds, MapCamera camera, Place place, Room room)
    {
        if (isTaken(camera))
        {
            moves = 0;
            right = 0;
            down = 0;
        }
        else if (Math.abs(right) + Math.abs(down) > END)
        {
            final double share = Math.min(1, SPEED * seconds);
            camera.drag(right * share, down * share);
            right -= right * share;
            down -= down * share;
        }
        else if (moves > 0 && !camera.isMoving())
        {
            moves--;
            if (place.isSeen(room))
            {
                moves = 0;
            }
            else
            {
                move(camera, place, room);
            }
        }
        last = camera.isMoving() ? Double.NaN : camera.getLeft() + camera.getTop();
    }

    /**
     * Tell whether the player moved the map since the last step.
     * 
     * @param camera Where the map is seen.
     * @return <code>true</code> if the place is another one.
     */
    private boolean isTaken(MapCamera camera)
    {
        return !Double.isNaN(last) && Double.compare(last, camera.getLeft() + camera.getTop()) != 0;
    }

    /**
     * Go where the place is seen, as close as now if it can be.
     * 
     * @param camera Where the map is seen.
     * @param place The place to see.
     * @param room Tells where the map is seen.
     */
    private void move(MapCamera camera, Place place, Room room)
    {
        final int most = Math.min(CLOSER, MapCamera.LEVELS - 1 - camera.getLevel());
        Place found = null;
        for (int closer = 0; closer <= most && found == null; closer++)
        {
            found = find(camera, place, room, closer);
            if (found != null && closer == 0)
            {
                right = found.x - place.x;
                down = found.y - place.y;
            }
            else if (found != null)
            {
                // The point that does not move while the map comes closer.
                final double share = MapCamera.getCloseness(closer);
                final double x = (found.x - share * place.x) / (1 - share);
                camera.zoom(closer, x, (found.y - share * place.y) / (1 - share));
            }
        }
    }

    /**
     * Find where the place can be seen, the closest to where it is.
     * 
     * @param camera Where the map is seen.
     * @param place The place to see.
     * @param room Tells where the map is seen.
     * @param closer The levels the map comes closer.
     * @return Where, <code>null</code> if it is hidden everywhere.
     */
    private static Place find(MapCamera camera, Place place, Room room, int closer)
    {
        final int level = camera.getLevel() + closer;
        final double column = camera.getPictureX(place.x) * camera.getScale(level);
        final double line = camera.getPictureY(place.y) * camera.getScale(level);
        Place best = null;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < COLUMNS * LINES; i++)
        {
            final int row = i / COLUMNS;
            final double wishedX = camera.getWidth() * (i % COLUMNS + 0.5) / COLUMNS;
            final double wishedY = camera.getHeight() * (row + 0.5) / LINES;
            final Place at = new Place(camera.clampLeft(wishedX - column, level) + column,
                                       camera.clampTop(wishedY - line, level) + line,
                                       place.radius);
            final double distance = Maths.length(at.x - place.x, at.y - place.y);
            if (distance < least && at.isSeen(room))
            {
                least = distance;
                best = at;
            }
        }
        return best;
    }

    /**
     * Tells where the map is seen.
     */
    public interface Room
    {
        /**
         * Tell whether the map is seen at a point.
         * 
         * @param x The column, in pixels.
         * @param y The line, in pixels.
         * @return <code>true</code> if nothing is over it.
         */
        boolean isFree(double x, double y);
    }

    /**
     * A place on the display.
     * 
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     * @param radius Its radius, in pixels.
     */
    public record Place(double x, double y, double radius)
    {
        /**
         * Tell whether it is seen.
         * 
         * @param room Tells where the map is seen.
         * @return <code>true</code> if its middle and its sides are.
         */
        boolean isSeen(Room room)
        {
            final boolean across = room.isFree(x - radius, y) && room.isFree(x + radius, y);
            return across && room.isFree(x, y) && room.isFree(x, y - radius) && room.isFree(x, y + radius);
        }
    }
}
