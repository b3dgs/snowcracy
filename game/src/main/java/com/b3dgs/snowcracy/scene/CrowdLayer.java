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

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.RenderBackend;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.snowcracy.audio.Effect;
import com.b3dgs.snowcracy.avalancheview.AvalancheEffects;
import com.b3dgs.snowcracy.calendar.Rhythm;
import com.b3dgs.snowcracy.crowd.Crowd;
import com.b3dgs.snowcracy.crowd.CrowdPainter;
import com.b3dgs.snowcracy.crowd.GliderPainter;
import com.b3dgs.snowcracy.crowd.PictureFiles;
import com.b3dgs.snowcracy.eveningview.EveningEffects;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.traffic.RoadTraffic;
import com.b3dgs.snowcracy.traffic.TrafficPainter;
import com.b3dgs.snowcracy.viewer.MapCamera;
import com.b3dgs.snowcracy.viewer.MapViewer;
import com.b3dgs.snowcracy.visitors.Party;

/**
 * The skiers over the map, the one the player follows, and whether the player asks for the figures of all of them.
 */
final class CrowdLayer // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    /** How many times faster the skiers move at each speed of the season, 0 when it is too fast to see them. */
    private static final double[] HASTE =
    {
        1, 2, 0
    };
    /** The most the cars are hurried, so that the eye can follow them. */
    private static final double HURRY = 3;

    /** The skiers. */
    private final Crowd crowd = new Crowd();
    /** Draws them. */
    private final CrowdPainter painter;
    /** The cross-country skiers. */
    private final GliderPainter gliders;
    /** The cable cars that take them from a resort to another. */
    private final LinkLayer links;
    /** The cars on the road. */
    private final RoadTraffic traffic = new RoadTraffic();
    /** Draws them, with the car parks. */
    private final TrafficPainter roads;
    /** The torches and the fireworks. */
    private final EveningEffects evening;
    /** The avalanches. */
    private final AvalancheEffects avalanches;
    /** The days, <code>null</code> before the first area. */
    private Season season;
    /** The view of the area. */
    private MapView view;
    /** Whether the figures of all the visitors are asked. */
    private boolean asked;
    /** Whether the days are slow enough to see the cars. */
    private boolean driven = true;

    /**
     * Create the layer.
     * 
     * @param estate The resorts.
     * @param renderer The renderer.
     * @param files The files of the pictures, those of {@link #getFiles()}.
     * @param sounds Plays the sounds.
     */
    CrowdLayer(Estate estate, RenderBackend renderer, PictureFiles files, Consumer<Effect> sounds)
    {
        super();
        final TextureStore textures = renderer.getTextureStore();
        painter = new CrowdPainter(crowd, files, textures);
        gliders = new GliderPainter(files, textures);
        links = new LinkLayer(estate);
        roads = new TrafficPainter(traffic, files, textures);
        evening = new EveningEffects(renderer, files, sounds);
        avalanches = new AvalancheEffects(renderer, files, sounds);
    }

    /**
     * Get the files of the pictures, to read on a loading worker.
     * 
     * @return The files, each one once.
     */
    static Set<ResourceKey> getFiles()
    {
        final Set<ResourceKey> files = new LinkedHashSet<>(CrowdPainter.FILES);
        files.addAll(GliderPainter.FILES);
        files.addAll(TrafficPainter.FILES);
        files.addAll(EveningEffects.FILES);
        files.addAll(AvalancheEffects.FILES);
        return files;
    }

    /**
     * Take the visitors of a day.
     * 
     * @param days The days.
     * @param resort The resort.
     * @param shown The view of the area.
     * @param signs Whether all the places for a car park have a sign.
     */
    void show(Season days, Resort resort, MapView shown, boolean signs)
    {
        if (days != season)
        {
            crowd.clear();
        }
        season = days;
        view = shown;
        // A game may go on in the middle of a night.
        crowd.setNight(days.isNight());
        crowd.show(shown, days.getVisitors());
        gliders.getSkiers().setNight(days.isNight());
        gliders.getSkiers().show(shown, resort, days.getNordic());
        roads.show(days, shown, signs);
        evening.show(days, shown);
        avalanches.show(days, resort, shown);
    }

    /**
     * Let the skiers move.
     * 
     * @param stepSeconds The time of the player, in seconds.
     */
    void update(double stepSeconds)
    {
        final int speed = season.getSpeed();
        final double haste = season.getRhythm() == Rhythm.DAY ? season.getRules().calendar().pace().getHaste(speed)
                                                              : HASTE[speed];
        crowd.setNight(season.isNight());
        // No skier is left on the runs when the torches come down.
        final boolean closed = season.getRhythm() == Rhythm.SEASON && season.getEvening().getAct() != null;
        crowd.update(stepSeconds, closed ? 0 : haste, season.isPaused());
        gliders.getSkiers().setNight(season.isNight());
        gliders.getSkiers().update(stepSeconds, closed ? 0 : haste, season.isPaused());
        driven = haste > 0 || season.isPaused();
        if (!season.isPaused())
        {
            traffic.update(stepSeconds * Math.min(HURRY, haste));
        }
        links.update(season.isPaused() ? 0 : stepSeconds);
        evening.update(stepSeconds, false);
        avalanches.update(stepSeconds);
    }

    /**
     * Let the torches and the rockets move while the town or the snowpark is seen.
     * 
     * @param stepSeconds The time of the player, in seconds.
     * @param streets Whether it is the town.
     */
    void updateAway(double stepSeconds, boolean streets)
    {
        evening.update(stepSeconds, streets);
    }

    /**
     * Draw the rockets over the town.
     * 
     * @param commands The frame.
     * @param shapes Draws shapes.
     */
    void drawTown(CommandBuffer commands, Shapes shapes)
    {
        evening.drawTown(commands, shapes);
    }

    /**
     * Draw the avalanches, on the mountain and under the lifts, the runs and the names.
     * 
     * @param commands The frame.
     * @param camera Where the map is.
     * @param light The light of the hour.
     * @param alpha The share of a step elapsed since the last update, from 0 to 1.
     */
    void drawBehind(CommandBuffer commands, MapCamera camera, int light, double alpha)
    {
        avalanches.draw(commands, camera, light, alpha);
    }

    /**
     * Draw the cable cars between the resorts.
     * 
     * @param commands The frame.
     * @param shapes Draws shapes.
     * @param viewer The map.
     */
    void drawLinks(CommandBuffer commands, Shapes shapes, MapViewer viewer)
    {
        links.draw(commands, shapes, viewer);
    }

    /**
     * Tell whether the sign of a car park is under the pointer.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @param camera Where the map is.
     * @return <code>true</code> if it is.
     */
    boolean isSign(double x, double y, MapCamera camera)
    {
        return roads.isSign(x, y, camera);
    }

    /**
     * Draw the skiers, then the torches and the rockets.
     * 
     * @param commands The frame.
     * @param shapes Draws shapes.
     * @param camera How the map is seen.
     */
    void draw(CommandBuffer commands, Shapes shapes, MapCamera camera)
    {
        roads.draw(commands, shapes, camera, driven);
        gliders.draw(commands, camera, view);
        painter.draw(commands, shapes, camera, view);
        evening.draw(commands, shapes, camera);
    }

    /**
     * Follow the party under the pointer, or none.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @param camera How the map is seen.
     * @return <code>true</code> if there is one.
     */
    boolean click(double x, double y, MapCamera camera)
    {
        crowd.follow(painter.find(x, y, camera, view));
        return isFollowing();
    }

    /**
     * Follow nobody any more.
     * 
     * @return <code>true</code> if somebody was followed.
     */
    boolean leave()
    {
        final boolean following = isFollowing();
        crowd.follow(null);
        return following;
    }

    /**
     * Ask for the figures of all the visitors, or no longer.
     */
    void toggle()
    {
        // From a party, the figures of all come back.
        asked = leave() || !asked;
    }

    /**
     * Ask for no figures any more, neither of a party nor of all the visitors.
     * 
     * @return <code>true</code> if there were some.
     */
    boolean hide()
    {
        final boolean before = leave() || asked;
        asked = false;
        return before;
    }

    /**
     * Tell whether the figures of all the visitors are asked.
     * 
     * @return <code>true</code> if they are.
     */
    boolean isAsked()
    {
        return asked;
    }

    /**
     * Get the party that is followed.
     * 
     * @return The party, <code>null</code> for none.
     */
    Party getFollowed()
    {
        return crowd.getFollowed();
    }

    /**
     * Release the pictures.
     */
    void close()
    {
        painter.close();
        gliders.close();
        roads.close();
        evening.close();
        avalanches.close();
    }

    /**
     * Tell whether somebody is followed.
     * 
     * @return <code>true</code> if so.
     */
    private boolean isFollowing()
    {
        return crowd.getFollowed() != null;
    }
}
