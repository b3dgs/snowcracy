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
import com.b3dgs.snowcracy.construction.Progress;
import com.b3dgs.snowcracy.fleet.Fleet;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.town.Amenities;
import com.b3dgs.snowcracy.town.Service;
import com.b3dgs.snowcracy.town.Structure;
import com.b3dgs.snowcracy.town.StructureType;
import com.b3dgs.snowcracy.town.TownPlanning;
import com.b3dgs.snowcracy.town.TownRules;
import com.b3dgs.snowcracy.visitors.Summary;
import com.b3dgs.snowcracy.visitors.TownDay;

/**
 * The texts of the card of the town: what the visitors use today, or what a building is.
 */
final class TownCardText extends FigureText
{
    /** The services. */
    private static final Service[] SERVICES = Service.values();
    /** The share of its people a service covers under which it is missing. */
    private static final double SHORT = 0.9;
    /** The largest figure the card has room for. */
    private static final int MOST = 99_999;
    /** The largest price it has room for, in Flakes. */
    private static final int MOST_FLAKES = 99_999_999;
    /** Among how many people a place is used. */
    private static final String USE = "town.use";
    /** What the visitors miss. */
    private static final String MISSING = "town.missing";
    /** When the works are paid. */
    private static final String RULE = "budget.rule";
    /** What stays. */
    private static final String LANDMARK = "town.landmark";
    /** What can be removed. */
    private static final String REMOVABLE = "town.no_refund";
    /** What is built. */
    private static final String BUILT = "town.built";
    /** An empty resort. */
    private static final String NOBODY = "town.nobody";
    /** Nothing is missing. */
    private static final String FINE = "town.fine";
    /** The price of a building. */
    private static final String PRICE = "town.price";
    /** The rent it pays. */
    private static final String RENT = "town.rent";
    /** The title of the day. */
    private static final String HEADING = "town.title";
    /** The price of a groomer. */
    private static final String GROOMER = "groomer.price";
    /** The groomers the runs need. */
    private static final String NEEDED = "groomer.needed";
    /** Those there are. */
    private static final String OWNED = "groomer.owned";
    /** The sentences there can be under the figures. */
    private static final List<String> NOTES = List.of(RULE, LANDMARK, REMOVABLE, BUILT, NOBODY, FINE);

    /** How far the works are. */
    private final WorkText works;

    /**
     * Create the texts.
     * 
     * @param strings The texts of the game.
     */
    TownCardText(StringTable strings)
    {
        super(strings, SERVICES.length);
        works = new WorkText(strings);
    }

    /**
     * Read what the card shows.
     * 
     * @param planning What the player does in the town.
     * @param season The days.
     */
    void read(TownPlanning planning, Season season)
    {
        final Structure selected = planning.getSelectedStructure();
        if (planning.getType() != null)
        {
            read(planning.getType(), planning.getTown().getRules(), season.getOperation().getCare().getFleet());
            end(get(RULE));
        }
        else if (selected != null)
        {
            read(selected.type(), planning.getTown().getRules(), season.getOperation().getCare().getFleet());
            final Progress progress = selected.type().isLandmark() ? null : planning.getTown().getProgress(selected);
            end(progress == null ? get(getState(selected, season)) : works.get(progress, season.isWinter()));
        }
        else
        {
            read(season);
        }
    }

    /**
     * Get the key of what can be told of a building.
     * 
     * @param structure The building, which is built.
     * @param season The days.
     * @return The key.
     */
    private static String getState(Structure structure, Season season)
    {
        final String key;
        if (structure.type().isLandmark())
        {
            key = LANDMARK;
        }
        else
        {
            key = season.getRules().calendar().works().contains(season.getDate()) ? REMOVABLE : BUILT;
        }
        return key;
    }

    /**
     * Read what a building is.
     * 
     * @param type The type of the building.
     * @param rules What it costs and offers.
     * @param fleet The snow groomers.
     */
    private void read(StructureType type, TownRules rules, Fleet fleet)
    {
        start(type.getKey());
        if (!type.isLandmark())
        {
            final TownRules.Building building = rules.buildings().get(type);
            add(PRICE, CardText.group(building.price()));
            add(type.getService().getKey(), CardText.group(building.capacity()));
            if (building.rent() > 0)
            {
                add(RENT, CardText.group(Math.round(building.rent() * building.capacity())));
            }
        }
        if (type == StructureType.GROOMER_GARAGE)
        {
            add(GROOMER, CardText.group(fleet.getRules().price()));
            add(NEEDED, CardText.group(fleet.getNeeded()));
            add(OWNED, CardText.group(fleet.getCount()));
        }
    }

    /**
     * Read what the visitors use today.
     * 
     * @param season The days.
     */
    private void read(Season season)
    {
        start(HEADING);
        final Amenities amenities = season.getTownEditor().getAmenities();
        final Summary summary = season.getVisitors().getSummary();
        final TownDay day = season.getVisitors().getTown();
        Service missing = null;
        double least = SHORT;
        for (final Service service : SERVICES)
        {
            final int used = switch (service)
            {
                case BEDS -> summary.getPeople() - summary.getDayVisitors();
                case PLACES -> season.getRoad().getDay().town() + season.getRoad().getDay().coaches();
                case GROOMERS -> season.getOperation().getCare().getFleet().getCount();
                default -> day.getNeed(service);
            };
            final int most = amenities.getCapacity(service);
            add(service.getKey(), write(USE, CardText.group(used), CardText.group(most)));
            // The visitors miss groomed runs, not the garages.
            final double cover = service == Service.GROOMERS ? 1 : getCover(service, used, most);
            if (cover < least)
            {
                least = cover;
                missing = service;
            }
        }
        if (summary.getPeople() == 0)
        {
            end(get(NOBODY));
        }
        else
        {
            end(missing == null ? get(FINE) : write(MISSING, get(missing.getKey())));
        }
    }

    /**
     * Get the share of the people a service is enough for.
     * 
     * @param service The service.
     * @param used The people who use it.
     * @param most The people it can take.
     * @return The share, from 0 to 1.
     */
    private static double getCover(Service service, int used, int most)
    {
        final double cover;
        if (used == 0)
        {
            cover = 1;
        }
        else if (service == Service.BEDS || service == Service.PLACES)
        {
            // Nobody comes without a bed or a place: when almost all are taken, more people would have come.
            cover = used >= most * SHORT ? SHORT / 2 : 1;
        }
        else
        {
            cover = (double) most / used;
        }
        return cover;
    }

    @Override
    List<String> getAllNames()
    {
        final List<String> all = new ArrayList<>(List.of(get(PRICE), get(RENT), get(GROOMER), get(NEEDED), get(OWNED)));
        for (final Service service : SERVICES)
        {
            all.add(get(service.getKey()));
        }
        return all;
    }

    @Override
    List<String> getWidestFigures()
    {
        return List.of(CardText.group(MOST_FLAKES), write(USE, CardText.group(MOST), CardText.group(MOST)));
    }

    @Override
    List<String> getSentences()
    {
        final List<String> all = new ArrayList<>(List.of(get(HEADING)));
        for (final StructureType type : StructureType.values())
        {
            all.add(get(type.getKey()));
        }
        for (final String key : NOTES)
        {
            all.add(get(key));
        }
        all.addAll(works.getWidest());
        for (final Service service : SERVICES)
        {
            all.add(write(MISSING, get(service.getKey())));
        }
        return all;
    }
}
