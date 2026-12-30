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
import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.economy.CannonCosts;
import com.b3dgs.snowcracy.economy.Prices;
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
    /** The key of the name of the number of cannons. */
    private static final String COUNT = "card.count";
    /** The key of the name of the length of run covered. */
    private static final String COVERED = "card.covered";
    /** The key of the name of the temperature. */
    private static final String START = "card.start";
    /** The key of the name of the snow made. */
    private static final String SNOW = "card.snow";
    /** The key of the name of the power. */
    private static final String POWER = "card.power";
    /** The key of the name of the wind. */
    private static final String GUSTS = "card.gusts";

    /** The costs. */
    private CannonCosts costs;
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
        super(strings, COUNT, COVERED, START, SNOW, POWER, GUSTS, BLANK);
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
        read(line.type());
        set(COUNT, group(line.getCount()));
        set(COVERED, format(METERS, line.getReach()));
        setCost(costs.getCost(line));
    }

    /**
     * Read what one cannon of a model can do.
     * 
     * @param type The model.
     */
    private void read(CannonType type)
    {
        show(type.getKey(), "cannons/" + type.getKey().substring(type.getKey().indexOf('.') + 1));
        set(START, getStart(type));
        set(SNOW, getSnow(type));
        set(POWER, getPower(type));
        set(GUSTS, getGusts(type));
    }

    /**
     * Get from which temperature a model works.
     * 
     * @param type The model.
     * @return The text.
     */
    private String getStart(CannonType type)
    {
        return type.isAnyWeather() ? get("card.any_weather") : format("season.degrees", type.getFigures().start());
    }

    /**
     * Get how much snow a model makes at most.
     * 
     * @param type The model.
     * @return The text.
     */
    private String getSnow(CannonType type)
    {
        return format("unit.flow", rules.getSnow(type.getFigures().mostWater()));
    }

    /**
     * Get the power of a model.
     * 
     * @param type The model.
     * @return The text.
     */
    private String getPower(CannonType type)
    {
        return format("unit.kilowatts", type.getFigures().power());
    }

    /**
     * Get which wind stops a model.
     * 
     * @param type The model.
     * @return The text.
     */
    private String getGusts(CannonType type)
    {
        return type.isAnyWeather() ? get("card.any_wind") : format("unit.speed", type.getFigures().gusts());
    }

    @Override
    void setPrices(Prices prices)
    {
        costs = prices.cannons();
    }

    @Override
    List<String> getTitles()
    {
        return List.of(Arrays.stream(CannonType.values()).map(type -> get(type.getKey())).toArray(String[]::new));
    }

    @Override
    List<String> getWidest()
    {
        final List<String> widest = new ArrayList<>(List.of(format(METERS, FAR)));
        for (final CannonType type : CannonType.values())
        {
            final int count = type.isLine() ? (int) (FAR / type.getFigures().spacing()) : 1;
            widest.addAll(List.of(getStart(type),
                                  getSnow(type),
                                  getPower(type),
                                  getGusts(type),
                                  group(costs.getCost(type, count, FAR))));
        }
        return widest;
    }
}
