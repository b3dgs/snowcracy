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
package com.b3dgs.snowcracy.planning;

import java.util.List;

import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.snowpark.ParkEditor;
import com.b3dgs.snowcracy.snowpark.ParkProblem;
import com.b3dgs.snowcracy.snowpark.ParkSite;

/**
 * Places the snowpark on a run.
 */
public final class ParkTool
{
    /** The snowpark, <code>null</code> for a map without any. */
    private ParkEditor park;
    /** Where it would be, <code>null</code> away from the runs. */
    private ParkSite site;
    /** Why it cannot be there. */
    private ParkProblem problem = ParkProblem.NONE;
    /** Whether the pointer is on the sign of the snowpark. */
    private boolean onSign;

    /**
     * Create the tool.
     */
    ParkTool()
    {
        super();
    }

    /**
     * Follow the pointer.
     * 
     * @param picker Finds the runs.
     * @param resort The resort.
     * @param x The column of the pointer, in pixels of the picture.
     * @param y Its line, in pixels of the picture.
     * @return Where the park would be, <code>null</code> away from the runs.
     */
    GroundPoint aim(Picker picker, Resort resort, double x, double y)
    {
        final RunPlace place = park == null ? null : picker.findRunPlace(x, y);
        site = place == null ? null : ParkSite.find(resort, place.getPoint());
        problem = place == null ? ParkProblem.NONE : park.check(site);
        return site == null ? null : site.getPlace();
    }

    /**
     * Follow the pointer without any tool.
     * 
     * @param picker Tells what is near.
     * @param x The column of the pointer, in pixels of the picture.
     * @param y Its line, in pixels of the picture.
     */
    void look(Picker picker, double x, double y)
    {
        final GroundPoint sign = park == null ? null : park.getSign();
        onSign = sign != null && picker.isNear(sign, x, y);
    }

    /**
     * Place the snowpark, if the pointer is on a run where it can be.
     * 
     * @return <code>true</code> if it was placed.
     */
    boolean click()
    {
        return site != null && park.place(site);
    }

    /**
     * Forget the pointer.
     */
    void leave()
    {
        site = null;
        problem = ParkProblem.NONE;
        onSign = false;
    }

    /**
     * Set the snowpark of the resort.
     * 
     * @param editor The snowpark.
     */
    public void setPark(ParkEditor editor)
    {
        park = editor;
    }

    /**
     * Get the snowpark of the resort.
     * 
     * @return The snowpark, <code>null</code> for a map without any.
     */
    public ParkEditor getPark()
    {
        return park;
    }

    /**
     * Tell whether the pointer is on the sign of the snowpark.
     * 
     * @return <code>true</code> if it is, without any tool.
     */
    public boolean isOnSign()
    {
        return onSign;
    }

    /**
     * Get where the park would be.
     * 
     * @return The place, <code>null</code> away from the runs.
     */
    public ParkSite getSite()
    {
        return site;
    }

    /**
     * Get why the park cannot be there.
     * 
     * @return The problem.
     */
    public ParkProblem getProblem()
    {
        return problem;
    }

    /**
     * Get where the snowpark is.
     * 
     * @return Its place, <code>null</code> if there is none.
     */
    GroundPoint getPlace()
    {
        final ParkSite placed = getPlaced();
        return placed == null ? null : placed.getPlace();
    }

    /**
     * Get the line of the snowpark.
     * 
     * @return Its points, none if it is not placed.
     */
    List<GroundPoint> getPlacedLine()
    {
        return getLine(getPlaced());
    }

    /**
     * Get the line of the snowpark under the pointer.
     * 
     * @return Its points, none if there is none.
     */
    List<GroundPoint> getDraftLine()
    {
        return getLine(getSite());
    }

    /**
     * Tell whether the snowpark cannot be where the pointer is.
     * 
     * @return <code>true</code> if something is wrong.
     */
    boolean isRefused()
    {
        return getProblem() != ParkProblem.NONE;
    }

    /**
     * Get the site of the snowpark.
     * 
     * @return The site, <code>null</code> if it is not placed.
     */
    private ParkSite getPlaced()
    {
        final ParkEditor editor = getPark();
        return editor == null ? null : editor.getSite();
    }

    /**
     * Get the line of a site.
     * 
     * @param site The site, <code>null</code> for none.
     * @return Its points.
     */
    private static List<GroundPoint> getLine(ParkSite site)
    {
        return site == null ? List.of() : site.getLine();
    }
}
