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
package com.b3dgs.snowcracy.visitors;

/**
 * Brings the visitors to the resort.
 */
@FunctionalInterface
public interface Way
{
    /**
     * Let the visitors of a day come.
     * 
     * @param day The people who want to come for the day.
     * @param arriving The people who come today to stay.
     * @param staying Those who are there already.
     * @return Those who come for the day.
     */
    int open(double day, double arriving, double staying);
}
