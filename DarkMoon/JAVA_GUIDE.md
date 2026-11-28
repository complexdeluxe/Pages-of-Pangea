# Java for CMU Python people

A cheat sheet for reading the Dark Moon code. Each `.java` file also explains itself at the top.

## The big differences
| Python (CMU) | Java | Notes |
| --- | --- | --- |
| `x = 5` | `int x = 5;` | Java needs the type. `int` whole number, `double` decimal, `boolean` true/false, `String` text |
| `True` / `False` / `None` | `true` / `false` / `null` | lowercase |
| indentation | `{ }` and `;` | every statement ends with `;` |
| `and` / `or` / `not` | `&&` / `\|\|` / `!` | |
| `# comment` | `// comment` or `/* ... */` | `/** ... */` is a doc comment for the thing below it |
| `def move(x):` | `void move(double x) { }` | the word before the name is what it returns (`void` = nothing) |
| `self.x` | `this.x` (or just `x`) | |
| `class Player(Rect):` | `class Player extends Rect` | inheritance |
| `__init__` | a constructor: same name as the class | `public Player(...) { ... }` |
| `[1, 2, 3]` list | `List<Integer>` / `ArrayList` | `<...>` says what goes inside |
| `{}` dict | `Map<String, Color>` / `HashMap` | |
| `set()` | `Set<Integer>` / `HashSet` | |
| `for item in items:` | `for (Item item : items) { }` | |
| `for i in range(10):` | `for (int i = 0; i < 10; i++) { }` | `i++` means `i += 1` |
| `a if cond else b` | `cond ? a : b` | |
| `lambda x: x * 2` | `x -> x * 2` | used a lot for "run this later" |
| `try: / except:` | `try { } catch (Exception e) { }` | |
| `raise` | `throw` | |
| `with open(f) as x:` | `try (InputStream x = ...) { }` | auto-closes |
| `import random` | `import java.util.Random;` | |
| `random.randint(1, 3)` | `1 + rng.nextInt(3)` | see `ObstacleSpawner.randint()` |
| `print(x)` | `System.out.println(x);` | |
| `str(5)` | `Integer.toString(5)` or `"" + 5` | |
| `"a" == "a"` | `"a".equals("a")` | `==` on Strings checks "same object", not same text |

## Words you'll see everywhere
- **public / private / protected**: who can use it. Public = anyone, private = only this class, protected = this class and its subclasses. No word = anything in the same package (folder).
- **static**: belongs to the class, not to one object. `Colors.get("red")` works without making a `Colors` object.
- **final**: can't be changed after it's set. `static final` = a constant (named `LIKE_THIS`).
- **class**: a blueprint for objects. One public class per file, file name = class name.
- **interface**: a list of methods a class promises to have (`Screen`, `GameEffects`). `class GameScreen implements Screen, GameEffects` keeps both promises.
- **abstract class**: a parent class that can't be made on its own, only extended (`Obstacle`). It can leave some methods "abstract" for each child to fill in.
- **record**: a tiny class that just holds a few values (`MenuScreen.Item`). Java writes its constructor and getters for you.
- **switch with ->**: `switch (x) { case A -> ...; case B -> ...; }` is like Python's `match`.
- **enum**: a fixed list of named values (`SubMode.CHAINED`, `ObstacleType.GAP`).
- **@Override**: "this replaces a method from the parent class or interface". The compiler checks the name is right.
- **new**: makes an object. `new Player(...)` is like `Player(...)` in Python.
- **package darkmoon;**: this file lives in the `darkmoon` folder; all files there can see each other.
- **import**: use a class from somewhere else. `javax.swing` = windows and drawing areas, `java.awt` = colors, fonts, shapes, keyboard, `java.util` = lists, sets, maps, random.

## How CMU things map to this project
| CMU Python | Dark Moon Java |
| --- | --- |
| the canvas (400 x 400) | `GamePanel` (it scales the 400 x 400 world to any window size) |
| `onStep()` | `GameScreen.update()`, run 60 times a second (twice as often as CMU, so per-step numbers are multiplied by `GamePanel.STEP` = 0.5) |
| drawing happens automatically | `render()` methods draw everything each frame with a `Graphics2D` "pen" |
| `onKeyPress(key)` | `input.was_pressed(KeyEvent.VK_SPACE)` |
| `onKeyHold(keys)` | `input.is_held(KeyEvent.VK_A)` |
| `onMousePress(x, y)` | `input.was_clicked()`, `input.click_x()`, `input.click_y()` (already in 0-400 units) |
| `Rect(...)` | `new Rectangle2D.Double(x, y, w, h)`, drawn with `g.fill(...)` |
| `Label(...)` | `Hud.draw_text(...)` |
| `gradient(...)` | `LinearGradientPaint` (see `ClassicTheme`) |
| `shape.hitsShape(other)` | `shape.intersects(player.bounds())` |
| `Sound(...).play()` | `Audio.play_random_death_sound()`, `Audio.Music` |
| `app.getTextInput(...)` | `JOptionPane.showInputDialog(...)` |
| `opacity` 0-100 | Java uses alpha 0-255, `Colors.with_opacity()` converts |

## Naming
Variables and methods are in snake_case like your Python. Class names stay in PascalCase (`GameScreen`) because all of Java's own classes are named that way, and it makes types easy to spot. A few method names must stay in Java's style (`paintComponent`, `keyPressed`, `main`) because Java calls them by that exact name.
