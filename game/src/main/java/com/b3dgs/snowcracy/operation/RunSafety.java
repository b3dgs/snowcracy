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
package com.b3dgs.snowcracy.operation;

import com.b3dgs.snowcracy.avalanche.DangerLevel;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.weather.SnowDay;
import com.b3dgs.snowcracy.weather.SnowQuality;

/**
 * Tells when a run is too dangerous for the skiers of the level the player gives it: on ice, each level holds on up to
 * a slope of its own. On a run that is not groomed, the ruts that froze in the night are as bad as ice.
 */
final class RunSafety
{
    /**
     * Tell whether avalanches close a ski route, which nobody secures.
     * 
     * @param rules The limits.
     * @param run The run.
     * @param danger The danger of the day.
     * @return <code>true</code> if they do, always <code>false</code> for a groomed run.
     */
    static boolean isThreatened(OperationRules rules, Run run, DangerLevel danger)
    {
        return run.grade().isRoute() && danger.isAtLeast(rules.getLimit(run.profile()));
    }

    /**
     * Tell whether a run is too dangerous today.
     * 
     * @param rules The limits.
     * @param run The run.
     * @param slope The ground under it.
     * @param snow The snow, hour by hour, <code>null</code> if it is not known.
     * @param rutted Whether nobody flattens a run that should be groomed.
     * @return <code>true</code> if it is icy for too much of the day, and too steep for it.
     */
    static boolean isDangerous(OperationRules rules, Run run, Slope slope, SnowDay snow, boolean rutted)
    {
        return snow != null
               && run.profile().steepestSlope() > rules.getIcySlope(run.grade())
               && getIce(slope, snow, rutted) >= rules.icyShare();
    }

    /**
     * Get how long a run is icy.
     * 
     * @param slope The ground under it.
     * @param snow The snow, hour by hour.
     * @param rutted Whether the frozen ruts count as ice.
     * @return The share of the hours the lifts run, from 0 to 1.
     */
    private static double getIce(Slope slope, SnowDay snow, boolean rutted)
    {
        int icy = 0;
        for (int hour = SnowDay.FIRST; hour < snow.getClosing(); hour++)
        {
            final SnowQuality quality = slope.getQuality(snow, hour);
            icy += quality == SnowQuality.ICY || rutted && quality == SnowQuality.HARD ? 1 : 0;
        }
        return (double) icy / (snow.getClosing() - SnowDay.FIRST);
    }

    /**
     * Private constructor.
     */
    private RunSafety()
    {
        throw new UnsupportedOperationException();
    }
}
