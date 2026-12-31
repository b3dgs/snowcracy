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
package com.b3dgs.snowcracy.events;

import java.util.Locale;

/**
 * What can happen in a winter.
 */
public enum EventType
{
    /** Rocks on the road of the valley. */
    ROCKFALL(false),
    /** Unstable snow over the steep runs. */
    AVALANCHE(false),
    /** No electricity for the lifts. */
    POWER_CUT(false),
    /** The staff stops working. */
    STRIKE(false),
    /** Many people are ill. */
    FLU(false),
    /** The electricity costs more. */
    ENERGY(false),
    /** A video of the resort is seen everywhere. */
    VIDEO(false),
    /** The region helps a resort short of money. */
    GRANT(false),
    /** A travel magazine wants to visit the resort. */
    PRESS(true),
    /** A ski race looks for a steep run. */
    RACE(true),
    /** A film team wants to work on the runs. */
    FILM(true),
    /** An open-air concert looks for a place. */
    CONCERT(true),
    /** School classes look for a week on the snow. */
    CLASSES(true);

    /** Whether nothing happens unless the player accepts. */
    private final boolean offer;

    /**
     * Create the type.
     * 
     * @param offer Whether nothing happens unless the player accepts.
     */
    EventType(boolean offer)
    {
        this.offer = offer;
    }

    /**
     * Tell whether it is only proposed.
     * 
     * @return <code>true</code> if nothing happens unless the player accepts.
     */
    public boolean isOffer()
    {
        return offer;
    }

    /**
     * Tell whether it is good news, which asks nothing.
     * 
     * @return <code>false</code> for a trouble or a proposal.
     */
    public boolean isGood()
    {
        return this == VIDEO || this == GRANT;
    }

    /**
     * Get its name in the files.
     * 
     * @return The name, in lower case.
     */
    String getMember()
    {
        return name().toLowerCase(Locale.ENGLISH);
    }

    /**
     * Get the key of its title.
     * 
     * @return The key, before which those of its other texts start.
     */
    public String getKey()
    {
        return "event." + getMember();
    }

    /**
     * Get the name of its picture.
     * 
     * @return The name, without folder nor extension.
     */
    public String getPicture()
    {
        return getMember().replace('_', '-');
    }
}
