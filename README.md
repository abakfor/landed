# Landed

**Moving country gives you two lists. Everybody hands you the first one.**

The first list is paperwork: a visa account, a doctor, a bank, a council tax exemption, a
National Insurance number. It is long, it has deadlines, and getting it wrong is expensive.

The second list is people. Nobody hands you that one. You arrive, the paperwork fills the first
month, and one evening you notice you have spoken to three people in nine days and two of them
were cashiers. The advice for this is "put yourself out there", which is not advice.

Landed keeps both lists in one app, on a laptop and in a browser — one Kotlin codebase for both.

| | | |
|---|---|---|
| ![The journey](docs/journey.jpg) | ![A step](docs/step.jpg) | ![The ladder](docs/hellos.jpg) |
| **Journey** — your paperwork, pinned to the day you landed | **A step** — why it matters, what you need, how to do it, the official page | **Hellos** — five levels, and the points that come with them |
| ![A challenge](docs/challenge.jpg) | ![Letter Lens](docs/letter.jpg) | ![Ask](docs/ask.jpg) |
| **A challenge** — an if-then plan, and the two ratings | **Letter Lens** — a council tax bill, read offline | **Ask** — answered out of your own plan |

Screenshots are of the browser build, running in Chrome.

## The five tabs

| | |
|---|---|
| **Journey** | The paperwork for moving to the United Kingdom, pinned to the day you landed. Twenty-one steps are written; you see the sixteen that are yours, because a student and a worker do not have the same list. Each one carries the badge its deadline earns: `2 days late`, `today`, `21 Dec`, `when you can`, `unlocks with a job`. |
| **Hellos** | The second list. Five levels of small hellos, twenty in all, each level opening after two done on the one below. Every hello is rated twice — before and after. |
| **Letter Lens** | Paste an official letter. It comes back in plain words with the date that matters, the money it mentions, what to do, and the step in your plan it belongs to. It runs offline, on rules. |
| **Ask** | A guide that ships inside the app. It answers from what it has, answers *"what should I do next?"* out of your own plan, says so when it does not know, and never invents an answer about somebody's immigration status. |
| **Me** | Why you are here, when you arrived, how many hellos a week you are aiming for, where your data is, and what this app is not. |

## The part the app exists for

The Hellos ladder asks for two numbers around every hello: **how do you think it will go**, before,
and **how did it actually go**, after. Both on a five-point scale, both required.

That pairing is the feature. On its own, a hello teaches you nothing — you did it, it was fine,
the feeling that nearly stopped you is still there next time, undisturbed. What disturbs it is
your own arithmetic:

> **Your fear vs reality** — Across 7 hellos, things went 1.4 points better than you expected.

That sentence is built only from the person's own entries, it is theirs, and it is the one
argument the feeling cannot dismiss as being about other people. When the average goes the other
way, the app says that instead, and points *down* the ladder for a week rather than arguing with
somebody about their own fortnight. A tool that can only deliver good news is not measuring
anything.

The ladder is deliberately almost insulting at the bottom: *say thank you and smile at a cashier*,
ten points, and the hint says just look up and say "thanks". Nobody becomes different by deciding
to be. They get there by having done level one eleven times.

| | |
|---|---|
| **Levels** | 1 Smile & greet · 2 Small talk · 3 Ask & listen · 4 Show up · 5 Bring people together |
| **Points** | ten per level, so a level-4 hello is worth forty; fifty more for the one monthly challenge in each level; five for writing down what happened |
| **Titles** | Newcomer · Explorer (30) · Regular (90) · Connector (180) · Local (300) · Community builder (450) |

Repeating a challenge earns its points again. Only new challenges open the next level, but the
second hello to a cashier is the point of the thing, not a duplicate to be discounted.

Two rules exist to keep the thing survivable rather than motivating:

- **The weekly goal is the person's own**, one to seven, set in Me, and it defaults to two. An app
  that sets the target gets to decide you failed.
- **Never miss twice.** One quiet week does not undo a month of them — the week somebody goes quiet
  is usually the week they needed this most. Two in a row is a stop, not a slip, and the streak
  starts again.

## Every step answers the question underneath it

A checklist that says "register with a GP" and nothing else is a checklist you ignore. Each of the
twenty-one steps carries four things: **why it matters**, **what you need in your hand**, **how to
do it** in numbered steps, and **the official page** it came from, named and linked — gov.uk, the
NHS, HMRC. The app summarises; that page decides, and the step says so.

## Privacy is the architecture, not a setting

A person's visa route, the letters they cannot read, and the fact that greeting a neighbour
frightens them are not things to put on someone else's server.

So there is no server. Letter Lens is regular expressions and keyword counting, not a model — which
is why it works on a train with no signal, and why pasting a Home Office letter into it does not
send a Home Office letter anywhere. Ask is BM25 over answers compiled into the binary, with a
synonym table for what people actually type: *surgery* reaches the GP answer, *share code* reaches
the eVisa one. The whole of what the app remembers is one JSON file under `~/.landed` on a laptop,
or one `localStorage` key in a browser.

That choice costs something and the app says so on screen: Letter Lens can be wrong, nothing here
is legal or immigration advice, and anything that matters should be checked with a human adviser.

## Why this is one Kotlin Multiplatform project and not two apps

