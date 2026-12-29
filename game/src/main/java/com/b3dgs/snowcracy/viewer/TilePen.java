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

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Material;
import com.b3dgs.lionengine.render.RenderBackend;

/**
 * Draws pictures of the map at the size of the camera.
 */
final class TilePen
{
    /** Smooths a picture drawn at another size than its own. */
    private final Material smooth;
    /** What is drawn on. */
    private CommandBuffer commands;

    /**
     * Create the pen.
     * 
     * @param renderer The renderer.
     */
    TilePen(RenderBackend renderer)
    {
        super();
        final SmoothShader shader = new SmoothShader();
        renderer.registerShader(shader);
        smooth = new Material(shader);
    }

    /**
     * Take the frame to draw on.
     * 
     * @param frame The frame.
     */
    void setCommands(CommandBuffer frame)
    {
        commands = frame;
    }

    /**
     * Draw a picture, if a part of it is on the display.
     * 
     * @param texture The picture.
     * @param width Its width, in pixels.
     * @param height Its height, in pixels.
     * @param x Its first column on the display.
     * @param y Its first line on the display.
     * @param scale Its size on the display against its own.
     * @param alpha How opaque it is, from 0 to 1.
     */
    void draw(int texture, int width, int height, double x, double y, double scale, double alpha)
    {
        if (alpha > 0
            && isInside(x, width * scale, commands.getLogicalWidth())
            && isInside(y, height * scale, commands.getLogicalHeight()))
        {
            commands.add(texture, 0, 0, width, height).position((float) x, (float) y);
            if (Double.compare(scale, 1) != 0)
            {
                commands.scale((float) scale, (float) scale).material(smooth);
            }
            if (alpha < 1)
            {
                commands.alpha((float) alpha);
            }
        }
    }

    /**
     * Tell whether a part of a side is on the display.
     * 
     * @param start Where the side starts.
     * @param size Its size.
     * @param room The size of the display.
     * @return <code>false</code> if nothing of it is.
     */
    private static boolean isInside(double start, double size, int room)
    {
        return start < room && start + size > 0;
    }
}
