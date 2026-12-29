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

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.economy.CannonCosts;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.CannonType;
import com.b3dgs.snowcracy.snowmaking.SnowmakingRules;

/**
 * What the card of snow cannons tells: how many they are and what one of them can do. The cost comes once they are on a
 * run.
 */
final class CannonText extends CardText
{
    /** The costs. */
    private final CannonCosts costs;
    /** The rules of the snow. */
    private final SnowmakingRules rules;

    /**
     * Create the text.
     * 
     * @param strings The texts.
     * @param costs The costs.
     * @param rules The rules of the snow.
     */
    CannonText(StringTable strings, CannonCosts costs, SnowmakingRules rules)
    {
        super(strings);
        this.costs = costs;
        this.rules = rules;
    }

    @Override
    void read(Planning planning)
    {
        clear();
        if (planning.getCannons() != null)
        {
            read(planning.getCannons().line());
        }
        else if (planning.getSelectedCannons() != null)
        {
            read(planning.getSelectedCannons());
        }
        else if (planning.getTool() == Tool.CANNONS)
        {
            read(planning.getWishedCannon());
        }
    }

    /**
     * Read cannons on a run.
     * 
     * @param line The cannons.
     */
    private void read(CannonLine line)
    {
        add("card.count", group(line.getCount()));
        add("card.covered", format(METERS, line.getReach()));
        read(line.type());
        addCost(costs.getCost(line));
    }

    /**
     * Read what one cannon of a model can do.
     * 
     * @param type The model.
     */
    private void read(CannonType type)
    {
        final CannonType.Figures figures = type.getFigures();
        show(type.getKey(), "cannons/" + type.getKey().substring(type.getKey().indexOf('.') + 1));
        add("card.start", type.isAnyWeather() ? get("card.any_weather") : format("season.degrees", figures.start()));
        add("card.snow", format("unit.flow", rules.getSnow(figures.mostWater())));
        add("card.power", format("unit.kilowatts", figures.power()));
        add("card.gusts", type.isAnyWeather() ? get("card.any_wind") : format("unit.speed", figures.gusts()));
    }
}
