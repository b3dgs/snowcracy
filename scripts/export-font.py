"""Write the letters of a font as the outlines the game draws on the piste map.

Usage: python3 scripts/export-font.py <font file> <output .glyphs file>

It needs fontTools (pip install fonttools). The characters are those of Strings.FONT_CHARACTERS. The output is a text
file in ASCII: the line "units <units of an em> <ascent>", then one line for a character: its code in hexadecimal, its
advance, then its outline as M x y, L x y and C x1 y1 x2 y2 x y, in units of the font, Y down from the base line. Each M
starts a closed line.
"""
from pathlib import Path
import re
import sys

STRINGS = Path(__file__).resolve().parent.parent / "game/src/main/java/com/b3dgs/snowcracy/strings/Strings.java"


def read_characters():
    """Return the characters of the texts of the game, sorted."""
    source = STRINGS.read_text(encoding="utf-8")
    parts = re.search(r"FONT_CHARACTERS = (.*?);\n", source, re.DOTALL).group(1)
    text = "".join(re.findall(r'"((?:[^"\\]|\\.)*)"', parts))
    return sorted(set(text.replace('\\"', '"').replace("\\\\", "\\")))


def export(font, characters):
    """Return the lines of the file."""
    from fontTools.pens.recordingPen import DecomposingRecordingPen

    glyphs = font.getGlyphSet()
    names = font.getBestCmap()
    lines = [f"units {font['head'].unitsPerEm} {font['hhea'].ascent}"]
    letters = {"moveTo": "M", "lineTo": "L", "curveTo": "C"}
    for character in characters:
        name = names[ord(character)]
        pen = DecomposingRecordingPen(glyphs)
        glyphs[name].draw(pen)
        words = [f"{ord(character):04x}", str(round(glyphs[name].width))]
        for operator, points in pen.value:
            if operator not in letters:
                continue
            words.append(letters[operator])
            words += [str(round(value)) for x, y in points for value in (x, -y)]
        lines.append(" ".join(words))
    return lines


def main():
    if len(sys.argv) != 3:
        print(__doc__)
        return 2
    from fontTools.ttLib import TTFont

    lines = export(TTFont(sys.argv[1]), read_characters())
    Path(sys.argv[2]).write_text("\n".join(lines) + "\n", encoding="ascii")
    print(f"{sys.argv[2]}: {len(lines) - 1} characters")
    return 0


if __name__ == "__main__":
    sys.exit(main())
