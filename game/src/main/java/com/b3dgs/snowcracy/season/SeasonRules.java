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
package com.b3dgs.snowcracy.season;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.avalanche.AvalancheRules;
import com.b3dgs.snowcracy.calendar.Calendar;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.economy.Prices;
import com.b3dgs.snowcracy.evening.EveningRules;
import com.b3dgs.snowcracy.events.EventRules;
import com.b3dgs.snowcracy.fleet.FleetRules;
import com.b3dgs.snowcracy.goals.GoalRules;
import com.b3dgs.snowcracy.maintenance.MaintenanceRules;
import com.b3dgs.snowcracy.nordic.NordicRules;
import com.b3dgs.snowcracy.operation.OperationRules;
import com.b3dgs.snowcracy.operation.WorkRules;
import com.b3dgs.snowcracy.road.RoadRules;
import com.b3dgs.snowcracy.snowmaking.SnowmakingRules;
import com.b3dgs.snowcracy.snowpark.ParkRules;
import com.b3dgs.snowcracy.staff.StaffRules;
import com.b3dgs.snowcracy.town.TownRules;
import com.b3dgs.snowcracy.visitors.VisitorRules;
import com.b3dgs.snowcracy.weather.Climate;

/**
 * What the days follow, read from the files of the game resources.
 * 
 * @param calendar The calendar.
 * @param climate The climate.
 * @param avalanche What the danger of avalanches follows.
 * @param operation When lifts and runs open.
 * @param works How long the works on the mountain last.
 * @param maintenance How the lifts wear and break down.
 * @param staff Who can be hired for the winter.
 * @param fleet What a snow groomer does and costs.
 * @param road The road from the valley, the car parks away from the town and the shuttles.
 * @param snowmaking How snow is made.
 * @param visitors What the visitors follow.
 * @param prices What things cost, and what the money follows.
 * @param town What the buildings of the town cost and offer.
 * @param park What the snowpark follows.
 * @param nordic What the cross-country ski trails follow.
 * @param blasting What the blasting lines follow.
 * @param evening What the torchlight descent follows.
 * @param events What happens by chance.
 * @param goals What the player can aim for.
 * @param difficulty How heavily each thing weighs in these rules.
 */
public record SeasonRules(Calendar calendar,
                          Climate climate,
                          AvalancheRules avalanche,
                          OperationRules operation,
                          WorkRules works,
                          MaintenanceRules maintenance,
                          StaffRules staff,
                          FleetRules fleet,
                          RoadRules road,
                          SnowmakingRules snowmaking,
                          VisitorRules visitors,
                          Prices prices,
                          TownRules town,
                          ParkRules park,
                          NordicRules nordic,
                          BlastRules blasting,
                          EveningRules evening,
                          EventRules events,
                          GoalRules goals,
                          Difficulty difficulty)
{
    /**
     * Load the rules.
     * 
     * @param resources The game resources.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If a file is invalid.
     * @throws com.b3dgs.lionengine.resources.ResourceException If a file cannot be read.
     */
    public static SeasonRules load(Resources resources)
    {
        final JsonReader reader = new JsonReader();
        return new SeasonRules(Calendar.read(resources.readJson(new ResourceKey("season/calendar.json"), reader)),
                               Climate.read(resources.readJson(new ResourceKey("season/climate.json"), reader)),
                               AvalancheRules.read(resources.readJson(new ResourceKey("season/avalanche.json"),
                                                                      reader)),
                               OperationRules.read(resources.readJson(new ResourceKey("season/operation.json"),
                                                                      reader)),
                               WorkRules.read(resources.readJson(new ResourceKey("season/works.json"), reader)),
                               MaintenanceRules.read(resources.readJson(new ResourceKey("season/maintenance.json"),
                                                                        reader)),
                               StaffRules.read(resources.readJson(new ResourceKey("season/staff.json"), reader)),
                               FleetRules.read(resources.readJson(new ResourceKey("season/groomers.json"), reader)),
                               RoadRules.read(resources.readJson(new ResourceKey("season/road.json"), reader)),
                               SnowmakingRules.read(resources.readJson(new ResourceKey("season/snowmaking.json"),
                                                                       reader)),
                               VisitorRules.read(resources.readJson(new ResourceKey("season/visitors.json"), reader)),
                               Prices.load(resources),
                               TownRules.load(resources),
                               ParkRules.read(resources.readJson(new ResourceKey("season/snowpark.json"), reader)),
                               NordicRules.read(resources.readJson(new ResourceKey("season/nordic.json"), reader)),
                               BlastRules.read(resources.readJson(new ResourceKey("season/blasting.json"), reader)),
                               EveningRules.read(resources.readJson(new ResourceKey("season/evening.json"), reader)),
                               EventRules.read(resources.readJson(new ResourceKey("season/events.json"), reader)),
                               GoalRules.read(resources.readJson(new ResourceKey("season/goals.json"), reader)),
                               Difficulty.USUAL);
    }

    /**
     * Get the rules of a difficulty, from the ones of the files.
     * 
     * @param weights How heavily each thing weighs.
     * @return The rules.
     */
    public SeasonRules weigh(Difficulty weights)
    {
        return new SeasonRules(calendar,
                               climate.weigh(weights),
                               avalanche,
                               operation,
                               works,
                               maintenance.weigh(weights),
                               staff.weigh(weights),
                               fleet.weigh(weights),
                               road.weigh(weights),
                               snowmaking,
                               visitors.weigh(weights),
                               prices.weigh(weights),
                               town.weigh(weights),
                               park.weigh(weights),
                               nordic.weigh(weights),
                               blasting.weigh(weights),
                               evening.weigh(weights),
                               events.weigh(weights),
                               goals,
                               weights);
    }
}
