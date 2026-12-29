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
package com.b3dgs.snowcracy.overlay;

import com.b3dgs.snowcracy.resort.Service.Kind;

/**
 * Draws the symbol of a service.
 */
final class ServiceSymbol
{
    // CHECKSTYLE OFF: MagicNumber (the drawings of the symbols, in units from their center)

    /** The width of the lines, in units. */
    private static final double LINE = 1.5;
    /** The width of the light line around a symbol, in units. */
    private static final double EDGE = 2.4;
    /** The size of a letter, in units. */
    private static final double LETTER = 12;
    /** The disc of a symbol. */
    private static final Outline DISC = Outline.circle(8);
    /** The plate of a car park. */
    private static final Outline PLATE = Outline.roundBox(Box.around(0, 0, 8), 2.5);
    /** The handle and the points of a fork. */
    private static final Outline FORK = new OutlineBuilder().move(-2.4, -4.4)
                                                            .line(-2.4, 4.6)
                                                            .move(-4, -4.4)
                                                            .line(-4, -1.4)
                                                            .line(-0.8, -1.4)
                                                            .line(-0.8, -4.4)
                                                            .build(false);
    /** The handle of a knife. */
    private static final Outline HANDLE = Outline.line(3, -4.4, 3, 4.6);
    /** The blade of a knife. */
    private static final Outline BLADE = Outline.ellipse(2.9, -2.3, 1.2, 2.5);
    /** A cross. */
    private static final Outline CROSS = Outline.of(-1.6, -5, 1.6, -5, 1.6, -1.6, 5, -1.6, 5, 1.6, 1.6, 1.6, 1.6, 5,
                                                    -1.6, 5, -1.6, 1.6, -5, 1.6, -5, -1.6, -1.6, -1.6);
    /** Summits. */
    private static final Outline SUMMITS = Outline.of(-5.4, 3.4, -1.6, -3.6, 0.6, 0.2, 2.4, -1.8, 5.4, 3.4);

    /** Keeps the shapes. */
    private final Sketch pen;
    /** The font of the letters. */
    private final OutlineFont font;

    /**
     * Create the symbols.
     * 
     * @param pen Keeps the shapes.
     * @param font The font of the letters.
     */
    ServiceSymbol(Sketch pen, OutlineFont font)
    {
        super();
        this.pen = pen;
        this.font = font;
    }

    /**
     * Draw a symbol.
     * 
     * @param kind The kind of service.
     * @param placement Where it is drawn.
     */
    void draw(Kind kind, Placement placement)
    {
        final Outline ground = kind == Kind.PARKING ? PLATE : DISC;
        pen.draw(ground, placement, EDGE * placement.scale(), Sheet.WHITE);
        pen.fill(ground, placement, getColor(kind));
        switch (kind)
        {
            case RESTAURANT ->
            {
                pen.draw(FORK, placement, LINE * placement.scale(), Sheet.WHITE);
                pen.draw(HANDLE, placement, LINE * placement.scale(), Sheet.WHITE);
                pen.fill(BLADE, placement, Sheet.WHITE);
            }
            case RESCUE -> pen.fill(CROSS, placement, Sheet.WHITE);
            case VIEWPOINT -> pen.fill(SUMMITS, placement, Sheet.WHITE);
            case PARKING -> drawLetter('P', placement);
            case INFO -> drawLetter('i', placement);
            default -> drawLetter('S', placement);
        }
    }

    /**
     * Get the color of a service.
     * 
     * @param kind The kind of service.
     * @return The color.
     */
    private static int getColor(Kind kind)
    {
        return switch (kind)
        {
            case RESTAURANT -> 0xFFE8781E;
            case RESCUE -> 0xFFDC1E28;
            case PARKING -> 0xFF1E5ABE;
            case INFO -> 0xFF2882C8;
            case VIEWPOINT -> 0xFF28965A;
            case SKI_SCHOOL -> 0xFF963CA0;
        };
    }

    /**
     * Draw a letter in the middle of a symbol. These letters are signs known in every language.
     * 
     * @param letter The letter.
     * @param placement Where the symbol is drawn.
     */
    private void drawLetter(char letter, Placement placement)
    {
        final Outline outline = font.getOutline(letter);
        double left = Double.MAX_VALUE;
        double top = Double.MAX_VALUE;
        double right = -Double.MAX_VALUE;
        double bottom = -Double.MAX_VALUE;
        for (int i = 0; i < outline.size(); i++)
        {
            left = Math.min(left, outline.getX(i));
            right = Math.max(right, outline.getX(i));
            top = Math.min(top, outline.getY(i));
            bottom = Math.max(bottom, outline.getY(i));
        }
        final double size = LETTER * placement.scale();
        pen.fill(outline,
                 Placement.at(placement.x() - (left + right) / 2 * size,
                              placement.y() - (top + bottom) / 2 * size,
                              size),
                 Sheet.WHITE);
    }
}
