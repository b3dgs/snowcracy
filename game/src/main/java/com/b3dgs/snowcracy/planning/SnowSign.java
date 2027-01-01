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
package com.b3dgs.snowcracy.planning;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.snowcracy.weather.SnowQuality;

/**
 * The sign of each snow on the map.
 */
final class SnowSign
{
    /** The color of the hard snow. */
    private static final int DARK = 0xFF14161E;
    /** The color of the cold snow. */
    private static final int COLD = 0xFF1E5AA8;
    /** The color of the ice. */
    private static final int ICE = 0xFF1EA0DC;
    /** The color of the sun that softens the snow. */
    private static final int SUN = 0xFFF08C00;
    /** The share of a line on each axis, for those that lean by 30 degrees. */
    private static final double LEAN = 0.5;
    /** The other share. */
    private static final double RISE = 0.87;
    /** The space between the tracks of a groomer, in shares of the reach. */
    private static final double TRACK = 0.7;
    /** The size of the sun, in shares of the reach. */
    private static final double DISC = 0.5;
    /** The start of its rays, in shares of the reach. */
    private static final double RAY = 0.75;
    /** The half of the height of a slab of hard snow, in shares of the reach. */
    private static final double SLAB = 0.45;
    /** The size of a drop, in shares of the reach. */
    private static final double DROP = 0.66;
    /** How low the middle of a drop is, in shares of the reach. */
    private static final double LOW = 0.35;

    /**
     * Draw the sign of a snow: a flake for the powder, the tracks of a groomer for the packed snow, a slab for the hard
     * one, a crystal for the ice, a sun for the soft one and a drop for the wet one.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes, with the width of the lines.
     * @param snow The snow.
     * @param x Its middle.
     * @param y Its middle.
     * @param reach Its reach around its middle.
     */
    static void draw(CommandBuffer commands,
                     Shapes shapes,
                     SnowQuality snow,
                     double x,
                     double y,
                     double reach)
    {
        switch (snow)
        {
            case POWDER -> drawFlake(commands, shapes, x, y, reach);
            case PACKED -> drawTracks(commands, shapes, x, y, reach);
            case ICY -> drawCrystal(commands, shapes, x, y, reach);
            case SOFT -> drawSun(commands, shapes, x, y, reach);
            case WET -> drawDrop(commands, shapes, x, y, reach);
            default -> drawSlab(commands, shapes, x, y, reach);
        }
    }

    /**
     * Draw a flake.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes, with the width of the lines.
     * @param x Its middle.
     * @param y Its middle.
     * @param reach Its reach around its middle.
     */
    private static void drawFlake(CommandBuffer commands, Shapes shapes, double x, double y, double reach)
    {
        shapes.color(COLD);
        drawAcross(commands, shapes, x, y, 0, reach);
        drawAcross(commands, shapes, x, y, reach * RISE, reach * LEAN);
        drawAcross(commands, shapes, x, y, reach * RISE, -reach * LEAN);
    }

    /**
     * Draw the tracks of a groomer.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes, with the width of the lines.
     * @param x Its middle.
     * @param y Its middle.
     * @param reach Its reach around its middle.
     */
    private static void drawTracks(CommandBuffer commands, Shapes shapes, double x, double y, double reach)
    {
        shapes.color(COLD);
        drawAcross(commands, shapes, x - TRACK * reach, y, 0, reach);
        drawAcross(commands, shapes, x, y, 0, reach);
        drawAcross(commands, shapes, x + TRACK * reach, y, 0, reach);
    }

    /**
     * Draw a crystal.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes, with the width of the lines.
     * @param x Its middle.
     * @param y Its middle.
     * @param reach Its reach around its middle.
     */
    private static void drawCrystal(CommandBuffer commands, Shapes shapes, double x, double y, double reach)
    {
        shapes.color(ICE);
        drawUp(commands, shapes, x, y, reach, reach);
        drawUp(commands, shapes, x, y, reach, -reach);
    }

