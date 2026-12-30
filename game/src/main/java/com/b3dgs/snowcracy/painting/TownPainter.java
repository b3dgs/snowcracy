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

import java.util.List;

import com.b3dgs.lionengine.RandomSource;

/**
 * Paints the town and the hamlets, from far to near.
 */
final class TownPainter
{
    // CHECKSTYLE OFF: MagicNumber (the shape of the buildings, each read once beside what it does)

    /** The colors of the cars. */
    private static final int[] CARS =
    {
        0xFFC42C2A, 0xFF2A4A8C, 0xFFF0F0F0, 0xFF34363E, 0xFF969EA8, 0xFFDEAA3C
    };
    /** The rows of the car park. */
    private static final int CAR_ROWS = 4;
    /** The places of a row of the car park. */
    private static final int CAR_COLUMNS = 15;

    /** The picture. */
    private final Canvas canvas;
    /** The seed of the area. */
    private final long seed;
    /** The size of a thin line: the size of the picture against the whole one. */
    private final double zoom;
    /** Whether there is snow on the roofs and on the trees. */
    private final boolean snowy;
    /** Paints the houses. */
    private final HousePainter houses;
    /** The side of the sun, 1 on the right, -1 on the left. */
    private final int sun;

    /**
     * Create the painter.
     * 
     * @param town The town.
     * @param canvas The picture.
     * @param snowy Whether there is snow on the roofs and on the trees.
     */
    TownPainter(TownSketch town, Canvas canvas, boolean snowy)
    {
        super();
        this.canvas = canvas;
        this.snowy = snowy;
        seed = town.seed();
        sun = town.sun();
        zoom = town.zoom();
        houses = new HousePainter(canvas, sun, zoom, snowy);
    }

    /**
     * Paint buildings and the trees beside them.
     * 
     * @param items What to paint, from far to near.
     */
    void paint(List<TownItem> items)
    {
        items.forEach(this::paint);
        canvas.setAltitude(Double.NaN);
    }

    /**
     * Paint an item.
     * 
     * @param item The item.
     */
    private void paint(TownItem item)
    {
        canvas.setAltitude(item.altitude());
        switch (item.kind())
        {
            case CHALET -> houses.paintChalet(item);
            case RESIDENCE -> houses.paintResidence(item);
            case CHURCH -> houses.paintChurch(item);
            case STATION -> paintStation(item);
            case CAR_PARK -> paintCarPark(item);
            default -> paintTree(item);
        }
    }

    /**
     * Paint the lift station: low, wide, with glass towards the snow front.
     * 
     * @param item The building.
     */
    private void paintStation(TownItem item)
    {
        final double scale = item.scale();
        final double x = item.x();
        final double y = item.y();
        final double half = 13.5 * scale;
        final double top = y - 8.5 * scale;
        final double wide = half + 1.5 * scale;
        final double narrow = half - 1.5 * scale;
        canvas.fill(canvas.getShadow(),
                    0.3,
                    x - half - 5 * scale,
                    y + 2.4 * scale,
                    x + half + 5 * scale,
                    y + 2.4 * scale,
                    x + half + scale,
                    y - scale,
                    x - half - scale,
                    y - scale);
        canvas.fillBox(x - half, top, x + half, y, 0xFFCCD0D6, 1);
        canvas.fillBox(x - narrow, top + 1.5 * scale, x + narrow, y - 2 * scale, 0xFF4A7A9C, 1);
        for (int i = 1; i < 6; i++)
        {
            final double post = x - half + half * i / 3;
            canvas.line(post, top + 1.5 * scale, post, y - 1.5 * scale, 0.9 * zoom, 0xFFE2E8EE, 0.9);
        }
        canvas.fillBox(x - wide, top - 1.2 * scale, x + wide, top + 0.8 * scale, 0xFFBE302E, 1);
        final double ridge = half - 3 * scale;
        canvas.fill(snowy ? Ink.SNOW : 0xFF969AA0,
                    1,
                    x - wide,
                    top - 1.2 * scale,
                    x + wide,
                    top - 1.2 * scale,
                    x + ridge,
                    top - 5.4 * scale,
                    x - ridge,
                    top - 5.4 * scale);
    }

    /**
     * Paint the car park, with some places empty.
     * 
     * @param item The car park.
     */
    private void paintCarPark(TownItem item)
    {
        final double scale = item.scale();
        final double y = item.y();
        final double left = item.x() - 33 * scale;
        final double right = item.x() + 33 * scale;
        final double top = y - 17 * scale;
        canvas.fill(snowy ? 0xFFC4C8D0 : 0xFF969698,
                    1,
                    left,
                    y + 2 * zoom,
                    right,
                    y + 2 * zoom,
                    right - 5 * scale,
                    top,
                    left + 5 * scale,
                    top);
        final RandomSource random = new RandomSource(seed * 29 + 11);
        for (int i = 0; i < CAR_ROWS * CAR_COLUMNS; i++)
        {
            if (random.nextDouble() >= 0.2)
            {
                final int row = i / CAR_COLUMNS;
                final int color = CARS[random.nextInt(CARS.length)];
                final double carX = left + (6.8 + i % CAR_COLUMNS * 3.55) * scale;
                final double carY = top + (2 + row * 4.5) * scale;
                canvas.fillBox(carX, carY, carX + 2.4 * scale, carY + 2.7 * scale, color, 1);
                canvas.fillBox(carX, carY, carX + 2.4 * scale, carY + 0.8 * scale, Tone.tint(color, 0.5), 0.8);
            }
        }
    }

    /**
     * Paint a tree beside a chalet.
     * 
     * @param item The tree.
     */
    private void paintTree(TownItem item)
    {
        final double x = item.x();
        final double height = 9 * item.scale();
        canvas.line(x, item.y(), x - sun * height * 0.6, item.y() + zoom, 1.8 * zoom, canvas.getShadow(), 0.3);
        for (int i = 0; i < 3; i++)
        {
            final double y = item.y() - height * i * 0.26;
            final double half = height * (0.3 - 0.07 * i);
            final double top = y - height * 0.48;
            canvas.fill(Ink.TREE, 1, x - half, y, x + half, y, x, top);
            canvas.fill(Ink.TREE_LIT, 0.6, x, y, x + sun * half, y, x, top);
            if (snowy)
            {
                canvas.line(x, y - height * 0.4, x + sun * half * 0.8, y - height * 0.08, 0.9 * zoom, Ink.SNOW, 0.7);
            }
        }
    }
}
