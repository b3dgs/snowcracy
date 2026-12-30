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
package com.b3dgs.snowcracy.painting;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * Paints the chalets, the residences and the church: houses seen from the front and one side.
 */
final class HousePainter
{
    // CHECKSTYLE OFF: MagicNumber (the shape of the houses, each read once beside what it does)

    /** The colors of the wood. */
    private static final int[] WOOD =
    {
        0xFF925C36, 0xFFAA7446, 0xFF7A4E32, 0xFFBA8C5C
    };
    /** The colors of the walls. */
    private static final int[] PLASTER =
    {
        0xFFEEE2CC, 0xFFE4D0B0, 0xFFF4EEE2, 0xFFDEC4A8
    };
    /** The color of the windows. */
    private static final int GLASS = 0xFF3A3A4A;
    /** The color of the frames of the windows. */
    private static final int FRAME = 0xFFF2EADC;
    /** The color of a roof without snow. */
    private static final int TILE = 0xFF745448;
    /** The color of the walls of the church. */
    private static final int CHURCH = 0xFFF2EAD8;
    /** The color of the bell and of the cross. */
    private static final int IRON = 0xFF463C42;
    /** How much the side goes up on the picture for its length. */
    private static final double RISE = 0.34;

    /** The size of a picture from which a house shows its boards, the frames of its windows and its chimney. */
    private static final double CLOSE = 2;

    /** The picture. */
    private final Canvas canvas;
    /** The side of the sun, 1 on the right, -1 on the left. */
    private final int sun;
    /** The size of a thin line: the size of the picture against the whole one. */
    private final double zoom;
    /** Whether there is snow on the roofs. */
    private final boolean snowy;

    /**
     * Create the painter.
     * 
     * @param canvas The picture.
     * @param sun The side of the sun, 1 on the right, -1 on the left.
     * @param zoom The size of the picture against the whole one.
     * @param snowy <code>true</code> with snow on the roofs.
     */
    HousePainter(Canvas canvas, int sun, double zoom, boolean snowy)
    {
        super();
        this.canvas = canvas;
        this.sun = sun;
        this.zoom = zoom;
        this.snowy = snowy;
    }

    /**
     * Paint a chalet.
     * 
     * @param item The building.
     */
    void paintChalet(TownItem item)
    {
        final double scale = item.scale();
        final double look = item.look();
        final int wood = WOOD[(int) (item.shape() * 3.999)];
        final House house = new House((8.2 + 1.6 * look) * scale,
                                      (5.6 + 2.4 * item.shape()) * scale,
                                      (4.8 + 1.4 * look) * scale,
                                      3.7 * scale,
                                      look * 7 % 1 < 0.5 ? 1 : -1,
                                      PLASTER[(int) (look * 3.999)],
                                      wood);
        final double y = item.y();
        final double wall = house.wall;
        final double corner = paint(item, house);
        final double left = corner - house.side * house.front;
        paintWindows(new Windows(left, corner, y - wall * 1.02, y - wall * 0.5, 2, 1), 1.5 * scale, 0);
        final double inset = house.side * house.front * 0.1;
        canvas.line(left + inset,
                    y - wall * 0.44,
                    corner - inset,
                    y - wall * 0.44,
                    0.9 * scale,
                    Tone.tint(wood, 0.55),
                    0.9);
        paintWindows(new Windows(corner, corner + house.side * house.length, y - wall * 0.95, y - wall * 0.5, 2, 1),
                     1.2 * scale,
                     house.length * RISE);
    }

    /**
     * Paint a hotel or a block of flats: long, with several floors and balconies.
     * 
     * @param item The building.
     */
    void paintResidence(TownItem item)
    {
        final double scale = item.scale();
        final double look = item.look();
        final int tint = (int) (item.shape() * 3.999);
        final House house = new House((11 + 2 * look) * scale,
                                      (16 + 4 * item.shape()) * scale,
                                      (9.5 + 3.5 * look) * scale,
                                      4.6 * scale,
                                      item.shape() < 0.5 ? 1 : -1,
                                      PLASTER[(int) (look * 3.999)],
                                      look < 0.45 ? WOOD[tint] : PLASTER[tint]);
        final double corner = paint(item, house);
        final double left = corner - house.side * house.front;
        final double end = corner + house.side * house.length;
        final double inset = 0.8 * house.side * zoom;
        final double y = item.y();
        final int floors = house.wall > 11.5 * scale ? 4 : 3;
        final double rise = house.length * RISE;
        paintWindows(new Windows(left + inset, corner - inset, y - house.wall, y - zoom, 3, floors), 1.5 * scale, 0);
        paintWindows(new Windows(corner + inset, end - inset, y - house.wall, y - zoom, 6, floors), 1.4 * scale, rise);
        for (int i = 1; i < floors; i++)
        {
            final double floor = y - house.wall * i / floors;
            canvas.line(corner, floor, end, floor - rise, 0.9 * scale, Tone.tint(WOOD[2], 0.8), 0.75);
        }
    }

