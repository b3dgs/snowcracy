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
package com.b3dgs.snowcracy.atmosphere;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngDecoder;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.numeric.PausedStream;

/**
 * The files of the pictures of the weather, read on a loading worker.
 * 
 * @param fog The clouds of the fog and of the sky.
 * @param flakes The flakes, beside each other.
 * @param rain The drops, beside each other.
 * @param wind The gusts, under each other.
 */
public record WeatherImages(PixelBuffer fog, PixelBuffer flakes, PixelBuffer rain, PixelBuffer wind)
{
    /**
     * Read the files.
     * 
     * @param resources The game resources.
     * @param pause The pauses.
     * @return The pictures.
     */
    public static WeatherImages read(Resources resources, Pause pause)
    {
        return new WeatherImages(read(resources, pause, "fog.png"),
                                 read(resources, pause, "flakes.png"),
                                 read(resources, pause, "rain.png"),
                                 read(resources, pause, "wind.png"));
    }

    /**
     * Read a file.
     * 
     * @param resources The game resources.
     * @param pause The pauses.
     * @param name The name of the file.
     * @return The picture.
     * @throws UncheckedIOException If it cannot be read.
     */
    private static PixelBuffer read(Resources resources, Pause pause, String name)
    {
        final ResourceKey file = new ResourceKey("images/weather/" + name);
        try (InputStream input = new PausedStream(resources.open(file), pause))
        {
            return new PngDecoder().decode(input);
        }
        catch (final IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }
}
