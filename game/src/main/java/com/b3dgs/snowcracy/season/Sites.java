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
import com.b3dgs.snowcracy.economy.Budget;
import com.b3dgs.snowcracy.operation.Works;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.road.RoadAccess;
import com.b3dgs.snowcracy.town.TownEditor;

/**
 * All that is being built in a resort: on the mountain, in the town, in its car parks, and its link to another one.
 */
final class Sites
{
    /** The resort. */
    private final ResortEditor editor;
    /** What is built on the mountain. */
    private final Works works;
    /** The money. */
    private final Budget budget;
    /** What builds the lifts. */
    private final LiftCare lifts;
    /** The town. */
    private final TownEditor town;
    /** The car parks. */
    private final RoadAccess road;

    /**
     * Create the sites.
     * 
     * @param editor The resort.
     * @param works What is built on the mountain.
     * @param budget The money.
     * @param lifts What builds the lifts.
     * @param town The town.
     * @param road The car parks.
     */
    Sites(ResortEditor editor, Works works, Budget budget, LiftCare lifts, TownEditor town, RoadAccess road)
    {
        super();
        this.editor = editor;
        this.works = works;
        this.budget = budget;
        this.lifts = lifts;
        this.town = town;
        this.road = road;
    }

    /**
     * Work for a day on what is planned, and pay what is finished. New works start in the works season only, and those
     * that are started go on in winter.
     * 
     * @param open Whether new works can start.
     * @param link The link to another resort, <code>null</code> if there can be none.
     */
    void pass(boolean open, ResortLink link)
    {
        final long before = budget.getWorks(editor.getResort());
        lifts.build(open);
        town.pass(open);
        road.pass(open);
        if (link != null)
        {
            link.build(open);
        }
        budget.shape(before - budget.getWorks(editor.getResort()), 0);
    }

    /**
     * Tell whether something is being built, or will be tomorrow.
     * 
     * @param open Whether new works can start.
     * @param link The link to another resort, <code>null</code> if there can be none.
     * @return <code>true</code> if so.
     */
    boolean isWorking(boolean open, ResortLink link)
    {
        if (open && budget.getWorks(editor.getResort()) > 0)
        {
            return true;
        }
        final boolean linking = link != null && link.isWorking();
        return linking || works.isWorking() || town.isWorking() || road.isWorking();
    }

    /**
     * Tell whether something needs people in winter.
     * 
     * @param progress How far its works are, <code>null</code> once it is built.
     * @return <code>true</code> if it is built, or will be soon.
     */
    static boolean isTended(Progress progress)
    {
        return progress == null || progress.isStarted();
    }
}
