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
package com.b3dgs.snowcracy.townview;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.isometric.Bitmap;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.townlife.Look;

/**
 * The pictures of what lives in the town, one for each direction and each step: the vehicles, the people, the lights,
 * the smoke and the birds. The transparent parts around each of them are cut.
 */
final class LifePictures
{
    // CHECKSTYLE OFF: MagicNumber (the sizes of the files, in the order of their script)
    /** The directions of a vehicle. */
    static final int TURNS = 16;
    /** The directions of somebody. */
    static final int SIDES = 4;
    /** The pictures of a step. */
    static final int STEPS = 4;
    /** The rows of the small vehicles. */
    private static final int SMALL = 8;
    /** The rows of the large vehicles. */
    private static final int LARGE = 5;
    /** The first picture of the small vehicles, those of a direction side by side. */
    static final int CARS = 0;
    /** The first picture of the large vehicles. */
    static final int TRUCKS = CARS + SMALL * TURNS;
    /** The first picture of the people. */
    static final int PEOPLE = TRUCKS + LARGE * TURNS;
    /** The first picture of the lights before a vehicle. */
    static final int BEAMS = PEOPLE + Look.ROWS * SIDES * STEPS;
    /** The first picture of the lights behind it. */
    static final int TAILS = BEAMS + TURNS;
    /** The light of the plough. */
    static final int BEACON = TAILS + TURNS;
    /** The light of a lantern. */
    static final int LANTERN = BEACON + 1;
    /** The smoke. */
    static final int SMOKE = BEACON + 2;
    /** The first picture of the birds. */
    static final int BIRDS = BEACON + 8;
    /** The number of pictures. */
    static final int COUNT = BIRDS + STEPS;
    /** The files. */
    private static final Sheet[] SHEETS =
    {
        new Sheet("cars", 80, 64, 40, 40),
        new Sheet("large", 144, 128, 72, 80),
        new Sheet("people", 40, 48, 20, 42),
        new Sheet("lights", 192, 128, 96, 64),
        new Sheet("birds", 24, 16, 12, 8)
    };
    /** How much larger the people are when they are seen from far. */
    private static final double FAR = 1.35;
    /** The width of a cell under which they are so, in pixels. */
    private static final double SMALLEST = 64;
    // CHECKSTYLE ON: MagicNumber

    /** The pictures at the size of their files. */
    private final List<Frame> files = new ArrayList<>(COUNT);
    /** The last ones made. */
    private List<Frame> last = List.of();
    /** The width of a cell for the last ones, in pixels. */
    private int size;

    /**
     * Read the pictures.
     * 
     * @param resources The game resources.
     * @param pause Stops for a moment from time to time.
     */
    LifePictures(Resources resources, Pause pause)
    {
        super();
        for (final Sheet sheet : SHEETS)
        {
            final Bitmap all = Bitmap.read(resources, new ResourceKey("images/life/" + sheet.name + ".png"), pause);
            final int columns = all.getWidth() / sheet.width;
            for (int i = 0; i < columns * (all.getHeight() / sheet.height); i++)
            {
                files.add(cut(all, i % columns * sheet.width, i / columns * sheet.height, sheet));
                pause.take();
            }
        }
    }

    /**
     * Cut a picture out of its file, without the transparent parts around it.
     * 
     * @param all The file.
     * @param left The first column.
     * @param top The first line.
     * @param sheet How the file is made.
     * @return The picture, with a single transparent point if it is empty.
     */
    private static Frame cut(Bitmap all, int left, int top, Sheet sheet)
    {
        int right = 0;
        int bottom = 0;
        int first = sheet.width - 1;
        int line = sheet.height - 1;
        for (int i = 0; i < sheet.width * sheet.height; i++)
        {
            final int x = i % sheet.width;
            final int y = i / sheet.width;
            if (all.getPixels()[(top + y) * all.getWidth() + left + x] >>> Integer.SIZE - Byte.SIZE != 0)
            {
                first = Math.min(first, x);
                right = Math.max(right, x);
                line = Math.min(line, y);
                bottom = Math.max(bottom, y);
            }
        }
        if (right < first)
        {
            return new Frame(all.cut(left, top, 1, 1), 0, 0);
        }
        return new Frame(all.cut(left + first, top + line, right - first + 1, bottom - line + 1),
                         first - sheet.middleX,
                         line - sheet.middleY);
    }

    /**
     * Get the pictures at the size they are drawn.
     * 
     * @param cell The width of a cell, in pixels.
     * @param pause Stops for a moment from time to time.
     * @return The pictures, kept for the next time.
     */
    List<Frame> get(int cell, Pause pause)
    {
        if (size != cell)
        {
            final double scale = (double) cell / TownCamera.FULL;
            final double far = Maths.mix(FAR, 1, Maths.clamp((cell - SMALLEST) / (TownCamera.FULL - SMALLEST), 0, 1));
            final List<Frame> made = new ArrayList<>(COUNT);
            for (int i = 0; i < files.size(); i++)
            {
                made.add(resize(files.get(i), i >= PEOPLE && i < BEAMS ? scale * far : scale, pause));
            }
            last = made;
            size = cell;
        }
        return last;
    }

    /**
     * Give a picture its size.
     * 
     * @param frame The picture.
     * @param scale The scale.
     * @param pause Stops for a moment from time to time.
     * @return The picture at its size.
     */
    private static Frame resize(Frame frame, double scale, Pause pause)
    {
        final Bitmap picture = frame.picture;
        return new Frame(picture.resize((int) Math.max(1, Math.round(picture.getWidth() * scale)),
                                        (int) Math.max(1, Math.round(picture.getHeight() * scale)),
                                        pause),
                         (int) Math.round(frame.left * scale),
                         (int) Math.round(frame.top * scale));
    }

    /**
     * How a file is made: pictures of the same size, side by side.
     * 
     * @param name The name of the file.
     * @param width The width of a picture, in pixels.
     * @param height Its height, in pixels.
     * @param middleX The column of its place on the ground.
     * @param middleY The line of its place on the ground.
     */
    private record Sheet(String name, int width, int height, int middleX, int middleY)
    {
        // Values only.
    }

    /**
     * A picture and where it is from its place on the ground.
     * 
     * @param picture The picture.
     * @param left The columns from the place on the ground.
     * @param top The lines from it.
     */
    record Frame(Bitmap picture, int left, int top)
    {
        // Values only.
    }
}
