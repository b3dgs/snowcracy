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
import java.util.List;
import java.util.Locale;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.setup.Setting;
import com.b3dgs.snowcracy.setup.Unit;
import com.b3dgs.snowcracy.terrain.Exposure;

/**
 * The texts of the settings of a new game.
 */
final class SetupText
{
    /** The texts. */
    private final StringTable strings;

    /**
     * Create the texts.
     * 
     * @param strings The texts of the game.
     */
    SetupText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Get a text.
     * 
     * @param key Its key.
     * @return The text.
     */
    String get(String key)
    {
        return strings.get(key);
    }

    /**
     * Get what a setting changes.
     * 
     * @param setting The setting.
     * @return The sentence.
     */
    String getHelp(Setting setting)
    {
        return strings.get(setting.getKey() + ".help");
    }

    /**
     * Get the value of a setting.
     * 
     * @param setting The setting.
     * @return The text.
     */
    String getValue(Setting setting)
    {
        return getValue(setting.getUnit(), setting.getValue());
    }

    /**
     * Get the longest values of a setting.
     * 
     * @param setting The setting.
     * @return The texts.
     */
    List<String> getLongest(Setting setting)
    {
        final List<String> texts = new ArrayList<>();
        if (setting.getUnit() == Unit.EXPOSURE)
        {
            for (final Exposure exposure : Exposure.values())
            {
                texts.add(getValue(Unit.EXPOSURE, exposure.ordinal()));
            }
        }
        else
        {
            texts.add(getValue(setting.getUnit(), setting.getMost()));
        }
        return texts;
    }

    /**
     * Get a value.
     * 
     * @param unit What the number is.
     * @param number The number.
     * @return The text.
     */
    private String getValue(Unit unit, int number)
    {
        final String text = Integer.toString(number);
        return switch (unit)
        {
            case NUMBER -> text;
            case METERS -> strings.append(new StringBuilder(), "unit.meters", text).toString();
            case PERCENT -> strings.append(new StringBuilder(), "unit.percent", text).toString();
            case EXPOSURE -> strings.get("exposure." + Exposure.values()[number].name().toLowerCase(Locale.ENGLISH));
        };
    }
}