The entire app — the plan, the ladder, the letter rules, the guide, the state holder, and every
screen — is in `commonMain`. The per-platform surface is three functions:

```kotlin
internal expect fun loadLocal(key: String): String?
internal expect fun saveLocal(key: String, value: String)
internal expect fun todayEpochDay(): Long
```

That is the whole of it. Everything else that differs is the four lines that open a window
(`jvmMain`) or a canvas (`wasmJsMain`).

Two details worth the look:

- **The calendar is shared code.** Deadlines are what this app is *for*, so the date arithmetic is
  not borrowed per platform: `CalendarDay` is one value type using Hinnant's `days_from_civil`,
  and `CalendarDay.of` validates by round trip, so `31/02/2026` in a pasted letter never becomes a
  date. The same arithmetic produces the same badge on a laptop and in a browser.
- **The rules are pure, so they are testable.** `Journey`, `Ladder`, `HellosStatus`, `LetterLens`
  and `Guide` have no clock, no storage and no Compose in them; every one takes `today` as an
  argument. That is what the 72 tests test.

Android and iOS are the next targets and the shared code needs nothing for them but a fourth
`actual` of those three functions. Android is not in this repository yet for a specific reason:
Android Gradle Plugin 9 removed `BaseVariant`, which the Kotlin 2.5 Android plugin still calls,
and AGP 8 does not run on Gradle 9 — so the version set that makes the rest of this build work has
no Android target in it today. iOS needs a Mac with Xcode selected, which the machine this was
built on did not have.

## Running it

**You need:** JDK 21 and nothing else. The Gradle wrapper fetches Gradle 9.9.3 and the Kotlin
toolchain on the first run, so the first build takes a few minutes and every later one is seconds.
If `java -version` does not say 21, point `JAVA_HOME` at a JDK 21 before you start.

```bash
git clone https://github.com/abakfor/landed.git
cd landed
```

**Desktop (JVM)** — opens a window sized like a phone, because that is what this is:

```bash
./gradlew :composeApp:run
```

**Browser (Kotlin/Wasm)** — builds the Wasm binary and serves it; open the address it prints,
normally `http://localhost:8080`. Use a browser with WasmGC: Chrome 119+, Edge 119+, or Firefox
120+ with `javascript.options.wasm_gc` enabled.

```bash
./gradlew :composeApp:wasmJsBrowserDevelopmentRun
```

**The tests** — 72 of them, over the rules, with no clock and no storage involved:

```bash
./gradlew :composeApp:jvmTest
```

**A production browser bundle**, if you would rather serve it yourself:

```bash
./gradlew :composeApp:wasmJsBrowserDistribution
cd composeApp/build/dist/wasmJs/productionExecutable && python3 -m http.server 8099
```

Kotlin 2.5.0 · Compose Multiplatform 1.13.0 · Gradle 9.9.3 · JDK 21.

### Trying the key features in about three minutes

The app starts empty and asks you two questions. Everything below works offline, and nothing you
type leaves the machine.

1. **First run** — choose **Student**, then **About two weeks ago**. You land on Day 13 of a plan
   whose deadlines are counted from that date.
2. **Journey** — *Up next* shows the eVisa account 26 days late and enrolment 7 days late. Tap the
   **card** (not the tick box) to open a step: why it matters, what you need, numbered how-to, and
   the gov.uk page it came from. Tap a **tick box** to mark a step done; the stage rings above fill
   as you go.
3. **Hellos** — open *Say thank you and smile at a cashier*. Write an if-then plan, rate **2 Bad**
   before, **4 Good** after, add a note, and press **I did it**. You get `+15 points — You expected
   Bad, it was Good.` Do one more challenge and **level 2 unlocks**. The ladder then shows your
   fear measured against reality.
4. **Letters** — press **Try a sample**, then **Explain this letter**. A council tax bill comes
   back in plain words, with the deadline, the amounts, what to do, and a button to the step in
   your plan it belongs to. Paste any official letter of your own; it is read the same way.
5. **Ask** — press *What should I do next?* The answer is built from **your** plan, not from a
   canned reply. Then type something in your own words — *"I need a surgery near me"*, or
   *"where is my share code"* — to see the synonym table and BM25 ranking at work.
6. **Me** — switch the route to **Worker** and go back to Journey. The plan changes: the CAS and
   enrolment are gone, a right-to-work check and payroll have taken their place, and council tax
   is the version without the student exemption.

To start again from nothing, use **Me → Start over**, or delete `~/.landed` on a desktop, or clear
the site's `localStorage` in a browser.

## Layout

```
composeApp/src/
  commonMain/kotlin/landed/
    model/     CalendarDay · Journey · Hellos · LetterLens · Guide    the rules, pure
    data/      Store, and the three expect functions
    ui/        Theme · Parts · JourneyScreen · StepDetail · HellosScreen
               LetterScreen · AskScreen · MeScreen
    AppModel.kt, App.kt                                              one state holder, one tree
  commonTest/kotlin/landed/                                          72 tests over the rules
  jvmMain/    a window, and the JVM actuals
  wasmJsMain/ a canvas, and the browser actuals
```

Built to a written product document, by somebody who made this move themselves, for the
KotlinConf 2027 Kotlin Multiplatform contest.

## Licence

Apache 2.0 — see [LICENSE](LICENSE).
