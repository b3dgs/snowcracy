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
package com.b3dgs.snowcracy.overlay;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * Writes a name along a line, over it, letter by letter.
 */
final class LineLabel
{
    // CHECKSTYLE OFF: MagicNumber (the shape of a name, each read once beside what it does)

    /** The most turn between two letters, in radians. */
    private static final double MAX_TURN = 0.42;
    /** The most turn of a name, in radians. */
    private static final double MAX_BEND = 1.7;
    /** The space added after a letter, in units. */
    private static final double SPACE = 0.6;

    /** What it is drawn with. */
    private final Sheet sheet;
    /** The font. */
    private final OutlineFont font;
    /** The color. */
    private final int color;
    /** The height of the name over the line, in units. */
    private final double height;

    /**
     * Create the labels.
     * 
     * @param sheet What they are drawn with.
     * @param font The font.
     * @param color The color.
     * @param height The height of the names over their line, in units.
     */
    LineLabel(Sheet sheet, OutlineFont font, int color, double height)
    {
        super();
        this.sheet = sheet;
        this.font = font;
        this.color = color;
        this.height = height;
    }

    /**
     * Write a name at the first free place where the line is steady enough.
     * 
     * @param route The line.
     * @param text The name.
     * @param size The size of the letters, in units.
     * @param places The places tried for the middle of the name, in shares of the line.
     * @return <code>true</code> if it is written, <code>false</code> without a place for it.
     */
    boolean write(Route route, String text, double size, double... places)
    {
        final double unit = sheet.unit();
        final double width = font.getWidth(text, size * unit) + SPACE * unit * text.length();
        final double margin = 13 * unit;
        final double room = route.getLength() - width - margin;
        for (final double place : places)
        {
            if (room >= margin)
            {
                final double start = Maths.clamp(place * route.getLength() - width / 2, margin, room);
                final boolean left = route.getMark(start + width).x() < route.getMark(start).x();
                final Route way = left ? route.reverse() : route;
                if (write(way, left ? route.getLength() - start - width : start, text, size * unit))
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Write a name at a place if it is free.
     * 
     * @param route The line, from left to right.
     * @param start The distance of the start of the name from the start of the line, in pixels.
     * @param text The name.
     * @param size The size of the letters, in pixels.
     * @return <code>true</code> if it is written.
     */
    private boolean write(Route route, double start, String text, double size)
    {
        final List<Box> boxes = new ArrayList<>();
        final List<Placement> letters = new ArrayList<>();
        final double lift = height * sheet.unit();
        final double ascent = font.getAscent(size);
        double distance = start;
        double bend = 0;
        double last = route.getMark(start).angle();
        for (int i = 0; i < text.length(); i++)
        {
            final double width = font.getWidth(text.substring(i, i + 1), size) + SPACE * sheet.unit();
            final Route.Mark mark = route.getMark(distance + width / 2);
            final double turn = letters.isEmpty() ? 0 : Maths.turn(mark.angle(), last);
            final Placement letter = Placement.turned(mark.x(), mark.y(), size, mark.angle());
            final Placement middle = letter.move(0, -lift - ascent * 0.35);
            final Box box = Box.around(middle.x(), middle.y(), ascent * 0.55);
            bend += turn;
            if (!mark.visible() || turn >= MAX_TURN || bend > MAX_BEND || !sheet.room().isFree(box))
            {
                return false;
            }
            boxes.add(box);
            letters.add(letter.move(-width / 2, -lift));
            last = mark.angle();
            distance += width;
        }
        for (int i = 0; i < text.length(); i++)
        {
            sheet.pen().draw(font.getOutline(text.charAt(i)), letters.get(i), 2.6 * sheet.unit(), Sheet.HALO);
        }
        for (int i = 0; i < text.length(); i++)
        {
            sheet.pen().fill(font.getOutline(text.charAt(i)), letters.get(i), color);
        }
        sheet.room().take(boxes);
        return true;
    }
}
