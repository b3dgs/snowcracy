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
package com.b3dgs.snowcracy.townview;

import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.town.Structure;
import com.b3dgs.snowcracy.town.StructureType;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.townlife.Agenda;
import com.b3dgs.snowcracy.townlife.Look;
import com.b3dgs.snowcracy.townlife.Moment;
import com.b3dgs.snowcracy.townlife.Mover;
import com.b3dgs.snowcracy.townlife.Role;
import com.b3dgs.snowcracy.townlife.Spot;
import com.b3dgs.snowcracy.townlife.TownLife;

/**
 * All those who are alive in the town in a frame, the farthest first: the traffic, the people who walk, those who rest
 * beside the buildings and the skaters.
 */
final class LifeStage
{
    // CHECKSTYLE OFF: MagicNumber (the pace of the small moves)
    /** The steps of somebody in a cell. */
    private static final double STRIDE = 24;
    /** The small moves of those who rest, in a second. */
    private static final double IDLE = 1.1;
    /** The moves of the skaters in a second. */
    private static final double GLIDE = 2.2;
    /** The skaters. */
    private static final int SKATERS = 11;
    /** The turns of the fastest skater in a second. */
    private static final double SKATING = 0.075;
    /** The part of this speed that depends on the skater. */
    private static final double SLOWER = 0.45;
    /** The part of the ice the inner skaters stay in. */
    private static final double INNER = 0.35;
    /** The skaters who come only when many people are outside. */
    private static final double FEWER = 0.5;
    /** How fast somebody comes when the hour does. */
    private static final double SHARPNESS = 12;
    /** Spreads the numbers of the places. */
    private static final long SPREAD = 1009;
    /** The values of the numbers that are always the same for a place. */
    private static final int CHANCES = 1000;
    // CHECKSTYLE ON: MagicNumber

    /** The figures, more than those of the frame. */
    private Figure[] figures = new Figure[0];
    /** The number of figures of the frame. */
    private int count;
    /** The place read. */
    private final Spot spot = new Spot();

    /**
     * Create an empty stage.
     */
    LifeStage()
    {
        super();
    }

    /**
     * Take all those who are alive now.
     * 
     * @param town The town.
     * @param life Who goes through the streets.
     * @param moment The moment.
     */
    void collect(TownEditor town, TownLife life, Moment moment)
    {
        count = 0;
        for (int i = 0; i < life.getVehicles().size(); i++)
        {
            addVehicle(life.getVehicles().get(i));
        }
        for (int i = 0; i < life.getWalkers().size(); i++)
        {
            addPeople(life.getWalkers().get(i));
        }
        final List<Structure> structures = town.getPlan().getStructures();
        final double resting = Agenda.getResting(moment);
        for (int i = 0; i < structures.size(); i++)
        {
            if (town.isBuilt(structures.get(i)))
            {
                addResting(structures.get(i), life.getClock(), resting);
                if (structures.get(i).type() == StructureType.ICE_RINK && Agenda.isOpen(moment))
                {
                    addSkaters(structures.get(i), life.getClock(), resting);
                }
            }
        }
        sort();
    }

    /**
     * Add a vehicle.
     * 
     * @param vehicle The vehicle.
     */
    private void addVehicle(Mover vehicle)
    {
        vehicle.locate(0, spot);
        final double angle = Maths.angle(spot.getTowardY(), spot.getTowardX());
        final int turn = Math.floorMod((int) Math.round(angle * LifePictures.TURNS / (2 * Math.PI)),
                                        LifePictures.TURNS);
        final Role role = vehicle.getRole();
        final int first = role.ordinal() < Role.SHUTTLE.ordinal() ? LifePictures.CARS : LifePictures.TRUCKS;
        final Figure figure = add(getDepth(),
                                  first + vehicle.getLook(0) * LifePictures.TURNS + turn,
                                  vehicle.getAlpha(0));
        final double half = role.getLength() / 2;
        figure.setLights(turn, Maths.cos(angle) * half, Maths.sin(angle) * half, role == Role.PLOUGH);
    }

    /**
     * Add people who walk together.
     * 
     * @param people The people.
     */
    private void addPeople(Mover people)
    {
        for (int i = 0; i < people.getCount(); i++)
        {
            final double alpha = people.getAlpha(i);
            if (alpha > 0)
            {
                people.locate(i, spot);
                final int side = getSide(Maths.angle(spot.getTowardY(), spot.getTowardX()));
                final int step = (int) (people.getDistance() * STRIDE + i) % LifePictures.STEPS;
                add(getDepth(), getPerson(people.getLook(i), side, step), alpha);
            }
        }
    }

