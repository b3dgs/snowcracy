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
import com.b3dgs.snowcracy.difficulty.Preset;
import com.b3dgs.snowcracy.setup.Setting;
import com.b3dgs.snowcracy.setup.Unit;
import com.b3dgs.snowcracy.terrain.Area;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.MapSettings;

/**
 * The texts of the settings of a new game.
 */
final class SetupText
{
    /** The end of the key of a sentence. */
    private static final String HELP = ".help";
    /** The end of the key of a setting that means something else on a mountain made by hand. */
    private static final String MADE = ".made";
    /** All of something, in percents. */
    private static final int PERCENT = 100;

    /** The texts. */
    private final StringTable strings;
    /** The mountain chosen. */
    private Area area = Area.RANDOM;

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
     * Take the mountain chosen: its number does not mean the same on each one.
     * 
     * @param mountain The mountain.
     */
    void setArea(Area mountain)
    {
        area = mountain;
    }

    /**
     * Get the name of a setting.
     * 
     * @param setting The setting.
     * @return The name.
     */
    String getName(Setting setting)
    {
        return strings.get(getKey(setting, area));
    }

    /**
     * Get the names of a setting, on a random mountain and on one made by hand.
     * 
     * @param setting The setting.
     * @return The names.
     */
    List<String> getNames(Setting setting)
    {
        return List.of(strings.get(setting.getKey()), strings.get(getKey(setting, null)));
    }

    /**
     * Get what a setting changes.
     * 
     * @param setting The setting.
     * @return The sentence.
     */
    String getHelp(Setting setting)
    {
        return strings.get(getKey(setting, area) + HELP);
    }

    /**
     * Get what a mountain is like.
     * 
     * @param mountain The mountain.
     * @return The sentence.
     */
    String getHelp(Area mountain)
    {
        return strings.get(mountain.getKey() + HELP);
    }

    /**
     * Get what the mountains are like.
     * 
     * @return The sentences.
     */
    List<String> getAreaHelps()
    {
        final List<String> helps = new ArrayList<>();
        for (final Area mountain : Area.values())
        {
            helps.add(getHelp(mountain));
        }
        return helps;
    }

    /**
     * Get the key of a setting.
     * 
     * @param setting The setting.
     * @param mountain The mountain, <code>null</code> for any one made by hand.
     * @return The key.
     */
    private static String getKey(Setting setting, Area mountain)
    {
        final String key = setting.getKey();
        return setting.getUnit() == Unit.NUMBER && mountain != Area.RANDOM ? key + MADE : key;
    }

    /**
     * Get what a preset is.
     * 
     * @param preset The preset, <code>null</code> for the values of the player.
     * @return The sentence.
     */
    String getHelp(Preset preset)
    {
        return strings.get((preset == null ? "setup.custom" : preset.getKey()) + HELP);
    }

    /**
     * Get what the presets are.
     * 
     * @return The sentences, the one for the values of the player too.
     */
    List<String> getPresetHelps()
    {
        final List<String> helps = new ArrayList<>(List.of(getHelp((Preset) null)));
        for (final Preset preset : Preset.values())
        {
            helps.add(getHelp(preset));
        }
        return helps;
    }

    /**
     * Get a mountain in a few words.
     * 
     * @param mountain The mountain.
     * @return The sentence.
     */
    String getMountain(MapSettings mountain)
    {
        return strings.append(new StringBuilder(),
                              "setup.summary",
                              getValue(Unit.METERS, (int) Math.round(mountain.maxHeight())),
                              getValue(Unit.PERCENT, (int) Math.round(mountain.maxSlope())),
                              getValue(Unit.PERCENT, (int) Math.round(mountain.trees() * PERCENT)),
                              getValue(Unit.EXPOSURE, mountain.exposure().ordinal()))
                      .toString();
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
