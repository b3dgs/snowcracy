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
package com.b3dgs.snowcracy.crowd;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.graphics.PngDecoder;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.numeric.PausedStream;

/**
 * The files of some pictures, each one read once. A loading worker reads them: a page of a browser would stand still
 * for most of a second if the scene did it between two frames.
 */
public final class PictureFiles
{
    /** The pixels of each file. */
    private final Map<ResourceKey, PixelBuffer> pictures = new HashMap<>();

    /**
     * Read the files.
     * 
     * @param resources The game resources.
     * @param files The files.
     * @param pause Cuts the reading.
     * @throws UncheckedIOException If they cannot be read.
     */
    public PictureFiles(Resources resources, Collection<ResourceKey> files, Pause pause)
    {
        super();
        for (final ResourceKey file : files)
        {
            try (InputStream input = new PausedStream(resources.open(file), pause))
            {
                pictures.put(file, new PngDecoder().decode(input));
            }
            catch (final IOException exception)
            {
                throw new UncheckedIOException(exception);
            }
        }
    }

    /**
     * Get the pixels of a file.
     * 
     * @param file The file, one of those read.
     * @return The pixels.
     * @throws IllegalArgumentException If it was not read.
     */
    public PixelBuffer get(ResourceKey file)
    {
        final PixelBuffer picture = pictures.get(file);
        if (picture == null)
        {
            throw new IllegalArgumentException("Not read: " + file);
        }
        return picture;
    }
}
