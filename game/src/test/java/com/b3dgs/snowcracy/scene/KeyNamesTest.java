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
package com.b3dgs.snowcracy.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * Test {@link KeyNames}.
 */
final class KeyNamesTest
{
    /** The names without a keyboard. */
    private final KeyNames keys = new KeyNames(null, Strings.load(Game.createResources(), "fr"));

    /**
     * Create the test.
     */
    KeyNamesTest()
    {
        super();
    }

    /**
     * Test the keys that type something, those that do not, and the buttons without a key.
     */
    @Test
    void testNames()
    {
        assertEquals("L", keys.apply(Command.LIFT));
        assertEquals("1", keys.apply(Command.GREEN));
        assertEquals("Suppr", keys.apply(Command.REMOVE));
        assertEquals("Page haut", keys.apply(Command.LEFTWARD));
        assertEquals("Entrée", keys.apply(Command.SETUP_START));
        assertEquals("Échap", keys.apply(Command.SETUP_CANCEL));
        assertEquals("N", keys.apply(Command.SETUP_MORE));
        assertNull(keys.apply(Command.ROAD));
        assertNull(keys.apply(Command.HOTEL));
        assertNull(keys.apply(Command.EVENT_FOLD));
        assertNull(keys.apply(Command.STAFF_NEXT));
    }
}