    /**
     * Paint the church, with its tower on the left.
     * 
     * @param item The building.
     */
    void paintChurch(TownItem item)
    {
        final double scale = item.scale();
        final double x = item.x();
        final double y = item.y();
        final House house = new House(9.5 * scale, 13 * scale, 8 * scale, 6 * scale, 1, CHURCH, CHURCH);
        paint(new TownItem(item.kind(), x + 5 * scale, y, scale, 0, 0, item.altitude(), item.beds()), house);
        paintWindows(new Windows(x + 4 * scale, x + 16 * scale, y - 7 * scale, y - 2 * scale, 3, 1),
                     1.7 * scale,
                     4 * scale);
        final double tower = x - 9.5 * scale;
        final double half = 3.2 * scale;
        final double top = y - 19 * scale;
        final double tip = top - 17 * scale;
        final double eave = half * 1.36;
        canvas.fillBox(tower - half, top, tower + half, y + 0.5 * zoom, CHURCH, 1);
        canvas.fillBox(tower - sun * half, top, tower, y + 0.5 * zoom, Ink.SHADE, 0.55);
        canvas.fillBox(tower - 1.1 * scale, top + 2 * scale, tower + 1.1 * scale, top + 5.6 * scale, IRON, 0.9);
        canvas.fill(0xFF5C5262, 1, tower - eave, top, tower + eave, top, tower, tip);
        canvas.fill(snowy ? Ink.SNOW : 0xFF8C7A80, 0.8, tower, top, tower + sun * eave, top, tower, tip);
        canvas.line(tower, tip + scale, tower, tip - 3 * scale, zoom, IRON, 0.9);
    }

    /**
     * Paint a house: its shadow, two walls, and a roof with its load of snow.
     * 
     * @param item The building.
     * @param house Its shape.
     * @return The column of the corner between its front and its side.
     */
    private double paint(TownItem item, House house)
    {
        final double y = item.y();
        final double left = item.x() - house.side * (house.front + house.length) / 2;
        final double corner = left + house.side * house.front;
        final double end = corner + house.side * house.length;
        final double up = house.length * RISE;
        final double wall = house.wall;
        final double foot = wall * 0.38;
        final double middle = (left + corner) / 2;
        paintShadow(house, sun > 0 ? Math.min(left, end) : Math.max(left, end), y);
        final double sideTint = house.side * sun > 0 ? 1.02 : 0.62;
        final double frontTint = house.side * sun < 0 ? 1 : 0.86;
        canvas.fill(Tone.tint(house.upper, sideTint),
                    1,
                    corner,
                    y,
                    end,
                    y - up,
                    end,
                    y - up - wall,
                    corner,
                    y - wall);
        canvas.fill(Tone.tint(house.base, sideTint), 1, corner, y, end, y - up, end, y - up - foot, corner, y - foot);
        canvas.fill(Tone.tint(house.upper, frontTint),
                    1,
                    left,
                    y,
                    corner,
                    y,
                    corner,
                    y - wall,
                    middle,
                    y - wall - house.roof,
                    left,
                    y - wall);
        canvas.fillBox(left, y - foot, corner, y, Tone.tint(house.base, frontTint), 1);
        if (zoom >= CLOSE)
        {
            paintPlanks(house, new Windows(left, corner, y - wall, y - foot, 0, 0), 0, frontTint);
            paintPlanks(house, new Windows(corner, end, y - wall, y - foot, 0, 0), up, sideTint);
            canvas.line(left, y, corner, y, zoom / 2, Ink.DEEP, 0.35);
            canvas.line(corner, y, end, y - up, zoom / 2, Ink.DEEP, 0.35);
        }
        paintRoof(house, left, y - wall, snowy);
        return corner;
    }

