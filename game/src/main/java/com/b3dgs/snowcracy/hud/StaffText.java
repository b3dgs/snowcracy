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

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.fleet.Fleet;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.staff.Staff;
import com.b3dgs.snowcracy.staff.Trade;

/**
 * The texts of the people hired for the winter.
 */
final class StaffText
{
    /** The texts. */
    private final StringTable strings;

    /**
     * Create the texts.
     * 
     * @param strings The texts.
     */
    StaffText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Tell who is missing in winter, or how hard it is to hire for the coming one, and when there are too few snow
     * groomers. Nothing is told when all goes well.
     * 
     * @param lines The lines, where they are added.
     * @param season The days.
     */
    void addResort(List<String> lines, Season season)
    {
        final Staff staff = season.getStaff();
        final int crew = staff.getMissing(Trade.CREW);
        final int drivers = staff.getMissing(Trade.DRIVERS);
        if (!season.isWinter())
        {
            if (staff.isScarce() && staff.getNeeded(Trade.CREW) > 0)
            {
                lines.add(format("info.staff_scarce", staff));
            }
        }
        else if (crew + drivers > 0)
        {
            lines.add(format("info.staff_missing", Integer.toString(crew), Integer.toString(drivers)));
        }
        final int closed = season.getOperation().countUnstaffed();
        if (closed > 0)
        {
            lines.add(format("info.staff_closed", Integer.toString(closed)));
        }
        addGroomers(lines, season);
    }

    /**
     * Tell how many snow groomers the runs need when there are fewer.
     * 
     * @param lines The lines, where it is added.
     * @param season The days.
     */
    private void addGroomers(List<String> lines, Season season)
    {
        final Fleet fleet = season.getOperation().getCare().getFleet();
        if (fleet.getMissing() > 0)
        {
            lines.add(format("info.groomers",
                             Integer.toString(fleet.getNeeded()),
                             Integer.toString(fleet.getCount())));
        }
    }

    /**
     * Tell who comes when the winter starts.
     * 
     * @param lines The lines, where they are added.
     * @param season The days.
     */
    void addStart(List<String> lines, Season season)
    {
        final Staff staff = season.getStaff();
        if (staff.getNeeded(Trade.CREW) > 0)
        {
            lines.add(format("notice.staff", staff));
        }
        addGroomers(lines, season);
    }

    /**
     * Tell about the people of the resort: who is missing, what their form and their mood change, and their pay.
     * 
     * @param lines The lines to add to.
     * @param season The days.
     */
    void addPeople(List<String> lines, Season season)
    {
        addResort(lines, season);
        lines.add(strings.get("hint.people"));
        addPay(lines, season);
    }

    /**
     * Tell what the pay the player offers brings.
     * 
     * @param lines The lines, where they are added.
     * @param season The days.
     */
    void addPay(List<String> lines, Season season)
    {
        if (!season.getOperation().getOrders().isAutomatic(Automation.HIRING))
        {
            final Staff staff = season.getStaff();
            lines.add(strings.get("hint.staff"));
            lines.add(format("info.staff_pay",
                             Integer.toString(staff.getNext()),
                             CardText.group(staff.getNextWages())));
            lines.add(format("info.staff_expected",
                             Integer.toString(staff.getExpected(Trade.CREW)),
                             Integer.toString(staff.getNeeded(Trade.CREW)),
                             Integer.toString(staff.getExpected(Trade.DRIVERS)),
                             Integer.toString(staff.getNeeded(Trade.DRIVERS))));
        }
    }

    /**
     * Tell who is hired, with their pay.
     * 
     * @param key The key of the text.
     * @param staff The people.
     * @return The text.
     */
    private String format(String key, Staff staff)
    {
        return format(key,
                      Integer.toString(staff.getHired(Trade.CREW) + staff.getHired(Trade.DRIVERS)),
                      Integer.toString(staff.getNeeded(Trade.CREW) + staff.getNeeded(Trade.DRIVERS)),
                      Integer.toString(staff.getPay()));
    }

    /**
     * Fill the places of a text.
     * 
     * @param key The key of the text.
     * @param values The values.
     * @return The text.
     */
    private String format(String key, String... values)
    {
        return strings.append(new StringBuilder(), key, values).toString();
    }
}
