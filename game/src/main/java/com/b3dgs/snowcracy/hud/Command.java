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

import java.util.List;
import java.util.Locale;

import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.LiftType;

/**
 * What the player can ask with a button.
 */
public enum Command
{
    /** Places a lift. */
    LIFT("tool.lift"),
    /** Places a run. */
    RUN("tool.run"),
    /** Removes what is selected. */
    REMOVE("tool.remove"),
    /** Undoes the last change. */
    UNDO("tool.undo"),
    /** Starts on another area. */
    NEXT("tool.next"),
    /** Starts again on the same area, with the other start. */
    START("tool.developed"),
    /** Takes the level the ground suggests. */
    SUGGESTED("level.suggested"),
    /** Takes the first level. */
    GREEN(Grade.GREEN),
    /** Takes the second level. */
    BLUE(Grade.BLUE),
    /** Takes the third level. */
    RED(Grade.RED),
    /** Takes the last level. */
    BLACK(Grade.BLACK),
    /** Makes a rope tow of the lift. */
    ROPE_TOW(LiftType.ROPE_TOW),
    /** Makes a platter lift of the lift. */
    PLATTER(LiftType.PLATTER),
    /** Makes a T-bar lift of the lift. */
    T_BAR(LiftType.T_BAR),
    /** Makes a wooden chairlift for two of the lift. */
    CHAIR_2(LiftType.CHAIR_2),
    /** Makes a chairlift for three of the lift. */
    CHAIR_3(LiftType.CHAIR_3),
    /** Makes a chairlift for four of the lift. */
    CHAIR_4(LiftType.CHAIR_4),
    /** Makes a fast chairlift for four of the lift. */
    EXPRESS_4(LiftType.EXPRESS_4),
    /** Makes a fast chairlift for six of the lift. */
    EXPRESS_6(LiftType.EXPRESS_6),
    /** Makes a gondola with round cabins of the lift. */
    EGG(LiftType.EGG),
    /** Makes a gondola of the lift. */
    GONDOLA(LiftType.GONDOLA),
    /** Makes a cable car of the lift. */
    CABLE_CAR(LiftType.CABLE_CAR),
    /** Gives the lift a turn or a mid station, or takes it away. */
    MIDDLE("tool.middle"),
    /** Stops the time, or lets it run again. */
    PAUSE(""),
    /** Lets the time run at the first speed. */
    SLOW(""),
    /** Lets the time run at the second speed. */
    MEDIUM(""),
    /** Lets the time run at the last speed. */
    FAST(""),
    /** Looks closer. */
    CLOSER(""),
    /** Looks from farther. */
    FARTHER("");

    /** The buttons of the tools, from top to bottom. */
    static final List<Command> TOOLS = List.of(LIFT, RUN, REMOVE, UNDO, NEXT, START);
    /** The buttons of the levels, from left to right. */
    static final List<Command> LEVELS = List.of(SUGGESTED, GREEN, BLUE, RED, BLACK);
    /** The buttons of the types of lifts, from left to right. */
    static final List<Command> TYPES = List.of(SUGGESTED,
                                               ROPE_TOW,
                                               PLATTER,
                                               T_BAR,
                                               CHAIR_2,
                                               CHAIR_3,
                                               CHAIR_4,
                                               EXPRESS_4,
                                               EXPRESS_6,
                                               EGG,
                                               GONDOLA,
                                               CABLE_CAR,
                                               MIDDLE);
    /** The buttons of the time, from left to right: they have a sign and no text. */
    static final List<Command> SPEEDS = List.of(PAUSE, SLOW, MEDIUM, FAST);

    /** The key of its text. */
    private final String key;
    /** The level it gives, <code>null</code> for none. */
    private final Grade grade;
    /** The type of lift it gives, <code>null</code> for none. */
    private final LiftType type;

    /**
     * Create a command.
     * 
     * @param key The key of its text.
     */
    Command(String key)
    {
        this.key = key;
        grade = null;
        type = null;
    }

    /**
     * Create the command of a level.
     * 
     * @param grade The level.
     */
    Command(Grade grade)
    {
        key = grade.getKey();
        this.grade = grade;
        type = null;
    }

    /**
     * Create the command of a type of lift.
     * 
     * @param type The type.
     */
    Command(LiftType type)
    {
        key = "type." + type.name().toLowerCase(Locale.ENGLISH);
        grade = null;
        this.type = type;
    }

    /**
     * Get the key of its text.
     * 
     * @return The key, empty for a button without text.
     */
    String getKey()
    {
        return key;
    }

    /**
     * Get the level it gives.
     * 
     * @return The level, <code>null</code> for the suggested one or none.
     */
    public Grade getGrade()
    {
        return grade;
    }

    /**
     * Get the type of lift it gives.
     * 
     * @return The type, <code>null</code> for the one that suits the lift, or if it gives none.
     */
    public LiftType getLiftType()
    {
        return type;
    }

    /**
     * Tell whether it gives a level.
     * 
     * @return <code>true</code> if it does.
     */
    public boolean isLevel()
    {
        return LEVELS.contains(this);
    }

    /**
     * Get the speed of the time it gives.
     * 
     * @return The index of the speed, under 0 for none.
     */
    public int getSpeed()
    {
        return SPEEDS.indexOf(this) - 1;
    }
}
