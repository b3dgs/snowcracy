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
package com.b3dgs.snowcracy.snowpark;

import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.map.TestArea;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.season.SeasonRules;

/**
 * Snowparks for the tests.
 */
public final class TestPark
{
    /** The rules of the game. */
    public static final ParkRules RULES = SeasonRules.load(Game.createResources()).park();

    /**
     * Find a place for the park.
     * 
     * @param park The park.
     * @param resort The resort.
     * @param skipped The number of runs to skip.
     * @return The first place where it can be.
     */
    public static ParkSite find(ParkEditor park, Resort resort, int skipped)
    {
        for (int i = skipped; i < resort.runs().size(); i++)
        {
            final Run run = resort.runs().get(i);
            for (int j = 0; j < run.path().size(); j++)
            {
                final ParkSite site = new ParkSite(i, run.path(), j);
                if (park.check(site) == ParkProblem.NONE)
                {
                    return ParkSite.find(resort, site.getPlace());
                }
            }
        }
        throw new IllegalStateException("No place for a snowpark");
    }

    /**
     * Place a park with each feature, not shaped yet.
     * 
     * @param park The park.
     * @param resort The resort.
     */
    public static void fill(ParkEditor park, Resort resort)
    {
        park.place(find(park, resort, 0));
        add(park, Feature.HALFPIPE, 8, 6);
        add(park, Feature.JUMP_BIG, 8, 3);
        add(park, Feature.JUMP_SMALL, 7, 0);
        add(park, Feature.JUMP_MEDIUM, 15, 0);
        add(park, Feature.BOX, 3, 1);
        add(park, Feature.RAINBOW, 3, 3);
        add(park, Feature.RAIL, 25, 1);
        add(park, Feature.KINK, 26, 4);
    }

    /**
     * Add a feature.
     * 
     * @param park The park.
     * @param feature The feature.
     * @param tx Its column.
     * @param ty Its row.
     */
    private static void add(ParkEditor park, Feature feature, int tx, int ty)
    {
        if (!park.add(new Fixture(feature, tx, ty)))
        {
            throw new IllegalStateException("No room for " + feature);
        }
    }

    /**
     * Create a park with each feature, shaped.
     * 
     * @param resort The resort.
     * @return The park.
     */
    public static ParkEditor create(Resort resort)
    {
        final ParkEditor park = new ParkEditor(TestArea.TERRAIN, RULES, () -> resort);
        fill(park, resort);
        park.build();
        return park;
    }

    /**
     * Private constructor.
     */
    private TestPark()
    {
        super();
    }
}
