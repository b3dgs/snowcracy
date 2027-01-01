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

import java.util.function.IntPredicate;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.overlay.Fonts;

/**
 * The signs to the other resorts at the edges of the map: at the left, at the right, and over the ridge.
 */
final class Signposts
{
    /** The place of the sign to the left among the signs. */
    static final int LEFT = 0;
    /** The place of the sign to the right among the signs. */
    static final int RIGHT = 1;
    /** The place of the sign to the ridge among the signs. */
    static final int RIDGE = 2;
    /** The line under the signs where the day is on the other side, in shares of the frame. */
    private static final double SIGNS = 0.66;

    /** The signs. */
    private final PanelSign[] posts;
    /** The buttons of the tools. */
    private final ToolStack tools;
    /** The buttons of the zoom. */
    private final ZoomBar zoomBar;
    /** The day. */
    private final SeasonPanel day;
    /** Tells whether the place of a sign is free: what the player does and the cards come first. */
    private final IntPredicate free;

    /**
     * Create the signs.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param tools The buttons of the tools.
     * @param zoomBar The buttons of the zoom.
     * @param day The day.
     * @param free Tells whether the place of a sign is free.
     */
    Signposts(TextureStore textures, Fonts fonts, ToolStack tools, ZoomBar zoomBar, SeasonPanel day, IntPredicate free)
    {
        super();
        posts = new PanelSign[]
        {
            new PanelSign(textures, fonts, -1), new PanelSign(textures, fonts, 1), new PanelSign(textures, fonts, 0)
        };
        this.tools = tools;
        this.zoomBar = zoomBar;
        this.day = day;
        this.free = free;
    }

    /**
     * Show the ways to the resorts beside the one shown.
     * 
     * @param left The way at the left, <code>null</code> without one.
     * @param right The way at the right, <code>null</code> without one.
     * @param across The way over the ridge, <code>null</code> without one.
     * @param size The size of the letters, in pixels.
     */
    void show(PanelWay left, PanelWay right, PanelWay across, int size)
    {
        posts[LEFT].show(left, size);
        posts[RIGHT].show(right, size);
        posts[RIDGE].show(across, size);
    }

    /**
     * Place the signs at the edges of the map, over the day on its side, and beside the tools for the one of the ridge.
     * 
     * @param x The first column of the panel, in pixels.
     * @param width The width of the frame, in pixels.
     * @param height The height of the frame, in pixels.
     * @param size The size of the letters, in pixels.
     */
    void place(double x, int width, int height, int size)
    {
        final double space = Hud.getSpace(size);
        final PanelSign leftSign = posts[LEFT];
        final PanelSign rightSign = posts[RIGHT];
        final PanelSign ridgeSign = posts[RIDGE];
        final double line = (day.isRight() ? SIGNS * height : day.getTop()) - space;
        leftSign.setPlace(x, line - leftSign.getHeight());
        // The ridge is at the top of the map.
        ridgeSign.setPlace(tools.getEdge() - ridgeSign.getWidth() - space, size);
        final double limit = day.isRight() ? day.getTop() : height;
        final double buttons = Math.max(tools.getBottom(), zoomBar.getBottom());
        final double under = Math.max(line - rightSign.getHeight(), buttons + space);
        if (under + rightSign.getHeight() + space <= limit)
        {
            rightSign.setPlace((double) width - size, under);
        }
        else
        {
            // Beside the tools, on the line of the other sign: the town is under it.
            rightSign.setPlace(Math.min(tools.getLeft(), zoomBar.getLeft()) - space,
                               Math.min(line, limit - space) - rightSign.getHeight());
        }
    }

    /**
     * Get a sign.
     * 
     * @param index Its place among the signs.
     * @return The sign.
     */
    PanelSign get(int index)
    {
        return posts[index];
    }

    /**
     * Find the sign at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return What it asks, <code>null</code> if there is none.
     */
    Command find(double x, double y)
    {
        Command found = null;
        for (int i = 0; i < posts.length && found == null; i++)
        {
            found = isShown(i) ? posts[i].find(x, y) : null;
        }
        return found;
    }

    /**
     * Tell whether a sign is shown.
     * 
     * @param index Its place among the signs.
     * @return <code>true</code> if it is.
     */
    private boolean isShown(int index)
    {
        return posts[index].isShown() && free.test(index);
    }

    /**
     * Draw the signs.
     * 
     * @param commands The frame.
     * @param shapes Draws the plates.
     * @param hover The light under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, Hover hover)
    {
        for (int i = 0; i < posts.length; i++)
        {
            if (isShown(i))
            {
                posts[i].draw(commands, shapes, hover);
            }
        }
    }

    /**
     * Release the textures.
     */
    void close()
    {
        for (final PanelSign sign : posts)
        {
            sign.close();
        }
    }
}
