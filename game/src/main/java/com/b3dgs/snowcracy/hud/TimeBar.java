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
package com.b3dgs.snowcracy.hud;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.guide.Spot;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.season.Season;

/**
 * The line of the time over the day: the buttons, the clocks, then the button that hides the day.
 */
final class TimeBar
{
    /** The side of a button, in letters. */
    private static final double BUTTON = 2.6;
    /** The space around the buttons, in letters. */
    private static final double SPACE = 0.35;

    /** The buttons. */
    private final SpeedBar speeds = new SpeedBar();
    /** The time at the resort and the real one. */
    private final Clocks clocks;
    /** Hides the most of the day. */
    private final Fold fold = new Fold(Command.FOLD_REPORT);
    /** The side of a button, in pixels. */
    private double side = 1;
    /** The space around the buttons, in pixels. */
    private double gap;

    /**
     * Create the line.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     */
    TimeBar(TextureStore textures, Fonts fonts, StringTable strings)
    {
        super();
        clocks = new Clocks(textures, fonts, strings);
    }

    /**
     * Give the hours.
     * 
     * @param resort The time at the resort, in minutes since midnight.
     * @param real The time of the player, in minutes since midnight.
     */
    void setTime(int resort, int real)
    {
        clocks.setTime(resort, real);
    }

    /**
     * Take whether the most of the day is hidden.
     * 
     * @param folded <code>true</code> if it is.
     */
    void setFolded(boolean folded)
    {
        fold.setFolded(folded);
    }

    /**
     * Get the place of the button that hides the day.
     * 
     * @return The place.
     */
    Spot getFold()
    {
        return fold.getSpot();
    }

    /**
     * Show how the time runs.
     * 
     * @param season The days.
     * @param size The size of the letters, in pixels.
     */
    void show(Season season, int size)
    {
        side = Math.floor(BUTTON * size);
        gap = Math.ceil(SPACE * size);
        speeds.setUsed(season.isPaused(), season.getSpeed());
        clocks.show(size, side, gap);
    }

    /**
     * Get the height, after {@link #show(Season, int)}.
     * 
     * @return The height with the space over and under it, in pixels.
     */
    double getHeight()
    {
        return side + 2 * gap;
    }

    /**
     * Give the place, after {@link #show(Season, int)}.
     * 
     * @param edge The column of an edge, in pixels.
     * @param right Whether this column is the right edge.
     * @param bottom The line under it, in pixels.
     */
    void setPlace(double edge, boolean right, double bottom)
    {
        final double buttons = SpeedBar.getWidth(side, gap) + gap;
        final double x = Math.floor(right ? edge - buttons - clocks.getWidth() - gap - side : edge);
        final double y = bottom - gap - side;
        speeds.setPlace(x, y, side, gap);
        clocks.setPlace(x + buttons, y);
        fold.setPlace(x + buttons + clocks.getWidth() + gap, y, side);
    }

    /**
     * Get the place of the button that lets the time run.
     * 
     * @return The place.
     */
    Spot getStart()
    {
        return speeds.getStart();
    }

    /**
     * Find the button at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return What it asks, <code>null</code> if there is none.
     */
    Command find(double x, double y)
    {
        final Command found = speeds.find(x, y);
        return found == null ? fold.find(x, y) : found;
    }

    /**
     * Tell whether a point is on the clocks.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean contains(double x, double y)
    {
        return clocks.contains(x, y);
    }

    /**
     * Draw the buttons and the clocks.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param hover The light under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, Hover hover)
    {
        speeds.draw(commands, shapes, hover);
        clocks.draw(commands, shapes);
        fold.draw(commands, shapes, hover);
    }

    /**
     * Release the pictures.
     */
    void close()
    {
        clocks.close();
    }
}
