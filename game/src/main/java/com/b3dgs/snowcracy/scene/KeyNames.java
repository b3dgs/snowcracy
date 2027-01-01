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

import java.util.Locale;
import java.util.function.Function;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.InputCodes;
import com.b3dgs.lionengine.input.InputDevice;
import com.b3dgs.snowcracy.hud.Command;

/**
 * Gives the name of the key of each button, as it is printed on the keyboard of the player.
 */
final class KeyNames implements Function<Command, String>
{
    /** The start of the name of the text of a key without a character. */
    private static final String KEY = "tip.key.";
    /** The start of the name of the keys of the digits. */
    private static final String DIGIT = "digit_";

    /** The keys. */
    private final Bindings bindings = Controls.createBindings();
    /** The keyboard, <code>null</code> for none. */
    private final InputDevice device;
    /** The texts. */
    private final StringTable strings;

    /**
     * Create the names.
     * 
     * @param device The keyboard, <code>null</code> for none.
     * @param strings The texts.
     */
    KeyNames(InputDevice device, StringTable strings)
    {
        super();
        this.device = device;
        this.strings = strings;
    }

    /**
     * Get the name of the key of a button.
     * 
     * @param command Its command.
     * @return The name of its first key, <code>null</code> if it has none.
     */
    @Override
    public String apply(Command command)
    {
        final Action action = getAction(command);
        if (action != null && bindings.contains(action))
        {
            for (final int code : bindings.getCodes(action))
            {
                if (InputCodes.isKey(code))
                {
                    return getName(code);
                }
            }
        }
        return null;
    }

    /**
     * Get the action of a button. Some buttons of a new game have the keys of the whole screen.
     * 
     * @param command Its command.
     * @return The action, <code>null</code> if it has none.
     */
    private static Action getAction(Command command)
    {
        return switch (command)
        {
            case SETUP_START -> Controls.CONFIRM;
            case SETUP_CANCEL -> Controls.CANCEL;
            case SETUP_MORE, SETUP_FEWER -> Controls.getAction(Command.NEW);
            default -> command.isButtonOnly() ? null : Controls.getAction(command);
        };
    }

    /**
     * Get the name of a key.
     * 
     * @param code The code of the key.
     * @return The text of a key that types nothing, or what the key types for this player.
     */
    private String getName(int code)
    {
        final String name = InputCodes.getShortName(code).toLowerCase(Locale.ENGLISH);
        final String text;
        if (name.startsWith(DIGIT))
        {
            // Some layouts type another sign there, but the digit is always printed on the key.
            text = name.substring(DIGIT.length());
        }
        else if (strings.has(KEY + name))
        {
            text = strings.get(KEY + name);
        }
        else
        {
            final String typed = device == null ? null : device.getKeyCharacter(code);
            text = typed == null || typed.isBlank() ? InputCodes.getLabel(code) : typed.toUpperCase(Locale.ROOT);
        }
        return text;
    }
}
