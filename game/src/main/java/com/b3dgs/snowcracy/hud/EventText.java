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
import java.util.Objects;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.events.EventType;
import com.b3dgs.snowcracy.events.Events;
import com.b3dgs.snowcracy.events.Phase;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;

/**
 * What the postcard of an event tells: a title, a few lines, how long there is, and the two answers.
 */
final class EventText
{
    /** The end of the key of what happens, or of what is proposed. */
    private static final String TEXT = ".text";
    /** The end of the key once the player acted. */
    private static final String ACTED = ".acted";
    /** The end of the key when what was accepted goes well. */
    private static final String DONE = ".done";
    /** The end of the key when what was accepted goes wrong. */
    private static final String FAILED = ".failed";
    /** The end of the key of the answer to a trouble. */
    private static final String ACT = ".act";
    /** The key of the days left. */
    private static final String LEFT = "event.left";
    /** The key of the days to answer. */
    private static final String ANSWER = "event.answer";
    /** The key of the days before the start. */
    private static final String COMING = "event.coming";
    /** The end of these keys for a single day. */
    private static final String ONE = "_one";
    /** The key of the money that is missing. */
    private static final String MISSING = "event.missing";
    /** The key of an answer with its price. */
    private static final String PRICE = "event.price";
    /** The most days there is room for. */
    private static final int DAYS = 88;
    /** The largest price there is room for, in Flakes. */
    private static final long MOST = 8_888_888;

    /** The texts. */
    private final StringTable strings;

    /**
     * Create the text.
     * 
     * @param strings The texts.
     */
    EventText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Get the title.
     * 
     * @param events What happens.
     * @return The title.
     */
    String getTitle(Events events)
    {
        return strings.get(events.getType().getKey());
    }

    /**
     * Get what is told.
     * 
     * @param events What happens.
     * @return The text, on one line.
     */
    String getBody(Events events)
    {
        final EventType type = events.getType();
        final String end;
        if (events.getPhase() != Phase.RUNNING)
        {
            end = TEXT;
        }
        else if (type.isOffer())
        {
            end = events.isOther() ? FAILED : DONE;
        }
        else
        {
            end = events.isOther() ? ACTED : TEXT;
        }
        return format(type.getKey() + end, CardText.group(events.getGain()));
    }

    /**
     * Get how long there is, or what is missing to act.
     * 
     * @param events What happens.
     * @return The text.
     */
    String getStatus(Events events)
    {
        final String text;
        if (isPoor(events))
        {
            text = format(MISSING, CardText.group(events.getPrice()));
        }
        else
        {
            final String key = switch (events.getPhase())
            {
                case OFFERED -> ANSWER;
                case COMING -> COMING;
                default -> LEFT;
            };
            text = events.getLeft() > 1
                   ? format(key, Integer.toString(events.getLeft()))
                   : strings.get(key + ONE);
        }
        return text;
    }

    /**
     * Tell whether there is not enough money to act.
     * 
     * @param events What happens.
     * @return <code>true</code> if the player could act with more.
     */
    static boolean isPoor(Events events)
    {
        return events.isAsking() && !events.isPayable();
    }

    /**
     * Get the text of the button that acts, with its price.
     * 
     * @param events What happens.
     * @return The text.
     */
    String getAct(Events events)
    {
        final EventType type = Objects.requireNonNull(events.getType());
        return getAct(type, events.getPrice());
    }

    /**
     * Get the text of the button that acts.
     * 
     * @param type The event.
     * @param price The price, in Flakes.
     * @return The text.
     */
    private String getAct(EventType type, long price)
    {
        final String action = strings.get(type.isOffer() ? Command.EVENT_ACT.getKey() : type.getKey() + ACT);
        return price > 0 ? format(PRICE, action, CardText.group(price)) : action;
    }

    /**
     * Get the text of the button that lets it go its own way.
     * 
     * @param type The event.
     * @return The text.
     */
    String getLeave(EventType type)
    {
        return strings.get(type.isOffer() ? Command.EVENT_LEAVE.getKey() : "event.wait");
    }

    /**
     * Get everything that can be told.
     * 
     * @return The texts, each on one line.
     */
    List<String> getBodies()
    {
        final List<String> texts = new ArrayList<>();
        final String gain = CardText.group(MOST);
        for (final EventType type : EventType.values())
        {
            texts.add(format(type.getKey() + TEXT, gain));
            if (type.isOffer())
            {
                texts.add(strings.get(type.getKey() + DONE));
                texts.add(strings.get(type.getKey() + FAILED));
            }
            else if (isActed(type))
            {
                texts.add(strings.get(type.getKey() + ACTED));
            }
        }
        return texts;
    }

    /**
     * Get the titles and the lines about the time and the money.
     * 
     * @return The texts, which are not cut.
     */
    List<String> getLines()
    {
        final List<String> texts = new ArrayList<>();
        for (final EventType type : EventType.values())
        {
            texts.add(strings.get(type.getKey()));
        }
        final String days = Integer.toString(DAYS);
        for (final String key : List.of(LEFT, ANSWER, COMING))
        {
            texts.add(format(key, days));
            texts.add(strings.get(key + ONE));
        }
        texts.add(format(MISSING, CardText.group(MOST)));
        return texts;
    }

    /**
     * Get the texts of the buttons that act.
     * 
     * @return The texts, with the largest price.
     */
    List<String> getActs()
    {
        final List<String> texts = new ArrayList<>();
        for (final EventType type : EventType.values())
        {
            if (type.isOffer() || isActed(type))
            {
                texts.add(getAct(type, MOST));
            }
        }
        return texts;
    }

    /**
     * Get the texts of the buttons that let it go its own way.
     * 
     * @return The texts.
     */
    List<String> getLeaves()
    {
        return List.of(getLeave(EventType.STRIKE), getLeave(EventType.RACE));
    }

    /**
     * Tell whether the player can act on something that happens by itself.
     * 
     * @param type The event.
     * @return <code>false</code> for good news.
     */
    private static boolean isActed(EventType type)
    {
        return type != EventType.VIDEO && type != EventType.GRANT;
    }

    /**
     * Cut a text into lines.
     * 
     * @param fonts The fonts.
     * @param text The text.
     * @param size The size of the letters, in pixels.
     * @param width The width with the space around it, in pixels.
     * @return The lines, one at least.
     */
    static List<String> cut(Fonts fonts, String text, int size, double width)
    {
        final List<String> lines = new ArrayList<>();
        String line = "";
        for (final String word : text.split(" "))
        {
            final String longer = line.isEmpty() ? word : line + ' ' + word;
            if (!line.isEmpty() && Caption.getWidth(fonts, List.of(longer), size) > width)
            {
                lines.add(line);
                line = word;
            }
            else
            {
                line = longer;
            }
        }
        lines.add(line);
        return lines;
    }

    /**
     * Get a text with its values.
     * 
     * @param key The key of the text.
     * @param values The values.
     * @return The text.
     */
    private String format(String key, String... values)
    {
        return strings.append(new StringBuilder(), key, values).toString();
    }
}
