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
package com.b3dgs.snowcracy.scene;

import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.snowcracy.guide.Advice;
import com.b3dgs.snowcracy.guide.Guide;
import com.b3dgs.snowcracy.guide.GuideFile;
import com.b3dgs.snowcracy.guide.GuideMarks;
import com.b3dgs.snowcracy.guide.Spot;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.hud.GuideNote;
import com.b3dgs.snowcracy.hud.Hud;
import com.b3dgs.snowcracy.hud.Page;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.viewer.MapCamera;
import com.b3dgs.snowcracy.viewer.MapFinder;

/**
 * The guide of a new player over the map: what it tells, where, and what it keeps.
 */
final class GuideLayer
{
    /** What the player knows, on the device. */
    private final GuideFile file;
    /** What to do next. */
    private final Guide guide;
    /** The marks on the map. */
    private final GuideMarks marks = new GuideMarks();
    /** Shows on the map the place to click. */
    private final MapFinder finder = new MapFinder();
    /** The note, <code>null</code> before it is shown. */
    private GuideNote note;
    /** The advice whose place was looked for. */
    private Advice looked;
    /** Whether the resort is the first one shown. */
    private boolean first = true;
    /** Whether the map leaves room for it. */
    private boolean free;

    /**
     * Create the layer.
     * 
     * @param context The saves and the log.
     */
    GuideLayer(GameContext context)
    {
        super();
        file = new GuideFile(context);
        guide = file.getGuide();
    }

    /**
     * Take the resort just opened: who already played needs no guide.
     * 
     * @param played Whether the player already did something there.
     */
    void open(boolean played)
    {
        if (first && file.isNew() && played)
        {
            guide.toggle();
            file.save();
        }
        first = false;
    }

    /**
     * Turn it on from the start, or off.
     * 
     * @param command What the player asks.
     * @return <code>false</code> if this is about something else.
     */
    boolean execute(Command command)
    {
        final boolean asked = command == Command.GUIDE || command == Command.GUIDE_CLOSE;
        if (asked)
        {
            guide.toggle();
            file.save();
        }
        return asked;
    }

    /**
     * Find what to do next.
     * 
     * @param seconds The time passed.
     * @param estate The resorts of the player.
     * @param hud The buttons and the panel.
     * @return <code>true</code> if something else is to be shown.
     */
    boolean update(double seconds, Estate estate, Hud hud)
    {
        final boolean before = free;
        final boolean on = guide.isOn();
        final Planning planning = estate.getPlanning();
        // The first resort is the one with the first lift, and a page asked is what the player looks at.
        free = estate.getUsed() == 0 && (planning.getTool() != Tool.SELECT || hud.isAsked(Page.RESORT));
        boolean other = before != free;
        if (free)
        {
            other |= guide.update(seconds, planning, estate.getSeason());
            marks.update(seconds);
            hud.getNote().update(seconds);
            if (on != guide.isOn())
            {
                file.save();
            }
        }
        return other;
    }

    /**
     * Follow the map on the display, and move it when a panel hides the place to click.
     * 
     * @param seconds The time passed.
     * @param hud The buttons and the panel.
     * @param camera Where the picture is seen.
     */
    void follow(double seconds, Hud hud, MapCamera camera)
    {
        if (getAdvice() != null)
        {
            if (marks.look(camera))
            {
                hud.getNote().place(hud, marks);
            }
            find(seconds, hud, camera);
        }
    }

    /**
     * Move the map when a panel hides the place to click.
     * 
     * @param seconds The time passed.
     * @param hud The buttons and the panel.
     * @param camera Where the picture is seen.
     */
    private void find(double seconds, Hud hud, MapCamera camera)
    {
        if (looked != getAdvice())
        {
            looked = getAdvice();
            finder.start();
        }
        final Spot spot = marks.getSpot();
        if (spot != null)
        {
            finder.update(seconds,
                          camera,
                          new MapFinder.Place(spot.getMiddleX(), spot.getMiddleY(), spot.width() / 2),
                          hud::isFree);
        }
    }

    /**
     * Keep that the player looks at the visitors.
     * 
     * @param looked Whether they are on the display.
     */
    void meet(boolean looked)
    {
        if (looked && guide.meet())
        {
            file.save();
        }
    }

    /**
     * Keep that the player looks at the town.
     */
    void visit()
    {
        if (guide.visit())
        {
            file.save();
        }
    }

    /**
     * Prepare what is told, before the panel is shown.
     * 
     * @param hud The buttons and the panel.
     * @param planning What the player does on the map.
     * @param season The days.
     */
    void show(Hud hud, Planning planning, Season season)
    {
        if (free)
        {
            marks.show(guide, planning);
        }
        note = hud.getNote();
        note.show(getAdvice(), season);
        hud.setGuided(getAdvice() != null, guide.isOn());
    }

    /**
     * Put the note at its place, once the panel is shown.
     * 
     * @param hud The buttons and the panel.
     * @param camera Where the picture is seen.
     */
    void place(Hud hud, MapCamera camera)
    {
        if (getAdvice() != null)
        {
            marks.look(camera);
            hud.getNote().place(hud, marks);
        }
    }

    /**
     * Draw the marks on the map.
     * 
     * @param commands Where to draw.
     * @param shapes Draws the shapes.
     * @param camera Where the picture is seen.
     */
    void draw(CommandBuffer commands, Shapes shapes, MapCamera camera)
    {
        if (getAdvice() != null)
        {
            marks.draw(commands, shapes, camera);
        }
    }

    /**
     * Tell whether a click closes the note.
     * 
     * @param x The column.
     * @param y The line.
     * @return <code>true</code> if it does.
     */
    boolean isClosed(double x, double y)
    {
        return note != null && note.find(x, y) != null;
    }

    /**
     * Get the guide.
     * 
     * @return What to do next.
     */
    Guide getGuide()
    {
        return guide;
    }

    /**
     * Get what is told now.
     * 
     * @return The advice, <code>null</code> for nothing.
     */
    private Advice getAdvice()
    {
        return free ? guide.getAdvice() : null;
    }
}
