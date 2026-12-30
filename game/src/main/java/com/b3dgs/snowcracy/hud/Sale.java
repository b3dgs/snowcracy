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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.overlay.Words;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;

/**
 * A resort the player can buy.
 * 
 * @param resort The resort.
 * @param price Its price, in Flakes.
 * @param free The money that is not set aside for what is planned, in Flakes.
 */
public record Sale(Resort resort, long price, long free)
{
    /** The meters of a kilometer. */
    private static final double KILOMETER = 1000;

    /**
     * Tell whether the player has enough money.
     * 
     * @return <code>true</code> if the resort can be bought now.
     */
    public boolean isPayable()
    {
        return price <= free;
    }

    /**
     * Get the lines of the panel.
     * 
     * @param strings The text in the language of the player.
     * @return What is for sale, its price and what is missing.
     */
    List<String> getLines(StringTable strings)
    {
        double length = 0;
        for (final Run run : resort.runs())
        {
            length += run.profile().length() / KILOMETER;
        }
        final List<String> lines = new ArrayList<>();
        lines.add(format(strings, "sale.title", new Words(strings).get(resort.name())));
        lines.add(format(strings,
                         "sale.content",
                         Integer.toString(resort.lifts().size()),
                         Long.toString(Math.round(length))));
        lines.add(format(strings, "sale.price", CardText.group(price)));
        lines.add(format(strings, "sale.money", CardText.group(Math.max(0, free))));
        if (!isPayable())
        {
            lines.add(format(strings, "sale.missing", CardText.group(price - Math.max(0, free))));
        }
        return lines;
    }

    /**
     * Fill a text.
     * 
     * @param strings The text in the language of the player.
     * @param key The name of the text.
     * @param value What it tells.
     * @return The line.
     */
    private static String format(StringTable strings, String key, String... value)
    {
        return strings.append(new StringBuilder(), key, value).toString();
    }
}
