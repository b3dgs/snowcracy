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

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.Peak;

/**
 * Writes the names and the altitudes of the summits, over them.
 */
final class PeakLayer
{
    // CHECKSTYLE OFF: MagicNumber (the places of the texts, each read once beside what it does)

    /** The places tried for a name: to the right in widths of the name, then down in units. */
    private static final double[][] PLACES =
    {
        {
            0, -30
        },
        {
            0, -46
        },
        {
            -0.4, -34
        },
        {
            0.4, -34
        },
        {
            0, -62
        },
        {
            -0.6, -50
        },
        {
            0.6, -50
        }
    };
    /** The size of the names, in units. */
    private static final double SIZE = 13.5;

    /** What it is drawn with. */
    private final Sheet sheet;

    /**
     * Create the layer.
     * 
     * @param sheet What it is drawn with.
     */
    PeakLayer(Sheet sheet)
    {
        super();
        this.sheet = sheet;
    }

    /**
     * Write the names.
     */
    void draw()
    {
        sheet.resort().peaks().forEach(this::draw);
    }

    /**
     * Write a name at the first free place.
     * 
     * @param peak The summit.
     */
    private void draw(Peak peak)
    {
        final double unit = sheet.unit();
        final String name = sheet.words().getUpper(peak.name());
        final double width = sheet.fonts().italic().getWidth(name, SIZE * unit);
        for (final double[] place : PLACES)
        {
            final double x = Maths.clamp(sheet.getX(peak.x(), peak.y()) + place[0] * width,
                                         width / 2 + 6,
                                         sheet.pen().getWidth() - width / 2 - 6);
            final double y = sheet.getY(peak.x(), peak.y()) + place[1] * unit;
            final Box box = new Box(x - width / 2 - 3, y - 13 * unit, width + 6, 30 * unit);
            if (sheet.room().isFree(box))
            {
                sheet.writeName(name, SIZE, x, y);
                sheet.writeName(Integer.toString(peak.altitude()), SIZE - 1, x, y + 14 * unit);
                sheet.room().take(box);
                return;
            }
        }
    }
}
