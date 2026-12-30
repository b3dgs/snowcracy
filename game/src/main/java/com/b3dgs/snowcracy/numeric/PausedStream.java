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
package com.b3dgs.snowcracy.numeric;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Cuts what reads a file into short slices: a picture is decoded while its file is read, piece by piece, so a stop
 * before each piece cuts the decoding too.
 */
public final class PausedStream extends FilterInputStream
{
    /** The pauses. */
    private final Pause pause;

    /**
     * Create the stream.
     * 
     * @param input The file, closed with this stream.
     * @param pause The pauses.
     */
    public PausedStream(InputStream input, Pause pause)
    {
        super(input);
        this.pause = pause;
    }

    @Override
    public int read(byte[] buffer, int offset, int length) throws IOException
    {
        pause.take();
        return super.read(buffer, offset, length);
    }
}
