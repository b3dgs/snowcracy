# Web

Keep the browser launcher here, over the one of the engine. The sources of `game` are compiled by TeaVM: a class of the
JDK it lacks fails `webPage`, and the game then uses another one, with the same behavior on the other platforms.
A page has no thread, no socket, no folder and no class path: what needs one stays in the other launchers.
Check a change with `./web/gradlew -p web webPage`, then `python3 scripts/check-web.py`, and look at the page.

The page has one thread. A loop over the pixels of a picture on a loading worker takes a `Pause` for each row, and a PNG
is decoded through a `PausedStream`: without them the page stops until the end. `RandomSource` and every `long` are many
times slower in the JavaScript output than in WebAssembly, so measure both.
A scene decodes no picture when it is entered: `FirstPictures` reads those shown on any area.
- The JavaScript output rounds a `float` only when it is written in an array: a cast kept in a variable or passed to a
  method stays in double precision. Where the ground or a resort follows from it, use `Maths.round`, or the same area is
  another one there.
