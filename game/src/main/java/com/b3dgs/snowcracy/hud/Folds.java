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

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * The parts the player hides to see more of the mountain, of the town and of the snowpark: the same ones everywhere.
 */
public final class Folds
{
    /** The commands of the parts that are hidden. */
    private final Set<Command> hidden = EnumSet.noneOf(Command.class);

    /**
     * Create the state where all the parts are shown.
     */
    public Folds()
    {
        super();
    }

    /**
     * Tell whether a part is hidden.
     * 
     * @param command The command of its button.
     * @return <code>true</code> if it is.
     */
    public boolean isFolded(Command command)
    {
        return hidden.contains(command);
    }

    /**
     * Hide a part, or show it again.
     * 
     * @param command The command of its button.
     * @return <code>true</code> if it is the button of a part.
     */
    public boolean toggle(Command command)
    {
        final boolean part = Command.FOLDS.contains(command);
        if (part && !hidden.remove(command))
        {
            hidden.add(command);
        }
        return part;
    }

    /**
     * Write the parts.
     * 
     * @param file The file.
     */
    public void write(StateWriter file)
    {
        for (final Command command : Command.FOLDS)
        {
            file.put(getMember(command), isFolded(command));
        }
    }

    /**
     * Read the parts.
     * 
     * @param file The file.
     */
    public void read(StateReader file)
    {
        hidden.clear();
        for (final Command command : Command.FOLDS)
        {
            if (file.getBoolean(getMember(command), false))
            {
                hidden.add(command);
            }
        }
    }

    /**
     * Get the name of a part in the file.
     * 
     * @param command The command of its button.
     * @return The name.
     */
    private static String getMember(Command command)
    {
        return command.name().toLowerCase(Locale.ENGLISH);
    }
}
