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

import com.b3dgs.lionengine.Configuration;
import com.b3dgs.lionengine.FormatHeader;
import com.b3dgs.lionengine.JsonValue;
import com.b3dgs.lionengine.Parameter;
import com.b3dgs.lionengine.Schema;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.school.SchoolRules;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * What the visitors follow, read from a file.
 * 
 * @param market How many people think of coming.
 * @param people Who they are.
 * @param opinion What they think of their days.
 * @param school How long they learn at the ski school.
 * @param riding What they do with a snowpark.
 * @param crowding How many of them the runs suit.
 */
public record VisitorRules(Market market, People people, Opinion opinion, SchoolRules school, Riding riding,
                           CrowdingRules crowding)
{
    /** The format of the file. */
    public static final String FORMAT = "game.visitors";
    /** The members of the file. */
    public static final Schema SCHEMA = new Schema();
    /** The kind and the version of the file. */
    private static final FormatHeader HEADER = SCHEMA.header(FORMAT, 1);
    /** How many people think of coming. */
    private static final Parameter<Configuration> MARKET_KEY = SCHEMA.object("market", Market.SCHEMA)
                                                                     .description("How many people think of coming.")
                                                                     .required();
    /** Who they are. */
    private static final Parameter<Configuration> PEOPLE_KEY = SCHEMA.object("people", People.SCHEMA)
                                                                     .description("Who the visitors are.")
                                                                     .required();
    /** What they think. */
    private static final Parameter<Configuration> OPINION_KEY = SCHEMA.object("opinion", Opinion.SCHEMA)
                                                                      .description("What the visitors think.")
                                                                      .required();
    /** The ski school. */
    private static final Parameter<Configuration> SCHOOL_KEY = SCHEMA.object("school", SchoolRules.SCHEMA)
                                                                     .description("How long the pupils learn.")
                                                                     .required();

    /** The snowpark. */
    private static final Parameter<Configuration> RIDING_KEY = SCHEMA.object("riding", Riding.SCHEMA)
                                                                     .description("What they do with a snowpark.")
                                                                     .required();

    /** The crowd. */
    private static final Parameter<Configuration> CROWDING_KEY = SCHEMA.object("crowding", CrowdingRules.SCHEMA)
                                                                       .description("How many skiers the runs suit.")
                                                                       .required();

    /**
     * Read the rules.
     * 
     * @param root The content of the file.
     * @return The rules.
     * @throws com.b3dgs.lionengine.DefinitionException If they are invalid.
     */
    public static VisitorRules read(JsonValue root)
    {
        final Configuration file = new Configuration(root.asObject());
        HEADER.read(file);
        final VisitorRules rules = new VisitorRules(Market.read(MARKET_KEY.read(file)),
                                                    People.read(PEOPLE_KEY.read(file)),
                                                    Opinion.read(OPINION_KEY.read(file)),
                                                    SchoolRules.read(SCHOOL_KEY.read(file)),
                                                    Riding.read(RIDING_KEY.read(file)),
                                                    CrowdingRules.read(CROWDING_KEY.read(file)));
        file.checkAllRead();
        return rules;
    }

    /**
     * Create the visitors of an area: nobody is there.
     * 
     * @param terrain The ground.
     * @return The visitors.
     */
    public Visitors create(Terrain terrain)
    {
        return new Visitors(this, terrain);
    }

    /**
     * Get the rules of a difficulty.
     * 
     * @param difficulty How heavily each thing weighs.
     * @return The rules.
     */
    public VisitorRules weigh(Difficulty difficulty)
    {
        return new VisitorRules(market.weigh(difficulty),
                                people.weigh(difficulty),
                                opinion.weigh(difficulty),
                                school,
                                riding,
                                crowding);
    }
}
