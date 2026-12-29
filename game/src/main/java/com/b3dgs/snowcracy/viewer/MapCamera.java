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
 * Where the map is on the display and how close it is looked at. It rests at one of a few closenesses only, for which
 * the map is painted, and glides from one to another around the point the player looks at.
 */
public final class MapCamera
{
    /** The number of closenesses. */
    public static final int LEVELS = 7;
    /** The closenesses that double the size of the map. */
    private static final double DOUBLE = 2;
    /** How fast the map glides, in shares of what is left per second. */
    private static final double SPEED = 16;
    /** What is left of a glide when it ends, in levels. */
    private static final double END = 0.02;
    /** The place of the whole map. */
    private PictureFrame frame = new PictureFrame(0, 0, 1, 1, 1);
    /** The width of the display, in pixels. */
    private double width = 1;
    /** The height of the display, in pixels. */
    private double height = 1;
    /** The closeness where the map rests or goes. */
    private int level;
    /** The closeness now, in levels: not a whole one while the map glides. */
    private double place;
    /** Whether two fingers hold the map. */
    private boolean held;
    /** The column of the left of the map. */
    private double left;
    /** The line of the top of the map. */
    private double top;
    /** The column of the display the map glides around. */
    private double anchorX;
    /** The line of the display the map glides around. */
    private double anchorY;
    /** The column of the display the player looks at. */
    private double focusX;
    /** The line of the display the player looks at. */
    private double focusY;

    /**
     * Get how close a level is.
     * 
     * @param level The level, 0 for the whole map.
     * @return The size against the whole map.
     */
    public static double getCloseness(double level)
    {
        return Maths.pow(2, level / DOUBLE);
    }

    /**
     * Create the camera, which shows the whole map.
     */
    public MapCamera()
    {
        super();
    }

    /**
     * Take the size of the display and the place of the whole map on it. What was in the middle stays there.
     * 
     * @param whole The place of the whole map.
     * @param frameWidth The width of the display, in pixels.
     * @param frameHeight The height of the display, in pixels.
     */
    public void setFrame(PictureFrame whole, int frameWidth, int frameHeight)
    {
        final double x = getPictureX(width / 2) / frame.width() * whole.width();
        final double y = getPictureY(height / 2) / frame.height() * whole.height();
        frame = whole;
        width = frameWidth;
        height = frameHeight;
        look(width / 2, height / 2);
        moveTo(x, y);
    }

    /**
     * Show the whole map at once.
     */
    public void reset()
    {
        level = 0;
        place = 0;
        held = false;
        clamp();
    }

    /**
     * Look closer or from farther.
     * 
     * @param steps The levels, negative to look from farther.
     * @param x The column of the display that keeps its place on the map.
     * @param y The line of the display that keeps its place on the map.
     */
    public void zoom(int steps, double x, double y)
    {
        level = Maths.clamp(level + steps, 0, LEVELS - 1);
        anchorX = x;
        anchorY = y;
    }

    /**
     * Take the point the player looks at: the next zoom is likely to be around it.
     * 
     * @param x The column of the display.
     * @param y The line of the display.
     */
    public void look(double x, double y)
    {
        focusX = x;
        focusY = y;
    }

    /**
     * Follow two fingers.
     * 
     * @param factor The change of the distance between them.
     * @param x The column of their middle.
     * @param y The line of their middle.
     */
    public void pinch(double factor, double x, double y)
    {
        held = true;
        anchorX = x;
        anchorY = y;
        scale(Maths.clamp(place + DOUBLE * Maths.log2(factor), 0, LEVELS - 1.0));
        level = (int) Math.round(place);
    }

    /**
     * Let the map go to the nearest level when the fingers leave it.
     */
    public void release()
    {
        held = false;
    }

    /**
     * Look at a point.
     * 
     * @param x The column on the whole picture, in pixels.
     * @param y The line on the whole picture, in pixels.
     */
    public void moveTo(double x, double y)
    {
        left = width / 2 - x * getScale();
        top = height / 2 - y * getScale();
        clamp();
    }

    /**
     * Move the map.
     * 
     * @param right The columns to the right.
     * @param down The lines down.
     */
    public void drag(double right, double down)
    {
        left += right;
        top += down;
        clamp();
    }

    /**
     * Let the map glide.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     */
    public void update(double stepSeconds)
    {
        if (!held && isMoving())
        {
            final double next = place + (level - place) * Math.min(1, SPEED * stepSeconds);
            scale(Math.abs(level - next) < END ? level : next);
        }
    }

    /**
     * Tell whether the map changes size.
     * 
     * @return <code>true</code> if it is between two levels or held by two fingers.
     */
    public boolean isMoving()
    {
        return held || Double.compare(place, level) != 0;
    }

    /**
     * Tell whether the map cannot come closer.
     * 
     * @return <code>true</code> at the last level.
     */
    public boolean isClosest()
    {
        return level == LEVELS - 1;
    }

    /**
     * Tell whether the whole map is shown.
     * 
     * @return <code>true</code> at the first level.
     */
    public boolean isWhole()
    {
        return level == 0;
    }