    /**
     * Paint the shadow of a house on the snow.
     * 
     * @param house The house.
     * @param x The column of its side away from the sun.
     * @param y The line of its foot.
     */
    private void paintShadow(House house, double x, double y)
    {
        final double up = house.length * RISE;
        final double eave = x - sun * house.wall * 0.75;
        canvas.fill(canvas.getShadow(),
                    0.34,
                    x,
                    y + 0.6 * zoom,
                    eave,
                    y + 1.6 * zoom - up * 0.15,
                    x - sun * (house.wall + house.roof) * 0.75,
                    y - up * 0.5,
                    eave,
                    y - up - 0.8 * zoom,
                    x,
                    y - up - zoom);
    }

    /**
     * Paint the roof of a house: the slope over the side, then the edge of the other one.
     * 
     * @param house The house.
     * @param left The column of the far corner of its front.
     * @param y The line of the top of its walls.
     * @param snowy <code>true</code> with snow on it.
     */
    private void paintRoof(House house, double left, double y, boolean snowy)
    {
        final int side = house.side;
        final double up = house.length * RISE;
        final double middle = left + side * house.front / 2;
        final double over = side * house.front * 0.13;
        final double corner = left + side * house.front + over;
        final double end = corner + side * house.length;
        final double eave = y + 0.26 * house.roof;
        final double top = y - house.roof;
        final int lit = snowy ? Ink.SNOW : Tone.tint(TILE, 1.15);
        final int dark = snowy ? Tone.mix(Ink.SNOW_COOL, Ink.SHADE, 0.35) : Tone.tint(TILE, 0.8);
        final boolean sunny = side * sun > 0;
        canvas.fill(sunny ? lit : dark,
                    1,
                    middle,
                    top - 0.8 * zoom,
                    middle + side * house.length,
                    top - up - 0.8 * zoom,
                    end,
                    eave - up,
                    corner,
                    eave);
        canvas.line(middle,
                    top - 0.4 * zoom,
                    left - over,
                    eave,
                    Math.max(1.3 * zoom, house.front * 0.14),
                    sunny ? dark : lit,
                    1);
        canvas.line(corner,
                    eave + 0.8 * zoom,
                    end,
                    eave - up + 0.8 * zoom,
                    0.9 * zoom,
                    Tone.tint(house.upper, 0.4),
                    0.6);
        if (zoom >= CLOSE)
        {
            paintRoofDetails(house, middle, top, corner, eave, snowy);
        }
    }

    /**
     * Paint the boards of a wall, as thin lines.
     * 
     * @param house The house.
     * @param wall The place of the wall.
     * @param rise How much the wall goes up on the picture, in pixels.
     * @param tint How bright it is.
     */
    private void paintPlanks(House house, Windows wall, double rise, double tint)
    {
        final int count = (int) Math.round((wall.bottom - wall.top) / (0.75 * zoom));
        for (int i = 1; i < count; i++)
        {
            final double y = Maths.mix(wall.top, wall.bottom, i / (double) count);
            canvas.line(wall.left, y, wall.right, y - rise, zoom / 8, Tone.tint(house.upper, 0.72 * tint), 0.5);
        }
    }

    /**
     * Paint what is seen of a roof from close only: the thickness of its snow over the side, the marks of the wind on
     * it, and the chimney.
     * 
     * @param house The house.
     * @param middle The column of the top of the roof over the front.
     * @param top The line of the top of the roof.
     * @param corner The column of the edge of the roof over the front.
     * @param eave The line of the edge of the roof.
     * @param snowy <code>true</code> when snow covers it.
     */
    private void paintRoofDetails(House house, double middle, double top, double corner, double eave, boolean snowy)
    {
        final double up = house.length * RISE;
        final double length = house.side * house.length;
        final int edge = snowy ? Ink.SNOW : Tone.tint(TILE, 1.4);
        canvas.line(corner, eave, corner + length, eave - up, 0.7 * zoom, edge, 0.85);
        for (int i = 1; i < 4; i++)
        {
            final double x = Maths.mix(middle, corner, i / 4.0);
            final double y = Maths.mix(top, eave, i / 4.0);
            canvas.line(x + length * 0.06 * i,
                        y - up * 0.06 * i,
                        x + length * (1 - 0.08 * i),
                        y - up * (1 - 0.08 * i),
                        zoom / 5,
                        snowy ? Ink.SNOW : Tone.tint(TILE, 0.6),
                        0.4);
        }
        final double half = 0.6 * zoom;
        final double x = Maths.mix(middle, corner, 0.3) + length * 0.62;
        final double y = Maths.mix(top, eave, 0.3) - up * 0.62;
        final double high = y - 2.6 * zoom;
        canvas.fillBox(x - half, high, x + half, y, 0xFFB4A698, 1);
        canvas.fillBox(sun > 0 ? x - half : x, high, sun > 0 ? x : x + half, y, 0xFF6E625E, 0.7);
        canvas.fillBox(x - half * 1.3, high - half * 0.8, x + half * 1.3, high, snowy ? Ink.SNOW : IRON, 1);
    }

