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
final class TownCardText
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
    /** What is not built yet. */
    private static final String PLANNED = "town.planned";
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
    /** The sentences there can be under the figures. */
    private static final List<String> NOTES = List.of(RULE, LANDMARK, REMOVABLE, BUILT, PLANNED, NOBODY, FINE);

    /** The texts. */
    private final StringTable strings;
    /** The names of the figures. */
    private final List<String> names = new ArrayList<>();
    /** The figures. */
    private final List<String> figures = new ArrayList<>();
    /** The title. */
    private String title = "";
    /** The sentence under the figures. */
    private String note = "";

    /**
     * Create the texts.
     * 
     * @param strings The texts of the game.
     */
    TownCardText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Read what the card shows.
     * 
     * @param planning What the player does in the town.
     * @param season The days.
     */
    void read(TownPlanning planning, Season season)
    {
        names.clear();
        figures.clear();
        final Structure selected = planning.getSelectedStructure();
        if (planning.getType() != null)
        {
            read(planning.getType(), planning.getTown().getRules());
            note = strings.get(RULE);
        }
        else if (selected != null)
        {
            read(selected.type(), planning.getTown().getRules());
            note = strings.get(getState(planning, selected, season));
        }
        else
        {
            read(season);
        }
        while (names.size() < SERVICES.length)
        {
            // The card keeps its height.
            names.add("");
            figures.add("");
        }
    }

    /**
     * Get the key of what can be told of a building.
     * 
     * @param planning What the player does in the town.
     * @param structure The building.
     * @param season The days.
     * @return The key.
     */
    private static String getState(TownPlanning planning, Structure structure, Season season)
    {
        final String key;
        if (structure.type().isLandmark())
        {
            key = LANDMARK;
        }
        else if (planning.getTown().isBuilt(structure))
        {
            key = season.getRules().calendar().works().contains(season.getDate()) ? REMOVABLE : BUILT;
        }
        else
        {
            key = PLANNED;
        }
        return key;
    }

    /**
     * Read what a building is.
     * 
     * @param type The type of the building.
     * @param rules What it costs and offers.
     */
    private void read(StructureType type, TownRules rules)
    {
        title = strings.get(type.getKey());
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
    }

    /**
     * Read what the visitors use today.
     * 
     * @param season The days.
     */
    private void read(Season season)
    {
        title = strings.get(HEADING);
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
                default -> day.getNeed(service);
            };
            final int most = amenities.getCapacity(service);
            add(service.getKey(), write(USE, CardText.group(used), CardText.group(most)));
            final double cover = getCover(service, used, most);
            if (cover < least)
            {
                least = cover;
                missing = service;
            }
        }
        if (summary.getPeople() == 0)
        {
            note = strings.get(NOBODY);
        }
        else
        {
            note = missing == null ? strings.get(FINE) : write(MISSING, strings.get(missing.getKey()));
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

    /**
     * Write a text with values.
     * 
     * @param key The key of the text.
     * @param values The values.
     * @return The text.
     */
    private String write(String key, String... values)
    {
        return strings.append(new StringBuilder(), key, values).toString();
    }

    /**
     * Get the names of all the figures there can be.
     * 
     * @return The names.
     */
    List<String> getAllNames()
    {
        final List<String> all = new ArrayList<>(List.of(strings.get(PRICE), strings.get(RENT)));
        for (final Service service : SERVICES)
        {
            all.add(strings.get(service.getKey()));
        }
        return all;
    }

    /**
     * Get the widest figures there can be.
     * 
     * @return The figures.
     */
    List<String> getWidestFigures()
    {
        return List.of(CardText.group(MOST_FLAKES), write(USE, CardText.group(MOST), CardText.group(MOST)));
    }

    /**
     * Get the titles and the sentences there can be.
     * 
     * @return The texts.
     */
    List<String> getSentences()
    {
        final List<String> all = new ArrayList<>(List.of(strings.get(HEADING)));
        for (final StructureType type : StructureType.values())
        {
            all.add(strings.get(type.getKey()));
        }
        for (final String key : NOTES)
        {
            all.add(strings.get(key));
        }
        for (final Service service : SERVICES)
        {
            all.add(write(MISSING, strings.get(service.getKey())));
        }
        return all;
    }

    /**
     * Add a figure.
     * 
     * @param key The key of its name.
     * @param figure The figure.
     */
    private void add(String key, String figure)
    {
        names.add(strings.get(key));
        figures.add(figure);
    }

    /**
     * Get the title.
     * 
     * @return The title.
     */
    String getTitle()
    {
        return title;
    }

    /**
     * Get the names of the figures.
     * 
     * @return The names, line by line.
     */
    List<String> getNames()
    {
        return names;
    }

    /**
     * Get the figures.
     * 
     * @return The figures, line by line.
     */
    List<String> getFigures()
    {
        return figures;
    }

    /**
     * Get the sentence under the figures.
     * 
     * @return The sentence.
     */
    String getNote()
    {
        return note;
    }
}
