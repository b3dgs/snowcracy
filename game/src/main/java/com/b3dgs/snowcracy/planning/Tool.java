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

/**
 * What a click on the map does.
 */
public enum Tool
{
    /** It selects a lift, a run or snow cannons. */
    SELECT,
    /** It places a point of a lift, or plans it on its last point. */
    LIFT,
    /** It places the top, a bend or the bottom of a run. */
    RUN,
    /** It places the first or the last snow cannon along a run. */
    CANNONS,
    /** It places the snowpark on a run. */
    SNOWPARK,
    /** It places the start or a point of a cross-country ski trail, or closes its loop. */
    NORDIC,
    /** It places the ends and the turns of a blasting line. */
    BLAST
}
