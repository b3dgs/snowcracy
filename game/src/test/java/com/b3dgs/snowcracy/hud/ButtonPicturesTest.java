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
package com.b3dgs.snowcracy.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.numeric.CountedPause;

/**
 * Test {@link ButtonPictures}.
 */
final class ButtonPicturesTest
{
    /**
     * Create the test.
     */
    ButtonPicturesTest()
    {
        super();
    }

    /**
     * Test that the icons of all the tools are read, with a pause for each one, and shown without reading them again.
     */
    @Test
    void testRead()
    {
        final Resources resources = Game.createResources();
        final CountedPause pause = new CountedPause();
        final ButtonPictures read = ButtonPictures.read(resources, pause.get());
        // The booklet and the ski school are not tools: their buttons are under the panel.
        assertEquals(Command.getTools(true).size() + 2, read.pictures().size());
        assertTrue(pause.getCount() >= read.pictures().size());

        final Icons icons = new Icons(resources);
        icons.add(read);
        final String key = Command.LIFT.getKey();
        assertSame(read.pictures().get(key), icons.get(key, true).picture());
    }
}
