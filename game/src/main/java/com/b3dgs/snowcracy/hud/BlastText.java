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
import com.b3dgs.snowcracy.economy.Prices;
import com.b3dgs.snowcracy.planning.BlastTool;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.BlastLine;
import com.b3dgs.snowcracy.season.BlastRules;

/**
 * Tells about the blasting line that is drawn or selected.
 */
final class BlastText extends CardText
{
    /** The key of the name of the length. */
    private static final String LENGTH = "card.length";
    /** The key of the name of the number of pylons. */
    private static final String PYLONS = "card.pylons";
    /** The key of the name of the number of charges. */
    private static final String CHARGES = "card.charges";
    /** The key of the name of the wind. */
    private static final String GUSTS = "card.gusts";
    /** The key of a distance. */
    private static final String METERS = "unit.meters";
    /** The key of the name of the line. */
    private static final String NAME = "type.blast";
    /** A long line, in meters. */
    private static final double FAR = 8888;

    /** What the lines follow. */
    private final BlastRules rules;
    /** What things cost, <code>null</code> before it is known. */
    private Prices prices;

    /**
     * Create the text.
     * 
     * @param strings The texts.
     * @param rules What the lines follow.
     */
    BlastText(StringTable strings, BlastRules rules)
    {
        super(strings, LENGTH, PYLONS, CHARGES, GUSTS, BLANK, BLANK, BLANK);
        this.rules = rules;
    }

    @Override
    void read(Planning planning)
    {
        clear();
        if (planning.getBlast() != null)
        {
            read(planning.getBlast().line());
        }
        else if (BlastTool.getSelected(planning) != null)
        {
            read(BlastTool.getSelected(planning));
        }
        else if (planning.getTool() == Tool.BLAST)
        {
            show();
        }
    }

    /**
     * Read a line.
     * 
     * @param line The line.
     */
    private void read(BlastLine line)
    {
        show();
        set(LENGTH, format(METERS, line.length()));
        set(PYLONS, group(line.getPylons().size()));
        set(CHARGES, group(line.drops().size()));
        setCost(prices.getBlastCost(line.length()));
    }

    /**
     * Show what all the lines have.
     */
    private void show()
    {
        show(NAME, "lifts/blast");
        set(GUSTS, getGusts());
    }

    /**
     * Get the wind that stops the lines.
     * 
     * @return The text.
     */
    private String getGusts()
    {
        return format("unit.speed", rules.gusts());
    }

    @Override
    void setPrices(Prices costs)
    {
        prices = costs;
    }

    @Override
    List<String> getTitles()
    {
        return List.of(get(NAME));
    }

    @Override
    List<String> getWidest()
    {
        final String cost = prices == null ? NONE : group(prices.getBlastCost(FAR));
        return List.of(format(METERS, FAR), getGusts(), cost);
    }
}
