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
package com.b3dgs.snowcracy.resort;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link Names}.
 */
final class NamesTest
{
    /**
     * Create the test.
     */
    NamesTest()
    {
        super();
    }

    /**
     * Test that the names of a resort are all different and that each has its text in every language.
     */
    @Test
    void testNames()
    {
        final Names names = new Names(new RandomSource(2));
        final Set<String> runs = new TreeSet<>();
        for (int i = 0; i < 30; i++)
        {
            assertTrue(runs.add(names.drawRun().key()));
        }
        final Set<String> lifts = new TreeSet<>();
        for (int i = 0; i < 14; i++)
        {
            assertTrue(lifts.add(names.drawLift().key()));
        }
        for (final String language : Strings.LANGUAGES)
        {
            final StringTable table = Strings.load(Game.createResources(), language);
            runs.forEach(key -> assertTrue(table.has(key), key));
            lifts.forEach(key -> assertTrue(table.has(key), key));
            final Text peak = names.drawPeak();
            assertTrue(table.has(peak.key()), peak.key());
            assertTrue(peak.part().isEmpty() || table.has(peak.part()), peak.part());
            assertTrue(table.has(names.drawTown().key()));
        }
    }
}
