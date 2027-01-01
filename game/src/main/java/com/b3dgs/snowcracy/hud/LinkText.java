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

import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.link.LinkPlan;
import com.b3dgs.snowcracy.overlay.Words;
import com.b3dgs.snowcracy.season.LinkStatus;
import com.b3dgs.snowcracy.season.ResortLink;
import com.b3dgs.snowcracy.season.Season;

/**
 * Tells what links a resort to the first one.
 */
final class LinkText
{
    /** The seconds of a minute. */
    private static final double MINUTE = 60;

    /** The texts. */
    private final StringTable strings;

    /**
     * Create the text.
     * 
     * @param strings The texts.
     */
    LinkText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Tell what the cable car does, else where it can stand and what it costs.
     * 
     * @param lines The lines to add to.
     * @param season The days of the resort.
     */
    void addLink(List<String> lines, Season season)
    {
        final ResortLink link = season.getLink();
        if (link != null)
        {
            final String home = new Words(strings).get(link.getHome());
            if (link.getStatus() != LinkStatus.NONE)
            {
                lines.add(format(link.getStatus().getKey(), home));
            }
            if (link.isPlanned())
            {
                new WorkText(strings).add(lines, link.getProgress(), season.isWinter());
            }
            if (link.isAskable())
            {
                addOffer(lines, season, link, home);
            }
            else if (link.getStatus() == LinkStatus.NONE)
            {
                lines.add(format(link.getStatus().getKey(), home));
                lines.add(strings.get("link.nearer"));
            }
        }
    }

    /**
     * Tell where a cable car can stand.
     * 
     * @param lines The lines to add to.
     * @param season The days of the resort.
     * @param link The link.
     * @param home The name of the first resort.
     */
    private void addOffer(List<String> lines, Season season, ResortLink link, String home)
    {
        final LinkPlan offer = link.getOffer();
        final long price = link.getPrice(offer);
        if (offer.isPath())
        {
            lines.add(format("link.path", home));
        }
        else
        {
            final double time = offer.type().getFigures().getTime(offer.getLength());
            lines.add(format("link.offer",
                             home,
                             strings.get(offer.type().getKey()),
                             CardText.group(Math.round(offer.getLength())),
                             Long.toString(Math.max(1, Math.round(time / MINUTE)))));
        }
        lines.add(format("info.cost", CardText.group(price)));
        if (!link.isPossible())
        {
            lines.add(format("sale.missing", CardText.group(price - Math.max(0, season.getFree()))));
        }
    }

    /**
     * Fill a text.
     * 
     * @param key Its key.
     * @param values What it tells.
     * @return The text.
     */
    private String format(String key, String... values)
    {
        return strings.append(new StringBuilder(), key, values).toString();
    }
}
