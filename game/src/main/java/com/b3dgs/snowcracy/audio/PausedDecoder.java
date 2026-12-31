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
package com.b3dgs.snowcracy.audio;

import java.io.IOException;
import java.io.InputStream;

import com.b3dgs.lionengine.audio.AudioDecoders;
import com.b3dgs.lionengine.audio.AudioStreamDecoder;
import com.b3dgs.lionengine.audio.PcmBuffer;
import com.b3dgs.lionengine.audio.PcmDecoding;
import com.b3dgs.lionengine.audio.PcmFormat;
import com.b3dgs.lionengine.audio.PcmSource;
import com.b3dgs.lionengine.audio.codec.mp3.Mp3Decoder;
import com.b3dgs.snowcracy.numeric.Pause;

/**
 * Reads sounds and lets the game go on meanwhile: a web page has one thread for both.
 */
final class PausedDecoder implements AudioStreamDecoder
{
    /** The frames read between two looks at the clock. */
    private static final int BLOCK = 1152;

    /** Reads the files. */
    private final AudioStreamDecoder decoder;

    /**
     * Create what reads the sounds and the music.
     * 
     * @return The decoders of all the files of the game.
     */
    static AudioDecoders createDecoders()
    {
        final AudioDecoders decoders = new AudioDecoders();
        decoders.set("mp3", createDecoder());
        return decoders;
    }

    /**
     * Create what reads one file.
     * 
     * @return The decoder.
     */
    static PausedDecoder createDecoder()
    {
        return new PausedDecoder(new Mp3Decoder());
    }

    /**
     * Create the decoder.
     * 
     * @param decoder Reads the files.
     */
    PausedDecoder(AudioStreamDecoder decoder)
    {
        super();
        this.decoder = decoder;
    }

    @Override
    public PcmBuffer decode(InputStream input) throws IOException
    {
        return PcmDecoding.readAll(open(input), PcmDecoding.DEFAULT_MAX_FRAMES, "Sound");
    }

    @Override
    public PcmSource open(InputStream input) throws IOException
    {
        return new Source(decoder.open(input), new Pause());
    }

    /**
     * A sound read by small blocks.
     * 
     * @param source The sound.
     * @param pause The pauses.
     */
    private record Source(PcmSource source, Pause pause) implements PcmSource
    {
        @Override
        public PcmFormat getFormat()
        {
            return source.getFormat();
        }

        @Override
        public int read(short[] target, int offset, int frames) throws IOException
        {
            final int channels = getFormat().channels();
            int done = 0;
            int last = 1;
            while (done < frames && last > 0)
            {
                pause.take();
                last = source.read(target, offset + done * channels, Math.min(BLOCK, frames - done));
                done += Math.max(0, last);
            }
            return done;
        }

        @Override
        public boolean continueLoop()
        {
            return source.continueLoop();
        }

        @Override
        public void close()
        {
            source.close();
        }
    }
}
