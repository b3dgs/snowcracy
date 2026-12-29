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

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.economy.LiftCosts;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftDraft;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Station;

/**
 * What the card of a lift tells: the names of its figures and their values. The last one is the cost, once the lift has
 * a length.
 */
final class LiftText
{
    /** The seconds of a minute. */
    private static final double MINUTE = 60;
    /** The key of a length. */
    private static final String METERS = "unit.meters";
    /** The digits between two spaces in a number. */
    private static final int GROUP = 3;

    /** The texts. */
    private final StringTable strings;
    /** The costs. */
    private final LiftCosts costs;
    /** The names of the figures. */
    private final List<String> names = new ArrayList<>();
    /** The values of the figures. */
    private final List<String> values = new ArrayList<>();
    /** The type of the lift, <code>null</code> for no lift. */
    private LiftType type;
    /** Whether the last figure is the cost. */
    private boolean priced;

    /**
     * Create the text.
     * 
     * @param strings The texts.
     * @param costs The costs.
     */
    LiftText(StringTable strings, LiftCosts costs)
    {
        super();
        this.strings = strings;
        this.costs = costs;
    }

    /**
     * Read the lift being drawn, else the one selected, else the type asked for the next one.
     * 
     * @param planning What the player is doing.
     */
    void read(Planning planning)
    {
        names.clear();
        values.clear();
        priced = false;
        type = null;
        final LiftDraft draft = planning.getLift();
        final Lift selected = planning.getSelectedLift();
        if (draft != null && draft.length() >= 1)
        {
            read(draft.type(), draft.length(), draft.rise(), draft.middle() == null ? 0 : draft.getTurn());
            addCost(getCost(draft.length(), draft.middle()));
        }
        else if (selected != null)
        {
            read(selected.type(), selected.length(), selected.rise(), 0);
            addCost(getCost(selected.length(), selected.middle()));
        }
        else if (planning.getTool() == Tool.LIFT && planning.getWishedType() != null)
        {
            type = planning.getWishedType();
            add("card.longest", format(METERS, type.getFigures().maxLength()));
            addCapacity();
        }
    }

    /**
     * Read a lift.
     * 
     * @param kind Its type.
     * @param length Its length, in meters.
     * @param rise Its rise, in meters.
     * @param turn How much it turns, in degrees.
     */
    private void read(LiftType kind, double length, double rise, double turn)
    {
        type = kind;
        add("card.length", format(METERS, length));
        add("card.rise", format(METERS, rise));
        if (turn >= 1 && !kind.getFamily().hasMidStation())
        {
            add("card.turn", format("unit.degrees", turn));
        }
        add("card.time", format("unit.minutes", Math.max(1, kind.getFigures().getTime(length) / MINUTE)));
        addCapacity();
    }

    /**
     * Add what the type carries.
     */
    private void addCapacity()
    {
        add("card.capacity", group(type.getFigures().capacity()));
    }

    /**
     * Add the cost.
     * 
     * @param cost The cost, in Flakes.
     */
    private void addCost(long cost)
    {
        add("card.cost", group(cost));
        priced = true;
    }

    /**
     * Get the cost of a lift.
     * 
     * @param length Its length, in meters.
     * @param middle Its turn or mid station, <code>null</code> for a straight line.
     * @return The cost, in Flakes.
     */
    private long getCost(double length, Station middle)
    {
        return middle == null ? costs.getCost(type, length) : costs.getBentCost(type, length);
    }

    /**
     * Add a figure.
     * 
     * @param key The key of its name.
     * @param value Its value.
     */
    private void add(String key, String value)
    {
        names.add(strings.get(key));
        values.add(value);
    }

    /**
     * Get a measure with its unit.
     * 
     * @param key The key of the unit.
     * @param value The measure.
     * @return The text.
     */
    private String format(String key, double value)
    {
        return strings.append(new StringBuilder(), key, group(Math.round(value))).toString();
    }

    /**
     * Write a number with a space between the thousands, as all the languages of the game can read it.
     * 
     * @param number The number, 0 or more.
     * @return The text.
     */
    static String group(long number)
    {
        final StringBuilder text = new StringBuilder(Long.toString(number));
        for (int i = text.length() - GROUP; i > 0; i -= GROUP)
        {
            text.insert(i, ' ');
        }
        return text.toString();
    }

    /**
     * Get the type of the lift.
     * 
     * @return The type, <code>null</code> when there is no lift to tell about.
     */
    LiftType getType()
    {
        return type;
    }

    /**
     * Get the name of the type.
     * 
     * @return The name.
     */
    String getTitle()
    {
        return strings.get(type.getKey());
    }

    /**
     * Get the names of the figures.
     * 
     * @return The names.
     */
    List<String> getNames()
    {
        return names;
    }

    /**
     * Get the values of the figures.
     * 
     * @return The values, in the order of their names.
     */
    List<String> getValues()
    {
        return values;
    }

    /**
     * Tell whether the last figure is the cost.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isPriced()
    {
        return priced;
    }
}
