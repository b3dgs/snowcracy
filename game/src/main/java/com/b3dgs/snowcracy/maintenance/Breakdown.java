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
package com.b3dgs.snowcracy.maintenance;

import com.b3dgs.snowcracy.resort.Lift;

/**
 * A lift that breaks down.
 * 
 * @param lift The lift.
 * @param days The days it stays closed, the first one included.
 * @param serious <code>true</code> if the repair is a long one.
 */
public record Breakdown(Lift lift, int days, boolean serious)
{
    // Values only.
}