    /**
     * Paint the windows of a wall.
     * 
     * @param windows The windows.
     * @param size The size of a window, in pixels.
     * @param rise How much the wall goes up on the picture, in pixels.
     */
    private void paintWindows(Windows windows, double size, double rise)
    {
        for (int i = 0; i < windows.rows * windows.columns; i++)
        {
            final int row = i / windows.columns;
            final double along = (i % windows.columns + 0.5) / windows.columns;
            final double x = Maths.mix(windows.left, windows.right, along);
            final double y = Maths.mix(windows.top, windows.bottom, (row + 0.5) / windows.rows)
                             - rise * along;
            if (zoom >= CLOSE)
            {
                paintWindow(x, y, size, rise / (windows.right - windows.left));
            }
            else
            {
                canvas.fillBox(x - size / 2, y - size * 0.6, x + size / 2, y + size * 0.6, GLASS, 0.85);
            }
        }
    }

    /**
     * Paint a window seen from close: its frame, its glass with the light of the sky, its bars and the snow on it.
     * 
     * @param x The column of its middle.
     * @param y The line of its middle.
     * @param size Its width, in pixels.
     * @param rise How much the wall goes up for a pixel to the right.
     */
    private void paintWindow(double x, double y, double size, double rise)
    {
        final double half = size / 2;
        final double high = size * 0.6;
        fillSlanted(x, y, half * 1.3, high * 1.25, rise, FRAME, 0.95);
        fillSlanted(x, y, half, high, rise, GLASS, 0.95);
        fillSlanted(x, y - high * 0.5, half, high * 0.5, rise, 0xFF7FA4BE, 0.45);
        fillSlanted(x, y, size * 0.05, high, rise, FRAME, 0.95);
        fillSlanted(x, y - high * 0.2, half, size * 0.05, rise, FRAME, 0.95);
        fillSlanted(x, y + high * 1.3, half * 1.45, size * 0.09, rise, Tone.tint(FRAME, 0.75), 0.95);
    }

    /**
     * Fill a box on a wall that goes up on the picture.
     * 
     * @param x The column of its middle.
     * @param y The line of its middle.
     * @param half Half of its width.
     * @param high Half of its height.
     * @param rise How much the wall goes up for a pixel to the right.
     * @param color The color.
     * @param share How much of what is under it is painted, from 0 to 1.
     */
    private void fillSlanted(double x, double y, double half, double high, double rise, int color, double share)
    {
        final double up = half * rise;
        canvas.fill(color,
                    share,
                    x - half,
                    y - high + up,
                    x + half,
                    y - high - up,
                    x + half,
                    y + high - up,
                    x - half,
                    y + high + up);
    }

    /**
     * The shape of a house, in pixels.
     * 
     * @param front The width of its front.
     * @param length The width of its side on the picture.
     * @param wall The height of its walls.
     * @param roof The height of its roof over them.
     * @param side The place of its side, 1 on the right of the front, -1 on the left.
     * @param base The color of the foot of the walls.
     * @param upper The color of the top of the walls.
     */
    private record House(double front, double length, double wall, double roof, int side, int base, int upper)
    {
        // Values only.
    }

    /**
     * The windows of a wall.
     * 
     * @param left The column where the wall starts.
     * @param right The column where the wall ends.
     * @param top The line of the top of the wall.
     * @param bottom The line of the foot of the wall.
     * @param columns The number of windows on a floor.
     * @param rows The number of floors.
     */
    private record Windows(double left, double right, double top, double bottom, int columns, int rows)
    {
        // Values only.
    }
}
