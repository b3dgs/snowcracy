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
package com.b3dgs.snowcracy.setup;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.difficulty.Weight;
import com.b3dgs.snowcracy.difficulty.WeightGroup;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.MapSettings;

/**
 * The game the player prepares: a random mountain, what is already built on it, and how heavily each thing weighs. A
 * {@link Weight} added to the game has its setting here without any other change.
 */
public final class NewGame
{
    /** The number of the last mountain. */
    public static final int LAST = 999;
    /** The heights of the highest summit, in meters. */
    private static final Range HEIGHTS = new Range(1500, 4500, 100);
    /** The steepest slopes, in percent. */
    private static final Range SLOPES = new Range(45, 130, 5);
    /** The directions. */
    private static final Exposure[] EXPOSURES = Exposure.values();
    /** The settings of an average mountain. */
    private static final MapSettings USUAL = MapSettings.of(1);

    /** The number of the mountain. */
    private final Setting number = new Setting("setup.number", Unit.NUMBER, new Range(1, LAST, 1), 1);
    /** The altitude of its highest summit. */
    private final Setting height = new Setting("setup.height", Unit.METERS, HEIGHTS, (int) USUAL.maxHeight());
    /** Its steepest slope. */
    private final Setting slope = new Setting("setup.slope", Unit.PERCENT, SLOPES, (int) USUAL.maxSlope());
    /** Its flat ground. */
    private final Setting flatness = createShare("setup.flatness", USUAL.flatness());
    /** Its forest. */
    private final Setting trees = createShare("setup.trees", USUAL.trees());
    /** How hard its ski fields are to reach. */
    private final Setting access = createShare("setup.access", USUAL.liftAccess());
    /** Where it looks at. */
    private final Setting exposure = new Setting("setup.exposure",
                                                 Unit.EXPOSURE,
                                                 new Range(0, EXPOSURES.length - 1, 1),
                                                 USUAL.exposure().ordinal());
    /** What is already built. */
    private final Setting development = createShare("setup.development", 0);
    /** How heavily each thing weighs. */
    private final Map<Weight, Setting> weights = new EnumMap<>(Weight.class);
    /** The settings, in columns from left to right. */
    private final List<List<Section>> columns;

    /**
     * Create the usual game.
     */
    public NewGame()
    {
        super();
        for (final Weight weight : Weight.values())
        {
            weights.put(weight,
                        new Setting(weight.getKey(),
                                    Unit.PERCENT,
                                    new Range(weight.getLeast(), weight.getMost(), Weight.STEP),
                                    Weight.USUAL));
        }
        columns = List.of(List.of(new Section("setup.mountain", getMountainSettings())),
                          List.of(new Section("setup.resort", List.of(development)),
                                  createSection(WeightGroup.WEATHER),
                                  createSection(WeightGroup.LIFTS)),
                          List.of(createSection(WeightGroup.MONEY), createSection(WeightGroup.VISITORS)));
    }

    /**
     * Take the settings of a game, on the next mountain.
     * 
     * @param mountain The mountain.
     * @param start What was on it at the start.
     * @param difficulty How heavily each thing weighs.
     */
    public void copy(MapSettings mountain, Start start, Difficulty difficulty)
    {
        number.set((int) Math.floorMod(mountain.seed(), (long) LAST) + 1);
        height.set((int) Math.round(mountain.maxHeight()));
        slope.set((int) Math.round(mountain.maxSlope()));
        flatness.set(toPercent(mountain.flatness()));
        trees.set(toPercent(mountain.trees()));
        access.set(toPercent(mountain.liftAccess()));
        exposure.set(mountain.exposure().ordinal());
        development.set(start.development());
        weights.forEach((weight, setting) -> setting.set(difficulty.getPercent(weight)));
    }

    /**
     * Go back to the usual game, on the same mountain number.
     */
    public void reset()
    {
        for (final Setting setting : getSettings())
        {
            if (setting != number)
            {
                setting.reset();
            }
        }
    }

    /**
     * Draw another mountain.
     * 
     * @param random The random numbers.
     */
    public void drawMountain(RandomSource random)
    {
        getMountainSettings().forEach(setting -> setting.setShare(random.nextDouble()));
    }

    /**
     * Get the settings as they are shown.
     * 
     * @return The columns, from left to right.
     */
    public List<List<Section>> getColumns()
    {
        return columns;
    }

    /**
     * Get all the settings.
     * 
     * @return The settings, column by column.
     */
    public List<Setting> getSettings()
    {
        final List<Setting> settings = new ArrayList<>();
        columns.forEach(column -> column.forEach(section -> settings.addAll(section.settings())));
        return settings;
    }

    /**
     * Get the mountain.
     * 
     * @return What it is made from.
     */
    public MapSettings getMountain()
    {
        return new MapSettings(number.getValue(),
                               height.getValue(),
                               slope.getValue(),
                               flatness.getHundredth(),
                               trees.getHundredth(),
                               access.getHundredth(),
                               EXPOSURES[exposure.getValue()]);
    }

    /**
     * Get what is already built.
     * 
     * @return The start.
     */
    public Start getStart()
    {
        return new Start(development.getValue());
    }

    /**
     * Get how heavily each thing weighs.
     * 
     * @return The difficulty.
     */
    public Difficulty getDifficulty()
    {
        final Map<Weight, Integer> percents = new EnumMap<>(Weight.class);
        weights.forEach((weight, setting) -> percents.put(weight, Integer.valueOf(setting.getValue())));
        return new Difficulty(percents);
    }

    /**
     * Get the settings of the mountain.
     * 
     * @return The settings, from top to bottom.
     */
    private List<Setting> getMountainSettings()
    {
        return List.of(number, height, slope, flatness, trees, access, exposure);
    }

    /**
     * Create the section of a group of weights.
     * 
     * @param group The group.
     * @return The section.
     */
    private Section createSection(WeightGroup group)
    {
        final List<Setting> settings = new ArrayList<>();
        weights.forEach((weight, setting) ->
        {
            if (weight.getGroup() == group)
            {
                settings.add(setting);
            }
        });
        return new Section("weight.group_" + group.name().toLowerCase(Locale.ENGLISH), settings);
    }

    /**
     * Create a setting that is a part of a hundred.
     * 
     * @param key The key of its text.
     * @param usual The value of the usual game, from 0 to 1.
     * @return The setting.
     */
    private static Setting createShare(String key, double usual)
    {
        return new Setting(key, Unit.PERCENT, Range.SHARE, toPercent(usual));
    }

    /**
     * Get an amount in percent.
     * 
     * @param amount The amount, from 0 to 1.
     * @return The percent.
     */
    private static int toPercent(double amount)
    {
        return (int) Math.round(amount * Range.SHARE.most());
    }
}
