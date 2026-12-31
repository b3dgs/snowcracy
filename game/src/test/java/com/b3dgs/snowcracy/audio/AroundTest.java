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
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Test {@link Around}, {@link Mood} and {@link Volumes}.
 */
final class AroundTest
{
    /** The precision of a level. */
    private static final double PRECISION = 1e-9;

    /**
     * Create the test.
     */
    AroundTest()
    {
        super();
    }

    /**
     * Create a calm day.
     * 
     * @param town Whether the town is shown.
     * @param near How close the player looks.
     * @param gusts The gusts.
     * @param busy How many of everything there is.
     * @return What is around.
     */
    private static Around create(boolean town, double near, double gusts, int busy)
    {
        return new Around(town, near, gusts, -5, 50, false, false, false, busy, busy, busy, busy);
    }

    /**
     * Test that only the wind is left when nothing moves, and that each level stays between its ends.
     */
    @Test
    void testLevels()
    {
        for (final Ambience ambience : Ambience.values())
        {
            assertEquals(ambience == Ambience.WIND, ambience.getLevel(create(false, 0, 0, 0)) > 0, ambience.name());
            for (final boolean town : new boolean[]
            {
                false, true
            })
            {
                final double level = ambience.getLevel(create(town, 1, 500, 100_000));
                assertTrue(level >= 0 && level <= 1, ambience.name());
            }
        }
    }

    /**
     * Test that the lifts and the skiers come closer with the map while the wind goes away, and that the streets are
     * heard in the town.
     */
    @Test
    void testPlace()
    {
        final Around far = create(false, 0, 60, 10);
        final Around near = create(false, 1, 60, 10);
        final Around town = create(true, 0, 60, 10);
        assertTrue(far.getCables() < near.getCables());
        assertTrue(far.getSkis() < near.getSkis());
        assertTrue(far.getWind() > near.getWind());
        assertEquals(0, far.getVoices(), PRECISION);
        assertTrue(town.getVoices() > near.getVoices());
        assertTrue(town.getCables() < far.getCables());
        assertTrue(town.getWind() < near.getWind());
        assertTrue(create(false, 0, 80, 0).getGale() > 0);
        assertEquals(0, far.getFans() - Ambience.CANNONS.getLevel(far), PRECISION);
    }

    /**
     * Test that birds sing on mild days, crickets in warm nights, neither on snow nor in the rain.
     */
    @Test
    void testAnimals()
    {
        final Around day = new Around(false, 1, 0, 15, 0, false, false, false, 0, 0, 0, 0);
        final Around night = new Around(false, 1, 0, 15, 0, false, false, true, 0, 0, 0, 0);
        final Around rain = new Around(false, 1, 0, 15, 0, true, true, false, 0, 0, 0, 0);
        final Around snow = new Around(false, 1, 0, 15, 30, false, false, true, 0, 0, 0, 0);
        assertTrue(day.getBirds() > 0);
        assertEquals(0, day.getCrickets(), PRECISION);
        assertEquals(0, night.getBirds(), PRECISION);
        assertTrue(night.getCrickets() > 0);
        assertEquals(0, rain.getBirds(), PRECISION);
        assertTrue(rain.getRainfall() > 0);
        assertEquals(0, snow.getCrickets(), PRECISION);
        assertTrue(snow.getBrook() > 0);
    }

    /**
     * Test that a mood never plays the same piece twice in a row, and that the moment gives the mood.
     */
    @Test
    void testMood()
    {
        for (final Mood mood : Mood.values())
        {
            Tune last = null;
            for (int i = 0; i < 4; i++)
            {
                final Tune next = mood.choose(last);
                assertNotSame(last, next, mood.name());
                last = next;
            }
        }
        assertEquals(Mood.WINTER, Mood.of(false, true, false));
        assertEquals(Mood.TOWN, Mood.of(true, true, false));
        assertEquals(Mood.NIGHT, Mood.of(true, true, true));
        assertEquals(Mood.GREEN, Mood.of(false, false, true));
        assertEquals(Mood.GREEN_TOWN, Mood.of(true, false, false));
    }

    /**
     * Test that a volume stays between its ends, and that a change is heard at once.
     */
    @Test
    void testVolumes()
    {
        final Volumes volumes = new Volumes();
        assertTrue(volumes.isOn(Channel.MUSIC));
        volumes.toggle(Channel.MUSIC);
        assertEquals(0, volumes.getGain(Channel.MUSIC), PRECISION);
        volumes.change(Channel.MUSIC, 1);
        assertTrue(volumes.isOn(Channel.MUSIC));
        while (volumes.canChange(Channel.MUSIC, 1))
        {
            volumes.change(Channel.MUSIC, 1);
        }
        assertEquals(1, volumes.getGain(Channel.MUSIC), PRECISION);
        volumes.change(Channel.MUSIC, -Volumes.MOST);
        assertEquals(1, volumes.getLevel(Channel.MUSIC));
        assertTrue(volumes.getGain(Channel.MUSIC) > 0);
        assertEquals(Channel.SOUNDS.getUsual(), volumes.getLevel(Channel.SOUNDS));
    }
}
