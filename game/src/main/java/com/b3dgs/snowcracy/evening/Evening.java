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
package com.b3dgs.snowcracy.evening;

import java.util.List;
import java.util.function.ToDoubleFunction;

import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.visitors.Leg;

/**
 * The evening of the current day in a resort. It is found again from the day, so it is not saved.
 */
public final class Evening
{
    /** What it follows. */
    private final EveningRules rules;
    /** What is planned. */
    private Outlook outlook = Outlook.NONE;
    /** The way of the torches, <code>null</code> without any. */
    private Descent descent;
    /** The first act seen from where the player is, <code>null</code> while nobody looks. */
    private Act first;
    /** What goes on and can be seen, <code>null</code> for nothing. */
    private Act act;
    /** What is open, from which the way was found. */
    private List<Leg> known = List.of();

    /**
     * Create the evenings of a resort.
     * 
     * @param rules What they follow.
     */
    public Evening(EveningRules rules)
    {
        super();
        this.rules = rules;
    }

    /**
     * Plan the evening of a day.
     * 
     * @param wanted Whether it is one of the evenings, and the resort wants and can pay it.
     * @param legs The lifts and the parts of runs that are open.
     * @param town Where the town is.
     * @param gusts Gives the strongest gusts of the day at a place, in kilometers per hour.
     */
    public void plan(boolean wanted, List<Leg> legs, GroundPoint town, ToDoubleFunction<GroundPoint> gusts)
    {
        if (!wanted)
        {
            outlook = Outlook.NONE;
            return;
        }
        if (descent == null || !known.equals(legs))
        {
            known = List.copyOf(legs);
            descent = Descent.find(legs, town);
        }
        if (descent == null)
        {
            outlook = Outlook.NONE;
        }
        else
        {
            outlook = gusts.applyAsDouble(descent.getTop()) > rules.gusts() ? Outlook.WIND : Outlook.PLANNED;
        }
    }

    /**
     * Get what it follows.
     * 
     * @return The rules.
     */
    public EveningRules getRules()
    {
        return rules;
    }

    /**
     * Get what is planned.
     * 
     * @return What the evening will be.
     */
    public Outlook getOutlook()
    {
        return outlook;
    }

    /**
     * Get the way of the torches.
     * 
     * @return The way, <code>null</code> when nothing is planned.
     */
    public Descent getDescent()
    {
        return outlook == Outlook.PLANNED ? descent : null;
    }

    /**
     * Get what it costs.
     * 
     * @return The price, in Flakes, 0 when nothing is planned.
     */
    public long getCost()
    {
        return outlook == Outlook.PLANNED ? Math.round(rules.price()) : 0;
    }

    /**
     * Get how much it pleases those who stay.
     * 
     * @return The part of what their day lacked that they get back, 0 when nothing is planned.
     */
    public double getPleasure()
    {
        return outlook == Outlook.PLANNED ? rules.pleasure() : 0;
    }

    /**
     * Look at the resort: the time slows down for its evenings.
     * 
     * @param from The first act seen from where the player is, <code>null</code> for none.
     */
    public void watch(Act from)
    {
        first = from;
    }

    /**
     * Get the first act seen from where the player is.
     * 
     * @return The act, <code>null</code> for none.
     */
    public Act getFirst()
    {
        return first;
    }

    /**
     * Follow the time, when it passes slowly enough to see the evening.
     * 
     * @param days The days of the game since the first one, with what is passed of this one.
     * @return <code>true</code> if another act starts, or if one ends.
     */
    public boolean follow(double days)
    {
        final Act before = act;
        act = getAct(days);
        return act != before;
    }

    /**
     * Show nothing of it, when the days fly by.
     * 
     * @return <code>true</code> if an act was seen.
     */
    public boolean hide()
    {
        final boolean seen = act != null;
        act = null;
        return seen;
    }

    /**
     * Get what goes on and can be seen: nothing when the days fly by.
     * 
     * @return The act, <code>null</code> for none.
     */
    public Act getAct()
    {
        return act;
    }

    /**
     * Get what goes on at a time.
     * 
     * @param days The days of the game since the first one, with what is passed of this one.
     * @return The act, <code>null</code> for none.
     */
    Act getAct(double days)
    {
        return outlook == Outlook.PLANNED ? rules.getAct(getHour(days)) : null;
    }

    /**
     * Tell whether the torches are still to come.
     * 
     * @param days The days of the game since the first one, with what is passed of this one.
     * @return <code>true</code> before the descent of an evening that is planned.
     */
    public boolean isAhead(double days)
    {
        return outlook == Outlook.PLANNED && getHour(days) < rules.descent();
    }

    /**
     * Get how far an act is.
     * 
     * @param act The act.
     * @param days The days of the game since the first one, with what is passed of this one.
     * @return From 0 to 1, out of them before and after it.
     */
    public double getShare(Act act, double days)
    {
        return rules.getShare(act, getHour(days));
    }

    /**
     * Get the hour of a day of the game.
     * 
     * @param days The days of the game since the first one, with what is passed of this one.
     * @return The hour since the midnight before its morning.
     */
    private static double getHour(double days)
    {
        return (DayHours.getTime(days) - Math.floor(days)) * DayHours.HOURS;
    }
}
