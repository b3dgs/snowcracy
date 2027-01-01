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
package com.b3dgs.snowcracy.season;

import com.b3dgs.snowcracy.construction.Progress;
import com.b3dgs.snowcracy.economy.LinkAccount;
import com.b3dgs.snowcracy.economy.Prices;
import com.b3dgs.snowcracy.link.Border;
import com.b3dgs.snowcracy.link.LinkFinder;
import com.b3dgs.snowcracy.link.LinkPlan;
import com.b3dgs.snowcracy.operation.WorkRules;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Text;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * The cable car that links a neighbor to the first resort: the player asks for it, its works last some days of the
 * works season, and it runs on the days skiers can reach it on both sides and come back.
 */
public final class ResortLink implements LinkAccount
{
    /** Saved cable car. */
    private static final String PLAN_KEY = "plan";
    /** Saved works. */
    private static final String BUILT_KEY = "built";
    /** Saved days of works. */
    private static final String DAYS_KEY = "days";

    /** The first resort. */
    private final ResortDays first;
    /** The neighbor. */
    private final ResortDays other;
    /** What finds where it can stand. */
    private final LinkFinder finder;
    /** The first resort when the offer was made, <code>null</code> before. */
    private Resort seenFirst;
    /** The neighbor when the offer was made. */
    private Resort seenOther;
    /** Where it could stand, <code>null</code> if it cannot. */
    private LinkPlan offer;
    /** Where it stands, <code>null</code> if there is none. */
    private LinkPlan plan;
    /** Whether it is built. */
    private boolean built;
    /** The days of works done. */
    private int done;
    /** What it does today. */
    private LinkStatus status = LinkStatus.NONE;

    /**
     * Create the link: there is none yet.
     * 
     * @param first The first resort.
     * @param other The neighbor.
     */
    ResortLink(ResortDays first, ResortDays other)
    {
        super();
        this.first = first;
        this.other = other;
        finder = new LinkFinder(new Border(first.getTerrain(), other.getTerrain()));
    }

    /**
     * Get the name of the first resort.
     * 
     * @return The name.
     */
    public Text getHome()
    {
        return first.getResort().name();
    }

    /**
     * Get where the cable car stands.
     * 
     * @return Its place, <code>null</code> if none is planned nor built.
     */
    public LinkPlan getPlan()
    {
        return plan;
    }

    /**
     * Get where the cable car can stand, between the resorts as they are planned now.
     * 
     * @return The place, <code>null</code> if there is none.
     */
    public LinkPlan getOffer()
    {
        final Resort near = first.getResort();
        final Resort far = other.getResort();
        if (seenFirst != near || seenOther != far)
        {
            seenFirst = near;
            seenOther = far;
            offer = finder.find(near, far);
        }
        return offer;
    }

    /**
     * Get what the cable car costs.
     * 
     * @param cable The cable car.
     * @return The price, in Flakes.
     */
    public long getPrice(LinkPlan cable)
    {
        final Prices prices = other.getBudget().getPrices();
        final long price;
        if (cable.isPath())
        {
            price = prices.getPathCost();
        }
        else if (cable.isBent())
        {
            price = prices.getRidgeCost(cable.type(), cable.getLength());
        }
        else
        {
            price = prices.getCableCost(cable.type(), cable.getLength());
        }
        return price;
    }

    /**
     * Get what the cable car does today.
     * 
     * @return Its status.
     */
    public LinkStatus getStatus()
    {
        return status;
    }

    /**
     * Tell whether the cable car can be asked, or given up.
     * 
     * @return <code>true</code> if it can.
     */
    public boolean isPossible()
    {
        return isPlanned() || isAskable() && getPrice(offer) <= other.getFree();
    }

    /**
     * Tell whether the cable car waits for the works.
     * 
     * @return <code>true</code> if it does: it can be given up.
     */
    public boolean isPlanned()
    {
        return status == LinkStatus.PLANNED;
    }

    /**
     * Tell whether there is something to ask.
     * 
     * @return <code>true</code> if the cable car can be asked, with enough money, or given up.
     */
    public boolean isOffered()
    {
        return isPlanned() || isAskable();
    }

    /**
     * Tell whether the player may ask for a cable car, with enough money.
     * 
     * @return <code>true</code> if there is none and it has a place.
     */
    public boolean isAskable()
    {
        return (status == LinkStatus.NONE || status == LinkStatus.CUT) && getOffer() != null;
    }

    /**
     * Ask for the cable car, or give it up before it is built.
     */
    public void toggle()
    {
        if (isPossible())
        {
            plan = isPlanned() ? null : getOffer();
            built = false;
            done = 0;
            other.refresh();
        }
    }

    /**
     * Work for a day on the cable car that is planned.
     * 
     * @param open Whether new works can start.
     */
    void build(boolean open)
    {
        if (plan != null && !built && (open || done > 0))
        {
            done++;
            built = done >= getDays();
        }
    }

    /**
     * Get how long the works last.
     * 
     * @return The days.
     */
    private int getDays()
    {
        final WorkRules rules = other.getOperation().getWorks().getRules();
        return plan.isPath() ? rules.path() : rules.getDays(plan.type(), plan.getLength());
    }

    /**
     * Tell whether the works are in progress.
     * 
     * @return <code>true</code> if they are.
     */
    boolean isWorking()
    {
        return plan != null && !built && done > 0;
    }

    /**
     * Get how far the works are.
     * 
     * @return The progress, <code>null</code> if nothing is planned.
     */
    public Progress getProgress()
    {
        return plan == null || built ? null : new Progress(done, getDays());
    }

    /**
     * Follow what the resorts are today, once both know what is open.
     */
    void update()
    {
        if (plan != null && !built && !isThere())
        {
            // A station it needs is not planned any more.
            plan = null;
            done = 0;
        }
        if (plan == null)
        {
            status = LinkStatus.NONE;
        }
        else if (built)
        {
            status = isThere() ? other.getLinkStatus(plan) : LinkStatus.CUT;
            if (status == LinkStatus.OPEN && !isReached())
            {
                status = LinkStatus.UNREACHED;
            }
        }
        else
        {
            status = LinkStatus.PLANNED;
        }
    }

    /**
     * Write the cable car for a saved game.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        if (plan != null)
        {
            file.putPart(PLAN_KEY, plan::write);
            file.put(BUILT_KEY, built);
            file.put(DAYS_KEY, done);
        }
    }

    /**
     * Read the cable car.
     * 
     * @param file The saved game.
     */
    void read(StateReader file)
    {
        plan = file.has(PLAN_KEY) ? LinkPlan.read(file.getPart(PLAN_KEY)) : null;
        built = file.getBoolean(BUILT_KEY, false);
        done = file.getInt(DAYS_KEY, 0);
    }

    @Override
    public long getPlanned()
    {
        return plan == null || built ? 0 : getPrice(plan);
    }

    @Override
    public long getValue()
    {
        return built ? getPrice(plan) : 0;
    }

    @Override
    public boolean isRunning()
    {
        return status == LinkStatus.OPEN;
    }

    /**
     * Tell whether both stations are still there.
     * 
     * @return <code>true</code> if they are.
     */
    private boolean isThere()
    {
        return first.getResort().hasStation(plan.getStart()) && other.getResort().hasStation(plan.end());
    }

    /**
     * Tell whether skiers can go to the cable car and come back, on both sides.
     * 
     * @return <code>true</code> if they can.
     */
    private boolean isReached()
    {
        return first.getVisitors().isReturn(plan.getStart()) && other.getVisitors().isReturn(plan.end());
    }
}
