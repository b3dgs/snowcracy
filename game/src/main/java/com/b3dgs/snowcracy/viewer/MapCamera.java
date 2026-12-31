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
 * 
 * <p>
 * The map can unfold: panels of the size of the first one stand at its left and at its right, numbered from it. Places
 * are the ones of the picture of the first panel, and another panel has a camera that follows this one.
 * </p>
 */
public final class MapCamera implements Movable
{
    /** The number of closenesses. */
    public static final int LEVELS = 7;
    /** The closenesses that double the size of the map. */
    private static final double DOUBLE = 2;
    /** How fast the map glides, in shares of what is left per second. */
    private static final double SPEED = 16;
    /** What is left of a glide when it ends, in levels. */
    private static final double END = 0.02;
    /** How fast the map slides to a panel, in shares of what is left per second. */
    private static final double SLIDE = 7;
    /** What is left of a slide when it ends, in pixels. */
    private static final double SLIDE_END = 0.5;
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
    /** The panel at the left end of the map, 0 for the first one. */
    private int first;
    /** The panel at the right end of the map, 0 for the first one. */
    private int last;
    /** Whether the map slides to a panel. */
    private boolean sliding;
    /** Whether the map shows its other side, where the panel is not. */
    private boolean hidden;
    /** The panel the map slides to. */
    private int goal;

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
        sliding = false;
        clamp();
    }

    /**
     * Take the panels of the map.
     * 
     * @param leftEnd The panel at its left end, 0 for the first one.
     * @param rightEnd The panel at its right end, 0 for the first one.
     */
    public void setPanels(int leftEnd, int rightEnd)
    {
        first = leftEnd;
        last = rightEnd;
        sliding = false;
        clamp();
    }

    /**
     * Slide to a panel until it is in the middle of the display.
     * 
     * @param panel The panel.
     */
    public void slide(int panel)
    {
        goal = Maths.clamp(panel, first, last);
        sliding = true;
    }

    /**
     * Get the panel in the middle of the display.
     * 
     * @return The panel, 0 for the first one.
     */
    public int getPanel()
    {
        return Maths.clamp((int) Math.floor(getPictureX(width / 2) / frame.width()), first, last);
    }

    /**
     * Turn the map to its other side, or back: what was at the left of the display is then at the right.
     * 
     * @param away Whether the panels of this camera are on the side that is not shown.
     */
    void turn(boolean away)
    {
        hidden = away;
        final double x = getPictureX(width / 2);
        final double y = getPictureY(height / 2);
        setPanels(0, 0);
        moveTo(frame.width() - x, y);
    }

    /**
     * Tell whether the panel is on the side of the map that is shown.
     * 
     * @param shown <code>true</code> if it is.
     */
    void setShown(boolean shown)
    {
        hidden = !shown;
    }

    /**
     * Tell whether a panel is on the display or close to it.
     * 
     * @param panel The panel.
     * @param margin How far out of the display it is still close, in pixels.
     * @return <code>true</code> if it is.
     */
    public boolean isShown(int panel, double margin)
    {
        final double start = left + panel * getPanelWidth(place);
        return !hidden && start < width + margin && start + getPanelWidth(place) > -margin;
    }

    /**
     * Follow another camera from a panel of its map: places are then the ones of the picture of this panel.
     * 
     * @param other The camera of the first panel.
     * @param panel The panel.
     */
    void follow(MapCamera other, int panel)
    {
        frame = other.frame;
        width = other.width;
        height = other.height;
        level = other.level;
        place = other.place;
        held = other.held;
        left = other.left + panel * other.getPanelWidth(other.place);
        top = other.top;
        anchorX = other.anchorX;
        anchorY = other.anchorY;
        focusX = other.focusX;
        focusY = other.focusY;
        first = other.first - panel;
        last = other.last - panel;
    }

    @Override
    public void zoom(int steps, double x, double y)
    {
        level = Maths.clamp(level + steps, 0, LEVELS - 1);
        sliding = false;
        anchorX = x;
        anchorY = y;
    }

    @Override
    public void look(double x, double y)
    {
        focusX = x;
        focusY = y;
    }

    @Override
    public void pinch(double factor, double x, double y)
    {
        held = true;
        sliding = false;
        anchorX = x;
        anchorY = y;
        scale(Maths.clamp(place + DOUBLE * Maths.log2(factor), 0, LEVELS - 1.0));
        level = (int) Math.round(place);
    }

    @Override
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

    @Override
    public void drag(double right, double down)
    {
        if (Double.compare(right, 0) != 0 || Double.compare(down, 0) != 0)
        {
            sliding = false;
        }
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
        if (sliding)
        {
            slideOn(stepSeconds);
        }
    }

    /**
     * Slide on to the panel.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     */
    private void slideOn(double stepSeconds)
    {
        final double wide = getPanelWidth(place);
        final double end = clampLeft(Math.floor((width - wide) / 2) - goal * wide, place);
        left += (end - left) * Math.min(1, SLIDE * stepSeconds);
        if (Math.abs(end - left) < SLIDE_END)
        {
            left = end;
            sliding = false;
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
     * Get how close the map is seen.
     * 
     * @return The share, from 0 for the whole map to 1.
     */
    public double getNearness()
    {
        return level / (LEVELS - 1.0);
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
        final double end = Math.rint(clampLeft(getEnd(left, anchorX), level));
        return rest == level ? end : Math.rint(clampLeft(getRest(end, focusX, rest), rest));
    }

    /**
     * Get the line of the top of the map once it rests at a level, as {@link #getLeft(int)}.
     * 
     * @param rest The level.
     * @return The line, a whole one.
     */
    double getTop(int rest)
    {
        final double end = Math.rint(clampTop(getEnd(top, anchorY), level));
        return rest == level ? end : Math.rint(clampTop(getRest(end, focusY, rest), rest));
    }

    @Override
    public double getFocusX()
    {
        return focusX;
    }

    @Override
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
     * @return Where it stops, if the map covers the display.
     */
    private double getEnd(double start, double anchor)
    {
        return isMoving() ? anchor - (anchor - start) * getScale(level) / getScale() : start;
    }

    /**
     * Get where a side of the map would be after another zoom.
     * 
     * @param end Where it is before.
     * @param focus What the map would glide around.
     * @param rest The level after it.
     * @return Where it would stop, if the map covers the display.
     */
    private double getRest(double end, double focus, int rest)
    {
        return focus - (focus - end) * getCloseness((double) rest - level);
    }

    /**
     * Keep the map on the display: a map smaller than it is in the middle, a larger one covers it.
     */
    private void clamp()
    {
        left = clampLeft(left, place);
        top = clampTop(top, place);
    }

    /**
     * Get the width of a panel at a level.
     * 
     * @param at The level.
     * @return The width, in pixels of the display.
     */
    private double getPanelWidth(double at)
    {
        return frame.width() * getScale(at);
    }

    /**
     * Keep all the panels of the map on the display.
     * 
     * @param start Where the first one starts.
     * @param at The level.
     * @return Where it starts at last.
     */
    double clampLeft(double start, double at)
    {
        final double wide = getPanelWidth(at);
        final double before = first * wide;
        return clamp(start + before, width - (last - first + 1) * wide) - before;
    }

    /**
     * Keep the height of the map on the display.
     * 
     * @param start Where it starts.
     * @param at The level.
     * @return Where it starts at last.
     */
    double clampTop(double start, double at)
    {
        return clamp(start, height - frame.height() * getScale(at));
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
