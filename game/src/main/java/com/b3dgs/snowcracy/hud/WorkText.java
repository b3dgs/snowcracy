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

import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.construction.Progress;

/**
 * Tells how far the works are, for whatever is planned.
 */
final class WorkText
{
    /** The key of what the works start on tonight. */
    private static final String PLANNED = "status.planned";
    /** The key of what waits for the end of the winter. */
    private static final String LATE = "status.planned_late";
    /** The key of what is being built. */
    private static final String BUILDING = "status.building";
    /** The largest figure of two digits. */
    private static final String WIDEST = "99";
    /** One hundred percent. */
    private static final double PERCENT = 100;

    /** The texts. */
    private final StringTable strings;

    /**
     * Create the text.
     * 
     * @param strings The texts.
     */
    WorkText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Tell how far the works are.
     * 
     * @param progress The progress.
     * @param winter Whether new works have to wait.
     * @return The sentence.
     */
    String get(Progress progress, boolean winter)
    {
        final String text;
        if (progress.isStarted())
        {
            text = format(BUILDING,
                          Long.toString(Math.round(PERCENT * progress.getShare())),
                          Integer.toString(progress.getLeft()));
        }
        else
        {
            text = winter ? strings.get(LATE) : format(PLANNED, Integer.toString(progress.days()));
        }
        return text;
    }

    /**
     * Tell how far the works are, unless they are finished.
     * 
     * @param lines The lines.
     * @param progress The progress, <code>null</code> once they are finished.
     * @param winter Whether new works have to wait.
     */
    void add(List<String> lines, Progress progress, boolean winter)
    {
        if (progress != null)
        {
            lines.add(get(progress, winter));
        }
    }

    /**
     * Get the longest sentences there can be.
     * 
     * @return The sentences.
     */
    List<String> getWidest()
    {
        return List.of(strings.get(LATE), format(PLANNED, WIDEST), format(BUILDING, WIDEST, WIDEST));
    }

    /**
     * Write a sentence with its figures.
     * 
     * @param key The key of the sentence.
     * @param values The figures.
     * @return The sentence.
     */
    private String format(String key, String... values)
    {
        return strings.append(new StringBuilder(), key, values).toString();
    }
}
