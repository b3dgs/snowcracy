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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.b3dgs.lionengine.audio.FakeAudioBackend;
import com.b3dgs.lionengine.audio.PcmFormat;
import com.b3dgs.lionengine.audio.PcmSource;
import com.b3dgs.lionengine.audio.ShortSoundCache;
import com.b3dgs.lionengine.composition.GameLaunch;
import com.b3dgs.lionengine.testsupport.HeadlessPlatform;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionengine.resources.MemoryProvider;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.SaveStore;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.season.Season;

/**
 * Test {@link Soundscape} and the files it plays.
 */
final class SoundscapeTest
{
    /** The rate of the files, in frames per second. */
    private static final int RATE = 44_100;
    /** The duration of a step, in seconds. */
    private static final double STEP = 0.25;
    /** The length of the shortest piece of music, in seconds. */
    private static final int SHORTEST = 60;

    /** The platform. */
    private final HeadlessPlatform platform = new HeadlessPlatform(320, 240);
    /** The launch. */
    private final GameLaunch launch = new GameLaunch(Game.createOptions(), platform, new RecordingBackend(), () -> 0L);
    /** Plays the sounds. */
    private final FakeAudioBackend backend = new FakeAudioBackend(launch.getInbox());

    /**
     * Create the test.
     */
    SoundscapeTest()
    {
        super();
        launch.setAudioBackend(backend);
    }

    /**
     * Go on, with what the workers read.
     * 
     * @param sounds What is heard.
     * @param season The days.
     * @param steps The number of steps.
     */
    private void update(Soundscape sounds, Season season, int steps)
    {
        for (int i = 0; i < steps; i++)
        {
            sounds.update(STEP, season, false, 1, false);
            platform.getWorkerPool().runAll();
            launch.getInbox().deliverAll();
            backend.advance((int) (STEP * RATE));
        }
    }

    /**
     * Create the days.
     * 
     * @return The days of a developed resort.
     */
    private static Season createSeason()
    {
        return TestArea.createSeason(TestArea.create(Start.DEVELOPED), true);
    }

    /**
     * Read a file to its end.
     * 
     * @param key The file.
     * @param channels The channels it must have.
     * @return Its duration, in seconds.
     * @throws IOException If it cannot be read.
     */
    private static double measure(ResourceKey key, int channels) throws IOException
    {
        try (InputStream input = Game.createResources().open(key);
             PcmSource sound = PausedDecoder.createDecoder().open(input))
        {
            assertEquals(new PcmFormat(RATE, channels), sound.getFormat(), key.path());
            final short[] block = new short[RATE * channels];
            int frames = 0;
            int read = sound.read(block, 0, RATE);
            while (read > 0)
            {
                frames += read;
                read = sound.read(block, 0, RATE);
            }
            return (double) frames / RATE;
        }
    }

    /**
     * Test that each effect is short.
     * 
     * @param effect The effect.
     * @throws IOException If it cannot be read.
     */
    @ParameterizedTest
    @EnumSource(Effect.class)
    void testEffect(Effect effect) throws IOException
    {
        assertTrue(measure(effect.getFile(), PcmFormat.MONO) < ShortSoundCache.MAX_SECONDS);
    }

    /**
     * Test that each ambience can be kept whole.
     * 
     * @param ambience The ambience.
     * @throws IOException If it cannot be read.
     */
    @ParameterizedTest
    @EnumSource(Ambience.class)
    void testAmbience(Ambience ambience) throws IOException
    {
        assertTrue(measure(ambience.getFile(), PcmFormat.MONO) < ShortSoundCache.MAX_SECONDS);
    }

    /**
     * Test that each piece of music is a long one.
     * 
     * @param tune The piece.
     * @throws IOException If it cannot be read.
     */
    @ParameterizedTest
    @EnumSource(Tune.class)
    void testTune(Tune tune) throws IOException
    {
        assertTrue(measure(tune.getFile(), PcmFormat.STEREO) > SHORTEST);
    }

    /**
     * Test that the sounds are read while the game goes on, then the wind is heard, the effects are played, and the
     * music starts, and that nothing is left once it is closed.
     */
    @Test
    void testUpdate()
    {
        final Season season = createSeason();
        final Soundscape sounds = new Soundscape(launch.getContext());
        sounds.play(Effect.PRESS);
        assertEquals(0, backend.getPlayingCount(), "Not read yet");
        update(sounds, season, Effect.values().length + Ambience.values().length + 2);
        assertFalse(backend.getPlayingVoices().isEmpty());
        assertEquals(1, backend.getStreamVoices().size());
        assertEquals(Tune.GREEN_SEASON, sounds.getTune());
        final int before = backend.getPlayed().size();
        sounds.play(Effect.PRESS);
        sounds.play(null);
        assertEquals(before + 1, backend.getPlayed().size());
        sounds.close();
        assertTrue(backend.getStreamVoices().isEmpty());
        assertEquals(1, backend.getPlayingCount(), "The end of the last effect");
        backend.advance(RATE);
        assertEquals(0, backend.getPlayingCount());
        launch.close();
    }

    /**
     * Test that the music stops when it is not wanted, comes back at once with another piece, and rests after it.
     */
    @Test
    void testMusic()
    {
        final Season season = createSeason();
        final Soundscape sounds = new Soundscape(launch.getContext());
        update(sounds, season, 20);
        assertEquals(1, backend.getStreamVoices().size());
        final Tune first = sounds.getTune();
        sounds.getVolumes().toggle(Channel.MUSIC);
        sounds.save();
        update(sounds, season, 10);
        assertEquals(0, backend.getStreamVoices().size());
        sounds.getVolumes().toggle(Channel.MUSIC);
        sounds.save();
        update(sounds, season, 3);
        assertEquals(1, backend.getStreamVoices().size());
        assertNotEquals(first, sounds.getTune());
        sounds.close();
        launch.close();
    }

    /**
     * Test that the volumes are found again the next time, whatever the resort is.
     */
    @Test
    void testVolumes()
    {
        final SaveStore store = new SaveStore(new MemoryProvider());
        launch.openStorage((name, log, limit) -> store);
        final Soundscape sounds = new Soundscape(launch.getContext());
        sounds.getVolumes().change(Channel.MUSIC, -3);
        sounds.getVolumes().toggle(Channel.SOUNDS);
        sounds.save();
        final Volumes again = new Soundscape(launch.getContext()).getVolumes();
        assertEquals(Channel.MUSIC.getUsual() - 3, again.getLevel(Channel.MUSIC));
        assertTrue(again.isOn(Channel.MUSIC));
        assertFalse(again.isOn(Channel.SOUNDS));
        launch.close();
    }
}
