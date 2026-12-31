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
package com.b3dgs.snowcracy.crowd;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.overlay.Tunnel;
import com.b3dgs.snowcracy.viewer.MapCamera;

/**
 * Draws the glass of the tunnels over the skiers who stand on a moving carpet.
 */
final class TunnelPainter
{
    /** The color of the glass. */
    private static final int GLASS = 0x5CC4E4FA;
    /** The color of its reflection. */
    private static final int LIGHT = 0xA0FFFFFF;
    /** The color of the hoops. */
    private static final int HOOP = 0xD07C9DBA;
    /** The part of the width of the tunnel the glass takes, inside its edges. */
    private static final double INSIDE = 0.82;
    /** The place of the reflection, in widths of the tunnel from its middle. */
    private static final double SIDE = 0.27;
    /** The width of the reflection and of a hoop, in units of the marks of the map. */
    private static final double THIN = 1.2;

    /** The column of the bottom, in pixels. */
    private double x;
    /** The line of the bottom, in pixels. */
    private double y;
    /** The columns up to the top, in pixels. */
    private double width;
    /** The lines up to the top, in pixels. */
    private double height;

    /**
     * Create the painter.
     */
    TunnelPainter()
    {
        super();
    }

    /**
     * Draw the glass of a tunnel.
     * 
     * @param commands The frame.
     * @param shapes Draws shapes.
     * @param camera How the map is seen.
     * @param track The line of the belt.
     * @param unit The unit of the marks, in pixels.
     */
    void draw(CommandBuffer commands, Shapes shapes, MapCamera camera, Track track, double unit)
    {
        final double scale = camera.getScale();
        x = camera.getLeft() + track.getX(0) * scale;
        y = camera.getTop() + track.getY(0) * scale - Tunnel.RAISE * unit;
        width = (track.getX(1) - track.getX(0)) * scale;
        height = (track.getY(1) - track.getY(0)) * scale;
        shapes.color(GLASS).width((float) (INSIDE * Tunnel.WIDTH * unit));
        line(commands, shapes, 0, 1, 0, 0);
        final double across = Tunnel.WIDTH * unit / Math.max(1, Maths.length(width, height));
        // The light comes from the left.
        final double side = height > 0 ? SIDE * across : -SIDE * across;
        shapes.color(LIGHT).width((float) (THIN * unit));
        line(commands, shapes, 0, 1, side, side);
        shapes.color(HOOP);
        final int parts = Tunnel.getParts(track.getLength());
        for (int i = 0; i <= parts; i++)
        {
            final double share = (double) i / parts;
            line(commands, shapes, share, share, -INSIDE * across / 2, INSIDE * across / 2);
        }
    }

    /**
     * Draw a line in the axes of the tunnel.
     * 
     * @param commands The frame.
     * @param shapes Draws the line.
     * @param from Its start along the tunnel, from 0 to 1.
     * @param to Its end along the tunnel.
     * @param start Its start across the tunnel, in lengths of the tunnel.
     * @param end Its end across the tunnel.
     */
    private void line(CommandBuffer commands, Shapes shapes, double from, double to, double start, double end)
    {
        shapes.line(commands,
                    (float) (x + from * width - start * height),
                    (float) (y + from * height + start * width),
                    (float) (x + to * width - end * height),
                    (float) (y + to * height + end * width));
    }
}
