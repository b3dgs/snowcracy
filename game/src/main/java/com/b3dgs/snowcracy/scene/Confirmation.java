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

import com.b3dgs.snowcracy.hud.Command;

/**
 * The command the player must ask again before it is done, forgotten after a moment.
 */
final class Confirmation
{
    /** How long it waits, in seconds. */
    static final double DURATION = 4;

    /** The command, <code>null</code> for none. */
    private Command command;
    /** When it is forgotten, in seconds since the start. */
    private double end;

    /**
     * Create without command.
     */
    Confirmation()
    {
        super();
    }

    /**
     * Wait for a command to be asked again.
     * 
     * @param asked The command.
     * @param time The time, in seconds since the start.
     */
    void ask(Command asked, double time)
    {
        command = asked;
        end = time + DURATION;
    }

    /**
     * Forget the command.
     */
    void clear()
    {
        command = null;
    }

    /**
     * Get the command to ask again.
     * 
     * @return The command, <code>null</code> for none.
     */
    Command getCommand()
    {
        return command;
    }

    /**
     * Tell whether the command waited long enough.
     * 
     * @param time The time, in seconds since the start.
     * @return <code>true</code> if there is one to forget.
     */
    boolean isOver(double time)
    {
        return command != null && time > end;
    }
}
