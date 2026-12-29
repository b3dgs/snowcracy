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

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.economy.LiftCosts;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftDraft;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Station;

/**
 * What the card of a lift tells. The cost comes once the lift has a length.
 */
final class LiftText extends CardText
{
    /** The seconds of a minute. */
    private static final double MINUTE = 60;

    /** The costs. */
    private final LiftCosts costs;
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
        super(strings);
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
            setType(planning.getWishedType());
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
        setType(kind);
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
     * Tell about a type.
     * 
     * @param kind The type.
     */
    private void setType(LiftType kind)
    {
        type = kind;
        show(kind.getKey(), "lifts/" + kind.name().toLowerCase(Locale.ENGLISH));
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
     * Get the type of the lift.
     * 
     * @return The type, <code>null</code> when there is no lift to tell about.
     */
    LiftType getType()
    {
        return type;
    }
}
