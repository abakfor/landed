# Landed

**Moving country gives you two lists. Everybody hands you the first one.**

The first list is paperwork: a visa account, a doctor, a bank, a council tax exemption, a
National Insurance number. It is long, it has deadlines, and getting it wrong is expensive.

The second list is people. Nobody hands you that one. You arrive, the paperwork fills the first
month, and one evening you notice you have spoken to three people in nine days and two of them
were cashiers. The advice for this is "put yourself out there", which is not advice.

Landed keeps both lists in one app, on your phone, on your laptop, in a browser — one Kotlin
codebase for all of them.

## The four tabs

| | |
|---|---|
| **Journey** | Sixteen steps of the student route into the United Kingdom, pinned to the day you landed. Each one carries the badge its deadline earns: `2 days late`, `today`, `18 Dec`, `unlocks with a job`. Up next is sorted so the thing you can still miss is at the top. |
| **Hellos** | The second list. A ladder of small hellos, three levels, each opening after two done on the one below. Every hello is rated twice — before and after. |
| **Letter Lens** | Paste an official letter. It comes back in plain words with the date that matters, the money it mentions, what to do, and the step in your plan it belongs to. It runs offline, on rules. |
| **Ask** | A guide that ships inside the app. It answers from what it has, says so when it cannot, and never invents an answer about somebody's immigration status. |

## The part the app exists for

The Hellos ladder asks for two numbers around every hello: **how do you think it will go**, before,
and **how did it actually go**, after. Both on a five-point scale, both required.

That pairing is the feature. On its own, a hello teaches you nothing — you did it, it was fine,
the feeling that nearly stopped you is still there next time, undisturbed. What disturbs it is
your own arithmetic:

> **Your fear vs reality** — Across 7 hellos, things went 1.4 points better than you expected.

That sentence is built only from the person's own entries, it is theirs, and it is the one
argument the feeling cannot dismiss as being about other people. When the average goes the other
way, the app says that instead — a tool that can only deliver good news is not measuring anything.

The ladder is deliberately almost insulting at the bottom: *say thank you and smile at a cashier*,
10 points, and the hint says just look up and say "thanks". Nobody becomes different by deciding
to be. They get there by having done level one eleven times.

Points land once per challenge, so the ladder stays a route rather than a grind. Repeats are still
logged, because repeats are what a week and a streak are made of.

## Privacy is the architecture, not a setting

A person's visa route, the letters they cannot read, and the fact that greeting a neighbour
frightens them are not things to put on someone else's server.

So there is no server. Letter Lens is regular expressions and keyword counting, not a model — which
is why it works on a train with no signal, and why pasting a Home Office letter into it does not
send a Home Office letter anywhere. Ask is a search over answers compiled into the binary. The
whole of what the app remembers is one JSON file under `~/.landed` on a laptop, or one
`localStorage` key in a browser.

That choice costs something and the app says so on screen: Letter Lens can be wrong, and it tells
you to check anything that matters with a human adviser.

## Why this is one Kotlin Multiplatform project and not three apps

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
  date. The same arithmetic produces the same badge on a phone, a laptop and in a browser.
- **The rules are pure, so they are testable.** `Journey`, `Ladder`, `HellosStatus`, `LetterLens`
  and `Guide` have no clock, no storage and no Compose in them; every one takes `today` as an
  argument. That is what the 52 tests test.

## Running it

```
./gradlew :composeApp:run                              # desktop
./gradlew :composeApp:wasmJsBrowserDevelopmentRun       # browser, localhost:8080
./gradlew :composeApp:jvmTest                           # 52 tests
```

## Layout

```
composeApp/src/
  commonMain/kotlin/landed/
    model/     CalendarDay · Journey · Hellos · LetterLens · Guide    the rules, pure
    data/      Store, and the three expect functions
    ui/        Theme · Parts · JourneyScreen · HellosScreen · LetterScreen · AskScreen
    AppModel.kt, App.kt                                              one state holder, one tree
  commonTest/kotlin/landed/                                          52 tests over the rules
  jvmMain/    a window, and the JVM actuals
  wasmJsMain/ a canvas, and the browser actuals
```

Built for the KotlinConf 2027 Kotlin Multiplatform contest.
