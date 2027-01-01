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

import java.util.Locale;
import java.util.function.Function;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.resort.CannonType;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.season.Season;

/**
 * The texts that explain the buttons: what each one does, its key, and why it does nothing now.
 */
final class TipText
{
    /** The start of the name of each text. */
    private static final String TIP = "tip.";
    /** The name of the text of a button that goes back to the map. */
    private static final String HOME = "tip.mountain";
    /** The name of the text of a lack of money. */
    private static final String MONEY = "problem.money";
    /** The tenths of a meter a second. */
    private static final long TENTHS = 10;

    /** The texts. */
    private final StringTable strings;
    /** Gives the name of the key of a button, <code>null</code> for none. */
    private Function<Command, String> keys = command -> null;

    /**
     * Create the texts.
     * 
     * @param strings The texts.
     */
    TipText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Set the keys.
     * 
     * @param names Gives the name of the key of a button, <code>null</code> for none.
     */
    void setKeys(Function<Command, String> names)
    {
        keys = names;
    }

    /**
     * Get the name of the text of a button.
     * 
     * @param command Its command.
     * @return The name of its text.
     */
    static String getKey(Command command)
    {
        final String key;
        if (command.getPreset() != null)
        {
            key = command.getKey() + ".help";
        }
        else if (command.getLiftType() != null)
        {
            key = "tip.lift_type";
        }
        else if (command.getCannonType() != null && !command.getCannonType().isAnyWeather())
        {
            key = "tip.cannon";
        }
        else
        {
            key = TIP + command.name().toLowerCase(Locale.ENGLISH);
        }
        return key;
    }

    /**
     * Get what a button does.
     * 
     * @param command Its command.
     * @param home Whether it goes back to the map.
     * @return The text, <code>null</code> if it is not explained.
     */
    String get(Command command, boolean home)
    {
        final String key = home ? HOME : getKey(command);
        if (!strings.has(key))
        {
            return null;
        }
        final String text;
        if (command.getLiftType() != null)
        {
            text = getLift(command.getLiftType(), key);
        }
        else if (command.getCannonType() != null)
        {
            text = getCannon(command.getCannonType(), key);
        }
        else
        {
            text = strings.get(key);
        }
        return text;
    }

    /**
     * Get the line that tells the key of a button.
     * 
     * @param command The command.
     * @return The line, <code>null</code> if there is no key.
     */
    String getKeyLine(Command command)
    {
        final String name = keys.apply(command);
        return name == null ? null : format("tip.key", name);
    }

    /**
     * Get what a type of lift can do.
     * 
     * @param type The type.
     * @param key The name of its text.
     * @return The text.
     */
    private String getLift(LiftType type, String key)
    {
        final LiftType.Figures figures = type.getFigures();
        final long tenths = Math.round(figures.speed() * TENTHS);
        return format(key,
                      strings.get(type.getKey()),
                      CardText.group(figures.capacity()),
                      format("unit.cable_speed", Long.toString(tenths / TENTHS), Long.toString(tenths % TENTHS)),
                      format("unit.meters", CardText.group(Math.round(figures.maxLength()))));
    }

    /**
     * Get what a model of snow cannons can do.
     * 
     * @param type The model.
     * @param key The name of its text.
     * @return The text.
     */
    private String getCannon(CannonType type, String key)
    {
        return format(key,
                      format("season.degrees", Long.toString(Math.round(type.getFigures().start()))),
                      format("unit.speed", Long.toString(Math.round(type.getFigures().gusts()))));
    }

    /**
     * Get why a button does nothing now.
     * 
     * @param command Its command.
     * @param season The days.
     * @param selected Whether something is selected.
     * @return The text.
     */
    String getReason(Command command, Season season, boolean selected)
    {
        return strings.get(switch (command)
        {
            case REMOVE -> selected ? "status.kept" : "tip.off.nothing";
            case UNDO, PAY_LESS, PAY_MORE, BORROW, REPAY, SHUTTLES_MORE, MERGE, GROOMER_SELL, CLOSER, FARTHER -> getOff(
                                                                                                               command);
            case STAFF_BEFORE, STAFF_NEXT -> "tip.off.list";
            case SHUTTLES_LESS, VALLEY_LESS, VALLEY_MORE, HEIGHTS_LESS, HEIGHTS_MORE -> RoadText.getProblem(command,
                                                                                                           season);
            case BUY, OPEN_AREA, LINK, EVENT_ACT -> MONEY;
            case GROOMER_BUY -> season.getFleet().hasPlace() ? MONEY : "town.groomers_full";
            case MUSIC_LOWER, SOUNDS_LOWER -> "tip.off.quietest";
            case MUSIC_HIGHER, SOUNDS_HIGHER -> "tip.off.loudest";
            default -> "tip.off.built";
        });
    }

    /**
     * Get the name of the text of a button that has its own reason.
     * 
     * @param command Its command.
     * @return The name of the text.
     */
    private static String getOff(Command command)
    {
        return "tip.off." + command.name().toLowerCase(Locale.ENGLISH);
    }

    /**
     * Fill a text.
     * 
     * @param key Its name.
     * @param values The values.
     * @return The text.
     */
    private String format(String key, String... values)
    {
        return strings.append(new StringBuilder(), key, values).toString();
    }
}
