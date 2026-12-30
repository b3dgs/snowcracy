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
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.economy.LiftCosts;
import com.b3dgs.snowcracy.economy.Prices;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftDraft;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Station;

/**
 * What the card of a lift tells. Its measures and its cost come once it has a length.
 */
final class LiftText extends CardText
{
    /** The key of the name of the length. */
    private static final String LENGTH = "card.length";
    /** The key of the name of the greatest length between two stations of the type. */
    private static final String LONGEST = "card.longest";
    /** The key of the name of the rise. */
    private static final String RISE = "card.rise";
    /** The key of the name of the turn. */
    private static final String TURN = "card.turn";
    /** The key of the name of the speed. */
    private static final String SPEED = "card.speed";
    /** The key of the name of the time. */
    private static final String TIME = "card.time";
    /** The key of the name of the capacity. */
    private static final String CAPACITY = "card.capacity";
    /** The key of a time. */
    private static final String MINUTES = "unit.minutes";
    /** The parts of a meter in a speed. */
    private static final int TENTHS = 10;
    /** The seconds of a minute. */
    private static final double MINUTE = 60;

    /** The costs. */
    private LiftCosts costs;
    /** The type of the lift, <code>null</code> for no lift. */
    private LiftType type;

    /**
     * Create the text.
     * 
     * @param strings The texts.
     * @param costs The costs.
     */
    LiftText(StringTable strings, LiftCosts costs)
    {
        super(strings, LENGTH, LONGEST, RISE, TURN, SPEED, TIME, CAPACITY);
        this.costs = costs;
    }

    /**
     * Read the lift being drawn, else the one selected, else the type asked for the next one.
     * 
     * @param planning What the player is doing.
     */
    @Override
    void read(Planning planning)
    {
        clear();
        type = null;
        final LiftDraft draft = planning.getLift();
        final Lift selected = planning.getSelectedLift();
        if (draft != null && draft.length() >= 1)
        {
            read(draft.type(), draft.length(), draft.rise());
            read(draft.middle(), draft.length(), draft.getTurn());
        }
        else if (selected != null)
        {
            read(selected.type(), selected.length(), selected.rise());
            read(selected.middle(), selected.length(), planning.getEditor().getResort().getTurn(selected));
        }
        else if (planning.getTool() == Tool.LIFT && planning.getWishedType() != null)
        {
            setType(planning.getWishedType());
        }
    }

    @Override
    void setPrices(Prices prices)
    {
        costs = prices.lifts();
    }

    @Override
    List<String> getTitles()
    {
        return List.of(Arrays.stream(LiftType.values()).map(kind -> get(kind.getKey())).toArray(String[]::new));
    }

    @Override
    List<String> getWidest()
    {
        final List<String> widest = new ArrayList<>(List.of(format(METERS, FAR)));
        for (final LiftType kind : LiftType.values())
        {
            widest.add(format(MINUTES, kind.getFigures().getTime(FAR) / MINUTE));
            widest.add(getSpeed(kind));
            widest.add(group(kind.getFigures().capacity()));
            widest.add(group(costs.getBentCost(kind, FAR)));
        }
        return widest;
    }

    /**
     * Read a lift.
     * 
     * @param kind Its type.
     * @param length Its length, in meters.
     * @param rise Its rise, in meters.
     */
    private void read(LiftType kind, double length, double rise)
    {
        setType(kind);
        set(LENGTH, format(METERS, length));
        set(RISE, format(METERS, rise));
        set(TIME, format(MINUTES, Math.max(1, kind.getFigures().getTime(length) / MINUTE)));
    }

    /**
     * Read the middle of a lift, and its cost.
     * 
     * @param middle Its turn or mid station, <code>null</code> for a straight line.
     * @param length Its length, in meters.
     * @param turn How much it turns, in degrees.
     */
    private void read(Station middle, double length, double turn)
    {
        if (middle == null)
        {
            setCost(costs.getCost(type, length));
        }
        else
        {
            set(TURN, format("unit.degrees", turn));
            setCost(costs.getBentCost(type, length));
        }
    }

    /**
     * Tell about a type.
     * 
     * @param kind The type.
     */
    private void setType(LiftType kind)
    {
        type = kind;
        show(kind.getKey(), "lifts/" + kind.name().toLowerCase(Locale.ENGLISH));
        set(LONGEST, format(METERS, kind.getFigures().maxLength()));
        set(SPEED, getSpeed(kind));
        set(CAPACITY, group(kind.getFigures().capacity()));
    }

    /**
     * Get the speed of a type.
     * 
     * @param kind The type.
     * @return The text, with the decimal mark of the language.
     */
    private String getSpeed(LiftType kind)
    {
        final long tenths = Math.round(kind.getFigures().speed() * TENTHS);
        return get("unit.cable_speed").replace("{0}", Long.toString(tenths / TENTHS))
                                      .replace("{1}", Long.toString(tenths % TENTHS));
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
}
