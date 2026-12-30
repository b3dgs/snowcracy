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
import com.b3dgs.snowcracy.economy.Prices;
import com.b3dgs.snowcracy.maintenance.Maintenance;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;

/**
 * What the panel tells about the wear, the breakdowns and the overhauls of the lifts.
 */
final class MaintenanceText
{
    /** The most broken lifts that are named. */
    private static final int NAMED = 3;

    /** The texts. */
    private final StringTable strings;

    /**
     * Create the text.
     * 
     * @param strings The texts.
     */
    MaintenanceText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Tell when a broken lift runs again.
     * 
     * @param days The days of repair left, the current one included.
     * @return The line.
     */
    String getRepair(int days)
    {
        return days > 1 ? format("status.broken_days", Integer.toString(days)) : strings.get(Status.BROKEN.getKey());
    }

    /**
     * Tell how long a lift can run before its overhaul.
     * 
     * @param lines The lines, completed.
     * @param season The days.
     * @param resort The resort.
     * @param lift The lift.
     */
    void addLift(List<String> lines, Season season, Resort resort, Lift lift)
    {
        final Operation operation = season.getOperation();
        final long left = Math.round(operation.getMaintenance().getDaysLeft(resort, lift));
        lines.add(left < 0 ? format("info.overhaul_late", CardText.group(-left))
                           : format("info.overhaul_left", CardText.group(left)));
        final Prices prices = season.getBudget().getPrices();
        lines.add(format(operation.isOverhauled(resort, lift) ? "info.overhaul_planned" : "info.overhaul_cost",
                         CardText.group(prices.getOverhaulCost(lift))));
    }

    /**
     * Tell which lifts are broken, and what is overhauled with the next works.
     * 
     * @param lines The lines, completed.
     * @param season The days.
     * @param resort The resort.
     */
    void addResort(List<String> lines, Season season, Resort resort)
    {
        addBroken(lines, season.getOperation().getMaintenance(), resort);
        final Operation operation = season.getOperation();
        int overhauls = 0;
        int forgotten = 0;
        long cost = 0;
        for (final Lift lift : resort.lifts())
        {
            if (operation.isOverhauled(resort, lift))
            {
                overhauls++;
                cost += season.getBudget().getPrices().getOverhaulCost(lift);
            }
            else if (operation.getMaintenance().isDue(resort, lift))
            {
                forgotten++;
            }
        }
        if (overhauls > 0)
        {
            lines.add(format("info.overhauls", Integer.toString(overhauls), CardText.group(cost)));
        }
        if (forgotten > 0)
        {
            lines.add(format("info.overhauls_due", Integer.toString(forgotten)));
        }
    }

    /**
     * Tell which lifts are broken.
     * 
     * @param lines The lines, completed.
     * @param maintenance The state of the lifts.
     * @param resort The resort.
     */
    private void addBroken(List<String> lines, Maintenance maintenance, Resort resort)
    {
        int broken = 0;
        for (final Lift lift : resort.lifts())
        {
            final int days = maintenance.getRepair(resort, lift);
            if (days > 0)
            {
                broken++;
                if (broken <= NAMED)
                {
                    lines.add(format("info.broken", strings.get(lift.name().key()), Integer.toString(days)));
                }
            }
        }
        if (broken > NAMED)
        {
            lines.add(format("info.broken_more", Integer.toString(broken - NAMED)));
        }
    }

    /**
     * Fill a text.
     * 
     * @param key The key of the text.
     * @param values The values of its placeholders.
     * @return The text.
     */
    private String format(String key, String... values)
    {
        return strings.append(new StringBuilder(), key, values).toString();
    }
}