    /**
     * Draw a sun.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes, with the width of the lines.
     * @param x Its middle.
     * @param y Its middle.
     * @param reach Its reach around its middle.
     */
    private static void drawSun(CommandBuffer commands, Shapes shapes, double x, double y, double reach)
    {
        shapes.color(SUN);
        shapes.fillCircle(commands, (float) x, (float) y, (float) (DISC * reach));
        drawRays(commands, shapes, x, y, reach, 0);
        drawRays(commands, shapes, x, y, 0, reach);
    }

    /**
     * Draw a drop.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes, with the width of the lines.
     * @param x Its middle.
     * @param y Its middle.
     * @param reach Its reach around its middle.
     */
    private static void drawDrop(CommandBuffer commands, Shapes shapes, double x, double y, double reach)
    {
        shapes.color(COLD);
        final double low = y + LOW * reach;
        shapes.fillCircle(commands, (float) x, (float) low, (float) (DROP * reach));
        drawUp(commands, shapes, x, low, DROP * reach, -(1 + LOW) * reach);
    }

    /**
     * Draw a slab.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes, with the width of the lines.
     * @param x Its middle.
     * @param y Its middle.
     * @param reach Its reach around its middle.
     */
    private static void drawSlab(CommandBuffer commands, Shapes shapes, double x, double y, double reach)
    {
        fill(commands, shapes.color(DARK), x - reach, y - SLAB * reach, 2 * reach, 2 * SLAB * reach);
    }

    /**
     * Draw a line through a point.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes, with their color and width.
     * @param x The middle of the line.
     * @param y The middle of the line.
     * @param right How far it goes to the right.
     * @param down How far it goes down.
     */
    private static void drawAcross(CommandBuffer commands, Shapes shapes, double x, double y, double right, double down)
    {
        shapes.line(commands, (float) (x - right), (float) (y - down), (float) (x + right), (float) (y + down));
    }

    /**
     * Draw two opposite rays of a sun.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes, with their color and width.
     * @param x The middle of the sun.
     * @param y The middle of the sun.
     * @param right How far they go to the right.
     * @param down How far they go down.
     */
    private static void drawRays(CommandBuffer commands, Shapes shapes, double x, double y, double right, double down)
    {
        final double middle = (1 + RAY) / 2;
        final double half = (1 - RAY) / 2;
        drawAcross(commands, shapes, x + middle * right, y + middle * down, half * right, half * down);
        drawAcross(commands, shapes, x - middle * right, y - middle * down, half * right, half * down);
    }

    /**
     * Fill a triangle that stands on a middle.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes, with their color.
     * @param x The middle of its base.
     * @param y The middle of its base.
     * @param side Half of its base.
     * @param down How far its point is under the base, negative over it.
     */
    private static void drawUp(CommandBuffer commands, Shapes shapes, double x, double y, double side, double down)
    {
        // Lines from the base to the point: a polygon would need a new list of points at each frame.
        final int count = Math.max(1, (int) Math.ceil(Math.abs(down)));
        for (int i = 0; i < count; i++)
        {
            final double half = side * (count - i) / count;
            final double line = Math.min(0, down) + (down < 0 ? count - 1 - i : i) * Math.abs(down) / count;
            fill(commands, shapes, x - half, y + line, 2 * half, Math.abs(down) / count);
        }
    }

    /**
     * Fill a rectangle.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes, with their color.
     * @param x The left.
     * @param y The top.
     * @param width The width.
     * @param height The height.
     */
    private static void fill(CommandBuffer commands, Shapes shapes, double x, double y, double width, double height)
    {
        shapes.fillRectangle(commands, (float) x, (float) y, (float) width, (float) height);
    }

    /**
     * Private constructor.
     */
    private SnowSign()
    {
        throw new UnsupportedOperationException();
    }
}
