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

import com.b3dgs.snowcracy.economy.TownAccount;
import com.b3dgs.snowcracy.fleet.Fleet;
import com.b3dgs.snowcracy.road.RoadAccess;
import com.b3dgs.snowcracy.snowpark.ParkEditor;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.visitors.TownDay;
import com.b3dgs.snowcracy.visitors.Visitors;

/**
 * What the budget needs to know about the town.
 * 
 * @param town The town.
 * @param road The car parks away from it.
 * @param park The snowpark.
 * @param visitors The visitors.
 * @param fleet The snow groomers.
 */
record TownBooks(TownEditor town, RoadAccess road, ParkEditor park, Visitors visitors, Fleet fleet)
                implements TownAccount
{
    @Override
    public long getPlanned()
    {
        return town.getPlanned() + road.getPlanned() + park.getPlanned();
    }

    @Override
    public long getValue()
    {
        return town.getValue() + road.getValue() + park.getValue() + fleet.getValue();
    }

    @Override
    public double getRent()
    {
        return town.getAmenities().getRent();
    }

    @Override
    public double getServices()
    {
        final TownDay day = visitors.getTown();
        return day == null ? 1 : day.getMark();
    }
}
