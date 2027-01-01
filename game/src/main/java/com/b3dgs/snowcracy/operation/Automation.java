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
package com.b3dgs.snowcracy.operation;

/**
 * What the game does by itself, as long as the player does not take it over.
 */
public enum Automation
{
    /** Lifts and runs open as soon as they can. */
    OPENING("rule.opening"),
    /** The runs too dangerous for the skiers of their level close. */
    SAFETY("rule.safety"),
    /** All the open runs are groomed. */
    GROOMING("rule.grooming"),
    /** The price of the lifts follows what is open. */
    PRICE("rule.price"),
    /** The lifts that need it are overhauled in summer. */
    OVERHAUL("rule.overhaul"),
    /** The pay of the people hired for the winter follows how many look for work. */
    HIRING("rule.hiring"),
    /** The shuttles that are needed take the visitors from the car parks to the lifts. */
    SHUTTLES("rule.shuttles"),
    /** Torches and fireworks are offered in the evenings of the holidays. */
    EVENING("rule.evening"),
    /** The time goes on when something happens. */
    EVENTS("rule.events"),
    /** Blasting the slopes when avalanches threaten. */
    BLASTING("rule.blasting");

    /** The key of its text. */
    private final String key;

    /**
     * Create an automation.
     * 
     * @param key The key of its text.
     */
    Automation(String key)
    {
        this.key = key;
    }

    /**
     * Get the key of its text.
     * 
     * @return The key in the strings files.
     */
    public String getKey()
    {
        return key;
    }
}
