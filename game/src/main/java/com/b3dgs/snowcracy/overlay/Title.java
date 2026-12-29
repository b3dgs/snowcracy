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

import com.b3dgs.snowcracy.resort.Station;

/**
 * Writes the name of the resort and its figures, in the sky.
 */
final class Title
{
    // CHECKSTYLE OFF: MagicNumber (the places of the texts, each read once beside what it does)

    /** The color around the letters, which may be over snow. */
    private static final int EDGE = 0x82124078;

    /** What it is drawn with. */
    private final Sheet sheet;
    /** Its place. */
    private final Box box;

    /**
     * Create the title.
     * 
     * @param sheet What it is drawn with.
     */
    Title(Sheet sheet)
    {
        super();
        this.sheet = sheet;
        final double unit = sheet.unit();
        box = new Box(14 * unit, 10 * unit, 560 * unit, 84 * unit);
    }

    /**
     * Get its place.
     * 
     * @return The place.
     */
    Box getBox()
    {
        return box;
    }

    /**
     * Get the place under the title that the panel of the player covers: no name goes there.
     * 
     * @return The place.
     */
    Box getPanel()
    {
        return new Box(box.x(), box.getBottom(), box.width(), 48 * sheet.unit());
    }

    /**
     * Write the title.
     */
    void draw()
    {
        final double unit = sheet.unit();
        final double length = sheet.resort().runs().stream().mapToDouble(run -> run.profile().length()).sum();
        final double top = sheet.resort().stations().stream().mapToDouble(Station::altitude).max().orElse(0);
        final String figures = sheet.words()
                                    .get("map.stats",
                                         TownLayer.getAltitude(sheet.resort().stations().get(0)),
                                         Long.toString(Math.round(top / 10) * 10),
                                         Long.toString(Math.round(length / 1000)),
                                         Integer.toString(sheet.resort().lifts().size()));
        write(sheet.words().get(sheet.resort().name()), sheet.fonts().italic(), 38, box.y() + 42 * unit);
        write(figures, sheet.fonts().bold(), 13.5, box.y() + 66 * unit);
    }

    /**
     * Write a line with a dark edge around its letters.
     * 
     * @param text The text.
     * @param font The font.
     * @param size The size of the letters, in units.
     * @param y The line under the letters, in pixels.
     */
    private void write(String text, OutlineFont font, double size, double y)
    {
        final double x = box.x() + 8 * sheet.unit();
        sheet.writeEdge(text, font, size, EDGE, x, y);
        sheet.write(text, font, size, Sheet.WHITE, x, y);
    }
}
