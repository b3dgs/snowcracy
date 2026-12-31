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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.b3dgs.lionengine.graphics.PixelBuffer;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.numeric.Pause;

/**
 * The icons shown with the first map, read on a loading worker: together they are too long for one frame of a page.
 * 
 * @param pictures The pictures, by key of the text of their button.
 */
public record ButtonPictures(Map<String, PixelBuffer> pictures)
{
    /**
     * Read the icons of the tools.
     * 
     * @param resources The game resources.
     * @param pause The pauses between them.
     * @return The pictures.
     */
    public static ButtonPictures read(Resources resources, Pause pause)
    {
        final Map<String, PixelBuffer> pictures = new HashMap<>();
        final List<Command> commands = new ArrayList<>(Command.getTools(true));
        // On the screen since the first lift.
        commands.add(Command.STAMPS);
        commands.add(Command.SCHOOL);
        for (final Command command : commands)
        {
            pictures.put(command.getKey(), CardPictures.read(resources, Icons.getFile(command.getKey()), pause));
        }
        return new ButtonPictures(pictures);
    }
}
