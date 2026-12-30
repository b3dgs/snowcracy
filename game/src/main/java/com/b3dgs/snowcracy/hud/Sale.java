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
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.economy.MergerRules;
import com.b3dgs.snowcracy.overlay.Words;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;

/**
 * A resort the player can buy, or merge with.
 * 
 * @param resort The resort.
 * @param price Its price, in Flakes.
 * @param free The money that is not set aside for what is planned, in Flakes.
 * @param reputation The reputation of the resort of the player, from 0 to 100.
 * @param merger What it asks to merge.
 */
public record Sale(Resort resort, long price, long free, long reputation, MergerRules merger)
{
    /** The meters of a kilometer. */
    private static final double KILOMETER = 1000;
    /** The parts of a whole told to the player. */
    private static final double PERCENT = 100;

    /**
     * Tell whether nobody built lifts there.
     * 
     * @return <code>true</code> for a free mountain.
     */
    public boolean isFree()
    {
        return resort.lifts().isEmpty();
    }

    /**
     * Get how the player can take the resort, now or later.
     * 
     * @return {@link Command#OPEN_AREA} for a free mountain, {@link Command#BUY} and {@link Command#MERGE} else.
     */
    public Set<Command> getWays()
    {
        return isFree() ? EnumSet.of(Command.OPEN_AREA) : EnumSet.of(Command.BUY, Command.MERGE);
    }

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
     * Tell whether the resort of the player is known well enough.
     * 
     * @return <code>true</code> if the resort can be merged now.
     */
    public boolean isWelcome()
    {
        return reputation >= merger.reputation();
    }

    /**
     * Get how the player can take the resort now.
     * 
     * @return Those of {@link #getWays()} that can be pressed.
     */
    public Set<Command> getOpen()
    {
        final Set<Command> open = getWays();
        open.removeIf(way -> !(way == Command.MERGE ? isWelcome() : isPayable()));
        return open;
    }

    /**
     * Get the lines of the panel.
     * 
     * @param strings The text in the language of the player.
     * @return What is for sale, its price, what a merger asks and what is missing.
     */
    List<String> getLines(StringTable strings)
    {
        final String name = new Words(strings).get(resort.name());
        final List<String> lines = new ArrayList<>();
        if (isFree())
        {
            lines.add(format(strings, "sale.free", name));
            lines.add(strings.get("sale.nothing"));
            lines.add(format(strings, "sale.concession", CardText.group(price)));
        }
        else
        {
            double length = 0;
            for (final Run run : resort.runs())
            {
                length += run.profile().length() / KILOMETER;
            }
            lines.add(format(strings, "sale.title", name));
            lines.add(format(strings,
                             "sale.content",
                             Integer.toString(resort.lifts().size()),
                             Long.toString(Math.round(length))));
            lines.add(format(strings, "sale.price", CardText.group(price)));
        }
        lines.add(format(strings, "sale.money", CardText.group(Math.max(0, free))));
        if (!isPayable())
        {
            lines.add(format(strings, "sale.missing", CardText.group(price - Math.max(0, free))));
        }
        if (!isFree())
        {
            addMerger(strings, lines);
        }
        return lines;
    }

    /**
     * Tell what a merger asks.
     * 
     * @param strings The text in the language of the player.
     * @param lines The lines to add to.
     */
    private void addMerger(StringTable strings, List<String> lines)
    {
        lines.add(format(strings, "sale.merger", Long.toString(Math.round(PERCENT * merger.share()))));
        if (!isWelcome())
        {
            lines.add(format(strings,
                             "sale.reputation",
                             Long.toString(reputation),
                             Long.toString(Math.round(merger.reputation()))));
        }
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
