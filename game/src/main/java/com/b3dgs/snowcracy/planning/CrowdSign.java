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
import com.b3dgs.snowcracy.visitors.Crowding;

/**
 * The sign of a crowd, as skiers seen from above: nobody, then one, three or five dots, then nine white ones on red
 * where there are too many people.
 */
final class CrowdSign
{
    /** The color of the skiers. */
    private static final int SKIER = 0xFF14161E;
    /** The color of the ground where they are too many. */
    private static final int ALARM = 0xFFD01228;
    /** The color of the skiers on it. */
    private static final int LIGHT = 0xFFFFFFFF;
    /** The places in a line, and the lines. */
    private static final int SIDE = 3;
    /** The places taken at each level, line by line. */
    private static final int[] PLACES =
    {
        0b000_000_000, 0b000_010_000, 0b001_010_100, 0b101_010_101, 0b111_111_111
    };
    /** The size of a skier, in shares of the size of the sign. */
    private static final double SIZE = 0.28;
    /** The size where they are too many: the ground is still seen between them. */
    private static final double SMALL = 0.14;
    /** The size under which a square is clearer than a circle, in pixels. */
    private static final double ROUND = 4;

    /**
     * Private constructor.
     */
    private CrowdSign()
    {
        super();
    }

    /**
     * Get the room the sign takes beside something else, none without skiers.
     * 
     * @param crowding How crowded the place is.
     * @param size The width of the sign.
     * @param space The space between the sign and what is beside it.
     * @return The width.
     */
    static double getRoom(Crowding crowding, double size, double space)
    {
        return crowding == Crowding.NONE ? 0 : size + space;
    }

    /**
     * Draw the sign.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes.
     * @param crowding How crowded the place is.
     * @param left Its left on the display.
     * @param top Its top on the display.
     * @param size Its width and its height on the display.
     */
    static void draw(CommandBuffer commands, Shapes shapes, Crowding crowding, double left, double top, double size)
    {
        final boolean alarm = crowding == Crowding.CROWDED;
        if (alarm)
        {
            shapes.color(ALARM).fillRectangle(commands, (float) left, (float) top, (float) size, (float) size);
        }
        shapes.color(alarm ? LIGHT : SKIER);
        // Whole pixels keep the skiers apart from far away.
        final double dot = Math.max(1, Math.rint((alarm ? SMALL : SIZE) * size));
        final int places = PLACES[crowding.ordinal()];
        for (int i = 0; i < SIDE * SIDE; i++)
        {
            if ((places >> i & 1) != 0)
            {
                final int line = i / SIDE;
                final double x = left + Math.rint((i % SIDE + 0.5) * size / SIDE - dot / 2);
                final double y = top + Math.rint((line + 0.5) * size / SIDE - dot / 2);
                drawSkier(commands, shapes, x, y, dot);
            }
        }
    }

    /**
     * Draw a skier.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes, with their color.
     * @param x The left on the display.
     * @param y The top on the display.
     * @param dot The size.
     */
    private static void drawSkier(CommandBuffer commands, Shapes shapes, double x, double y, double dot)
    {
        if (dot < ROUND)
        {
            shapes.fillRectangle(commands, (float) x, (float) y, (float) dot, (float) dot);
        }
        else
        {
            shapes.fillCircle(commands, (float) (x + dot / 2), (float) (y + dot / 2), (float) (dot / 2));
        }
    }
}
