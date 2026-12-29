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
package com.b3dgs.snowcracy.resort;

/**
 * A service shown on the map.
 * 
 * @param kind What it is.
 * @param station The index of the station it is at.
 */
public record Service(Kind kind, int station)
{
    /**
     * The kinds of services.
     */
    public enum Kind
    {
        /** A restaurant. */
        RESTAURANT("service.restaurant"),
        /** The ski patrol. */
        RESCUE("service.rescue"),
        /** A car park. */
        PARKING("service.parking"),
        /** The tourist office. */
        INFO("service.info"),
        /** A view to stop at. */
        VIEWPOINT("service.viewpoint"),
        /** The ski school. */
        SKI_SCHOOL("service.ski_school");

        /** The key of its text. */
        private final String key;

        /**
         * Create the kind.
         * 
         * @param key The key of its text.
         */
        Kind(String key)
        {
            this.key = key;
        }

        /**
         * Get the key of its text.
         * 
         * @return The key in the strings files.
         */
        public String getKey()
        {
            return key;
        }
    }
}
