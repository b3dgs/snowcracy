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
package com.b3dgs.snowcracy.traffic;

/**
 * The sign of a car park on the map.
 * 
 * @param x The column of the picture where it stands.
 * @param y The line of the picture.
 * @param places The visitors whose cars it takes.
 * @param used The part of the places that are taken, from 0 to 1.
 * @param lot Whether the car park is drawn under the sign.
 * @param snow Whether it is under the snow.
 * @param works The part of its works that is done, from 0 to 1, negative without any.
 */
record Sign(double x, double y, int places, double used, boolean lot, boolean snow, double works)
{
    // Values only.
}