    /**
     * Add those who sit or stand beside a building.
     * 
     * @param structure The building.
     * @param clock The time of what moves without going anywhere, in seconds.
     * @param resting How many people rest outside, from 0 to 1.
     */
    private void addResting(Structure structure, double clock, double resting)
    {
        final Corner[] corners = Corner.get(structure.type());
        for (int i = 0; i < corners.length; i++)
        {
            final int chance = getChance(structure, i);
            final double alpha = Maths.clamp((resting - (double) chance / CHANCES) * SHARPNESS, 0, 1);
            if (alpha > 0)
            {
                final Corner corner = corners[i];
                spot.set(structure.tx() + corner.x() / Corner.CELL, structure.ty() + corner.y() / Corner.CELL);
                final int row = (corner.seated() ? Look.SEATED : Look.STANDING).getRow(chance);
                final int step = (int) (clock * IDLE + chance) % LifePictures.STEPS;
                add(getDepth(structure), getPerson(row, corner.side(), step), alpha);
            }
        }
    }

    /**
     * Add those who turn on the ice.
     * 
     * @param structure The ice rink.
     * @param clock The time of what moves without going anywhere, in seconds.
     * @param resting How many people rest outside, from 0 to 1.
     */
    private void addSkaters(Structure structure, double clock, double resting)
    {
        for (int i = 0; i < SKATERS * Math.min(1, FEWER + resting); i++)
        {
            final double chance = (double) getChance(structure, i) / CHANCES;
            final double angle = 2 * Math.PI * (clock * SKATING * (1 - SLOWER * chance) + (double) i / SKATERS);
            final double reach = INNER + (1 - INNER) * (1 - chance * chance);
            spot.set(structure.tx() + (Corner.ICE_X + Corner.ICE_WIDTH * reach * Maths.cos(angle)) / Corner.CELL,
                     structure.ty() + (Corner.ICE_Y + Corner.ICE_HEIGHT * reach * Maths.sin(angle)) / Corner.CELL);
            final int side = getSide(Maths.angle(Corner.ICE_HEIGHT * Maths.cos(angle),
                                                 -Corner.ICE_WIDTH * Maths.sin(angle)));
            final int step = (int) (clock * GLIDE + i) % LifePictures.STEPS;
            add(getDepth(structure), getPerson(Look.SKATER.getRow(i), side, step), 1);
        }
    }

    /**
     * Get the number of the side somebody goes to.
     * 
     * @param angle The angle, in radians.
     * @return From 0 to 3.
     */
    private static int getSide(double angle)
    {
        return Math.floorMod((int) Math.round(angle * LifePictures.SIDES / (2 * Math.PI)), LifePictures.SIDES);
    }

    /**
     * Get the picture of somebody.
     * 
     * @param row The row of the look.
     * @param side The side looked at, from 0 to 3.
     * @param step The step, from 0 to 3.
     * @return The index of the picture.
     */
    private static int getPerson(int row, int side, int step)
    {
        return LifePictures.PEOPLE + (row * LifePictures.SIDES + side) * LifePictures.STEPS + step;
    }

    /**
     * Get a number that is always the same for a place of a building.
     * 
     * @param structure The building.
     * @param index The index of the place.
     * @return The number, from 0 to {@link #CHANCES}, not included.
     */
    private static int getChance(Structure structure, int index)
    {
        final long place = (structure.tx() * SPREAD + structure.ty()) * SPREAD + index;
        return Math.floorMod((int) RandomSource.mix64(place), CHANCES);
    }

    /**
     * Get the depth of the cell of the place read.
     * 
     * @return The depth.
     */
    private int getDepth()
    {
        return (int) Math.floor(spot.getX()) - (int) Math.floor(spot.getY());
    }

    /**
     * Get the depth of the nearest cell of a building.
     * 
     * @param structure The building.
     * @return The depth.
     */
    private static int getDepth(Structure structure)
    {
        return structure.tx() + structure.type().getWidth() - 1 - structure.ty();
    }

    /**
     * Add a figure at the place read.
     * 
     * @param depth The depth of its cell.
     * @param picture The picture.
     * @param alpha How opaque it is, from 0 to 1.
     * @return The figure.
     */
    private Figure add(int depth, int picture, double alpha)
    {
        if (count == figures.length)
        {
            figures = Arrays.copyOf(figures, count * 2 + 1);
        }
        if (figures[count] == null)
        {
            figures[count] = new Figure();
        }
        final Figure figure = figures[count];
        figure.set(spot, depth, picture, alpha);
        count++;
        return figure;
    }

    /**
     * Put the farthest first. There are only a few hundred of them, and nothing is created.
     */
    private void sort()
    {
        for (int i = 1; i < count; i++)
        {
            final Figure figure = figures[i];
            int place = i;
            while (place > 0 && figures[place - 1].isAfter(figure))
            {
                figures[place] = figures[place - 1];
                place--;
            }
            figures[place] = figure;
        }
    }

    /**
     * Get the number of figures.
     * 
     * @return The figures of the frame.
     */
    int getCount()
    {
        return count;
    }

    /**
     * Get a figure.
     * 
     * @param index Its index, the farthest first.
     * @return The figure.
     */
    Figure get(int index)
    {
        return figures[index];
    }
}