    /**
     * Get the level where the map rests or goes.
     * 
     * @return The level, 0 for the whole map.
     */
    public int getLevel()
    {
        return level;
    }

    /**
     * Get how close the map is now.
     * 
     * @return The size against the whole map.
     */
    public double getCloseness()
    {
        return getCloseness(place);
    }

    /**
     * Get the size of the map now.
     * 
     * @return The pixels of the display for one of the picture.
     */
    public double getScale()
    {
        return getScale(place);
    }

    /**
     * Get the size of the map at a level.
     * 
     * @param level The level.
     * @return The pixels of the display for one of the picture.
     */
    double getScale(double level)
    {
        return getCloseness(level) * frame.scale();
    }

    /**
     * Get the place of the whole map.
     * 
     * @return The place.
     */
    public PictureFrame getFrame()
    {
        return frame;
    }

    /**
     * Get the width of the display.
     * 
     * @return The width, in pixels.
     */
    double getWidth()
    {
        return width;
    }

    /**
     * Get the height of the display.
     * 
     * @return The height, in pixels.
     */
    double getHeight()
    {
        return height;
    }

    /**
     * Get the column of the left of the map: a whole one at rest, so that the pixels painted are those of the display.
     * 
     * @return The column, negative if the map is wider than the display.
     */
    public double getLeft()
    {
        return isMoving() ? left : Math.rint(left);
    }

    /**
     * Get the line of the top of the map: a whole one at rest.
     * 
     * @return The line, negative if the map is higher than the display.
     */
    public double getTop()
    {
        return isMoving() ? top : Math.rint(top);
    }

    /**
     * Get the column of the left of the map once it rests at a level: the one it goes to, or another one after a zoom
     * around the point the player looks at.
     * 
     * @param rest The level.
     * @return The column, a whole one.
     */
    double getLeft(int rest)
    {
        final double end = getEnd(left, anchorX, width - frame.width() * getScale(level));
        return rest == level ? end : getRest(end, focusX, rest, width - frame.width() * getScale(rest));
    }

    /**
     * Get the line of the top of the map once it rests at a level, as {@link #getLeft(int)}.
     * 
     * @param rest The level.
     * @return The line, a whole one.
     */
    double getTop(int rest)
    {
        final double end = getEnd(top, anchorY, height - frame.height() * getScale(level));
        return rest == level ? end : getRest(end, focusY, rest, height - frame.height() * getScale(rest));
    }

    /**
     * Get the column of the display the player looks at.
     * 
     * @return The column, in pixels.
     */
    public double getFocusX()
    {
        return focusX;
    }

    /**
     * Get the line of the display the player looks at.
     * 
     * @return The line, in pixels.
     */
    public double getFocusY()
    {
        return focusY;
    }

    /**
     * Get the column of the picture at a column of the display.
     * 
     * @param x The column, in pixels.
     * @return The column of the picture.
     */
    public double getPictureX(double x)
    {
        return (x - getLeft()) / getScale();
    }

    /**
     * Get the line of the picture at a line of the display.
     * 
     * @param y The line, in pixels.
     * @return The line of the picture.
     */
    public double getPictureY(double y)
    {
        return (y - getTop()) / getScale();
    }

    /**
     * Change the size around the anchor.
     * 
     * @param next The closeness, in levels.
     */
    private void scale(double next)
    {
        final double share = getScale(next) / getScale();
        left = anchorX - (anchorX - left) * share;
        top = anchorY - (anchorY - top) * share;
        place = next;
        clamp();
    }

    /**
     * Get where a side of the map is at the end of the glide under way.
     * 
     * @param start Where it is now.
     * @param anchor What the map glides around.
     * @param free What the map leaves free on the display at the end.
     * @return Where it stops.
     */
    private double getEnd(double start, double anchor, double free)
    {
        final double end = isMoving() ? anchor - (anchor - start) * getScale(level) / getScale() : start;
        return Math.rint(clamp(end, free));
    }

    /**
     * Get where a side of the map would be after another zoom.
     * 
     * @param end Where it is before.
     * @param focus What the map would glide around.
     * @param rest The level after it.
     * @param free What the map leaves free on the display then.
     * @return Where it would stop.
     */
    private double getRest(double end, double focus, int rest, double free)
    {
        return Math.rint(clamp(focus - (focus - end) * getCloseness((double) rest - level), free));
    }

    /**
     * Keep the map on the display: a map smaller than it is in the middle, a larger one covers it.
     */
    private void clamp()
    {
        left = clamp(left, width - frame.width() * getScale());
        top = clamp(top, height - frame.height() * getScale());
    }

    /**
     * Keep a side of the map on the display.
     * 
     * @param start Where it starts.
     * @param free What the map leaves free on the display, negative if it is larger.
     * @return Where it starts at last.
     */
    private static double clamp(double start, double free)
    {
        return free >= 0 ? Math.floor(free / 2) : Maths.clamp(start, free, 0);
    }
}
