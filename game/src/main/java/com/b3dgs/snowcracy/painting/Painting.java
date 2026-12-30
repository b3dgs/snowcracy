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
import java.util.concurrent.atomic.AtomicReference;

import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.terrain.Exposure;

/**
 * The painted mountain, under the snow and bare: it gives the picture of any day, with a town of any size, without
 * painting the mountain again.
 */
public final class Painting // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    /** No town. */
    private static final TownSketch NOTHING = new TownSketch(List.of(), 0, 1, 1);

    /** The width, in pixels. */
    private final int width;
    /** The pixels with snow everywhere, row by row. */
    private final int[] snowy;
    /** The pixels without snow. */
    private final int[] bare;
    /** Tells how much snow each pixel shows. */
    private final SnowCover cover;
    /** The town, not on the pixels. */
    private final TownSketch town;
    /** The pauses of what draws the picture. */
    private final Pause pause;
    /** The last town painted, empty before the first one: it is another one only when the town changes. */
    private final AtomicReference<Inset> inset = new AtomicReference<>();

    /**
     * Create the painting. The arrays are kept.
     * 
     * @param width The width, in pixels.
     * @param snowy The pixels with snow everywhere, row by row.
     * @param bare The pixels without snow.
     * @param cover Tells how much snow each pixel shows.
     * @param town The town, not on the pixels.
     * @param pause The pauses of what draws the picture.
     */
    Painting(int width, int[] snowy, int[] bare, SnowCover cover, TownSketch town, Pause pause)
    {
        super();
        this.width = width;
        this.snowy = snowy;
        this.bare = bare;
        this.cover = cover;
        this.town = town;
        this.pause = pause;
    }

    /**
     * Create a painting of one picture, which no snow changes.
     * 
     * @param width The width, in pixels.
     * @param pixels The pixels, row by row.
     * @return The painting.
     */
    public static Painting of(int width, int[] pixels)
    {
        final int[] copy = pixels.clone();
        return new Painting(width, copy, copy, new SnowCover(copy.length, Exposure.NORTH), NOTHING, Pause.NONE);
    }

    /**
     * Cut the middle of a square painting.
     * 
     * @param margin The pixels to leave on each side.
     * @param side The width and the height to keep, in pixels.
     * @return The part kept.
     */
    Painting crop(int margin, int side)
    {
        final Area area = new Area(margin, margin, margin + side, margin + side);
        return new Painting(side,
                            area.copy(snowy, width),
                            area.copy(bare, width),
                            cover.copy(width, area),
                            town.cut(area),
                            pause);
    }

    /**
     * Get the picture of a day. Only the town is painted again, if it is not the last one. Several threads
     * can do it at the same time.
     * 
     * @param look The snow of the day and the size of the town.
     * @return The pixels, row by row, opaque.
     */
    public int[] draw(Look look)
    {
        final SnowDay day = new SnowDay(look.snow());
        final int[] pixels = draw(day, width, snowy, bare, cover);
        final Area area = town.getArea(width, snowy.length / width);
        if (area != null)
        {
            final Inset houses = getInset(area, look.beds());
            final int side = area.getWidth();
            final int[] drawn = draw(day, side, houses.snowy, houses.bare, houses.cover);
            for (int y = 0; y < area.getHeight(); y++)
            {
                System.arraycopy(drawn, y * side, pixels, (area.top() + y) * width + area.left(), side);
            }
        }
        return pixels;
    }

    /**
     * Draw pixels under the snow of a day.
     * 
     * @param day The snow of the day.
     * @param width The width of the picture, in pixels.
     * @param snowy The pixels with snow everywhere, row by row.
     * @param bare The pixels without snow.
     * @param cover Tells how much snow each pixel shows.
     * @return The pixels, row by row, opaque.
     */
    private int[] draw(SnowDay day, int width, int[] snowy, int[] bare, SnowCover cover)
    {
        final int[] pixels = new int[snowy.length];
        for (int i = 0; i < pixels.length; i++)
        {
            pause.take(i, width);
            final double share = cover.get(i, day);
            if (share >= 1)
            {
                pixels[i] = snowy[i];
            }
            else
            {
                pixels[i] = share <= 0 ? bare[i] : Tone.mix(bare[i], snowy[i], share);
            }
        }
        return pixels;
    }

    /**
     * Get the ground of the town with its houses.
     * 
     * @param area The part of the picture they are on.
     * @param beds The beds of the town.
     * @return The houses, painted now if they are not the last ones.
     */
    private Inset getInset(Area area, int beds)
    {
        Inset houses = inset.get();
        if (houses == null || houses.beds != beds)
        {
            final TownSketch there = town.cut(area);
            houses = new Inset(beds, area.copy(snowy, width), area.copy(bare, width), cover.copy(width, area));
            pause.take();
            final int side = area.getWidth();
            final List<TownItem> items = there.get(beds);
            new TownPainter(there, new Canvas(side, houses.snowy, houses.cover, Ink.DEEP), true).paint(items);
            pause.take();
            new TownPainter(there, new Canvas(side, houses.bare, houses.cover, Ink.DUSK), false).paint(items);
            inset.set(houses);
        }
        return houses;
    }

    /**
     * The part of the picture with the town on it.
     */
    private static final class Inset
    {
        /** The beds of the town. */
        private final int beds;
        /** The pixels with snow everywhere, row by row. */
        private final int[] snowy;
        /** The pixels without snow. */
        private final int[] bare;
        /** Tells how much snow each pixel shows. */
        private final SnowCover cover;

        /**
         * Create the part. The arrays are kept.
         * 
         * @param beds The beds of the town.
         * @param snowy The pixels with snow everywhere, row by row.
         * @param bare The pixels without snow.
         * @param cover Tells how much snow each pixel shows.
         */
        private Inset(int beds, int[] snowy, int[] bare, SnowCover cover)
        {
            super();
            this.beds = beds;
            this.snowy = snowy;
            this.bare = bare;
            this.cover = cover;
        }
    }
}
