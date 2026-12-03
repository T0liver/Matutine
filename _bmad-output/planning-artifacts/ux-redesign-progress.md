# Matutine redesign: progress log

The orchestrator updates this after every story. Status is `todo`, `in progress`, `blocked`, `done` or `skipped`. Notes carry spike findings and anything later stories need.

| # | Story | Model | Gate | Status | Commit | Notes |
|---|---|---|---|---|---|---|
| 1 | 1.1 Add the fonts and run the font spike | Sonnet 5.5 | | done | c6def32 | Font spike results. 1. Font support. All three static Schibsted Grotesk files (Regular, Medium, SemiBold) carry a GSUB `tnum` feature. By default the figures are proportional (the Regular digit advances range from 703 to 1252 units). With tnum every digit advances 1300 units. 2. Desktop (Skia, JVM): VERIFIED. A throwaway test measured "1111" and "0000" with Compose Paragraph at 15sp. Without the feature the widths differ. With `fontFeatureSettings = "tnum"` they are equal, for Regular, Medium and SemiBold. 3 tests passed. 3. wasmJs: VERIFIED in a real browser. A temporary harness in the Browser pane, built with wasmJsBrowserDevelopmentExecutableDistribution, measured text with rememberTextMeasurer after preloadFont resolved. Widths in px at 15sp were ones=32, zeros=58 without tnum (SemiBold ones=36) and 60 and 60 with tnum, for all three weights. So tnum is applied and Schibsted Grotesk renders. The `js` target uses the same CanvasKit text stack, but I did not run it separately. 4. Android: NOT observed on a device (the emulator belongs to the verifier). It is expected to work. Compose Android passes fontFeatureSettings to Paint.setFontFeatureSettings. The fonts are static TTFs with a real GSUB tnum, and Minikin applies it. The verifier or Story 1.14 should confirm it on the emulator. Add a row to the component gallery showing "1111 / 0000 / 1010" in the `time` role to prove it. The fallback in DESIGN.md (a fixed-width time column) is not needed on Desktop or the web. 5. Web preload API on Compose resources 1.12.2: `org.jetbrains.compose.resources.preloadFont(resource: FontResource, weight: FontWeight = Normal, style: FontStyle = Normal, variationSettings: FontVariation.Settings? = null): State<Font?>`. It is a @Composable marked @ExperimentalResourceApi (opt in with @OptIn(ExperimentalResourceApi::class)). It lives in the web source set (Resource.web.kt), so it compiles for both `js` and `wasmJs` and does not exist for Desktop or Android. I compiled it for both web targets. There are also preloadImageBitmap and preloadImageVector. The returned State is null until the bytes load. Plain Font(...) on the web returns a placeholder until the bytes load, which is what causes the fallback reflow. Story 2.8 should call preloadFont for the 6 files (newsreader medium and semibold, source_serif4_regular, schibsted regular, medium and semibold) from webMain or a web-only source set, and hold the first frame until every State.value is non-null. The preloadFont arguments must match the weights MatutineFonts registers, so they hit the same cache entry. A web-only helper cannot be called from commonMain, so the webApp entry point (main.kt) or a shared expect/actual hook has to do it. 6. Found along the way. Both existing Newsreader Medium and Source Serif files were variable fonts. A variable file registered at FontWeight.Medium without variationSettings renders its default instance, which is Regular 400. They are now static. See deviations 1 and 2 in the report. Existing newsreader_medium.ttf and source_serif4_regular.ttf were variable fonts and are now static (Medium had been drawing as Regular 400). Env: the Android SDK is at %LOCALAPPDATA%\Android\Sdk, so set ANDROID_HOME before .\gradlew.bat check. tnum verified on Desktop and wasm, not on Android; show tnum in the 1.14 gallery. |
| 2 | 1.2 Define the Frost colour tokens and the contrast test | Sonnet 5.5 | | done | 47c7fba | MatutineColors.kt, FrostLight, FrostDark, toColorScheme() and contrastRatio() are in ui/theme and not yet wired into MatutineTheme (1.7). toColorScheme() also sets surfaceBright and surfaceDim, which the DESIGN.md table lacks (light: bg and surf; dark: pop and bg). ContrastTest pins every pairs-table ratio to 0.006 and runs on all four targets. |
| 3 | 1.3 Build the type scale per width class | Sonnet 5.5 | | done | 1ce392a | MatutineType.kt has rememberMatutineType(widthClass), the pure internal buildMatutineType(...) and toTypography(), with 21 roles. The WidthClass enum is declared temporarily in MatutineType.kt because WidthClass.kt is a Story 1.6 file. Story 1.6 must move it to WidthClass.kt and delete it from MatutineType.kt. The section style is not uppercase (done at the call site, per spec). |
| 4 | 1.4 Add the spacing, shape and elevation tokens | Sonnet 5.5 | | done | 86f671d | Space, MatutineShapes (with .material) and Modifier.lift/pop(shape, shade) are in ui/theme. The derived sizes are pure functions (controlHeight(inputKind), fieldHeight(inputKind), gutter(widthClass), contentMaxWidth(widthClass)). lift and pop take shade explicitly until LocalMatutineColors exists (1.7), and zero-arg composable overloads should come with 1.6/1.7. InputKind is declared temporarily in MatutineSpacing.kt, so Story 1.6 must move it, with WidthClass, into WidthClass.kt. |
| 5 | 1.5 Add the motion tokens and reduced motion | Sonnet 5.5 | | done | 307e212 | MatutineMotion.kt has MatutineMotion.{fast,standard,glide,check,sweep} as MotionToken, LocalReducedMotion (default reads the platform), the composable tween(token) that returns snap() under reduced motion, and sweepSpec() for the loop, which callers must skip under reduced motion. Import hu.toliver.matutine.ui.theme.tween explicitly where androidx tween is also used. Story 1.7 provides LocalReducedMotion from prefersReducedMotion(). The 1.1s flash, 2.2s fade, 1.6s pulse and 1.1s spinner durations are not tokens yet. |
| 6 | 1.6 Detect the width class and input kind | Sonnet 5.5 | | done | | LocalWindowInfo.current.containerSize on Compose 1.12.2: Desktop reports the window content area in px (verified live in a real Window at density 1.5: 486, 686, 886 and 1266dp gave Compact, Medium, Expanded, Expanded-wide); wasmJs reports the canvas in px (verified live in the Browser pane: 375, 768, 1024 and 1300dp gave Compact/Touch, Medium/Touch, Expanded/Pointer, Expanded-wide/Pointer). The js target shares the CanvasKit stack and was not run separately. Android was not observed on a device; expected to work, confirm in the 1.14 emulator run, with BoxWithConstraints at the root as the fallback only if it differs. The first composition reports 0x0 on Desktop and web, so the first frame reads Compact. No BoxWithConstraints fallback is needed on Desktop or the web. WidthClass.kt has widthClassFor/isWideWindow, rememberWidthClass/rememberIsWide/rememberInputKind(widthClass), LocalWidthClass (default Compact) and LocalInputKind (default Touch); the WidthClass and InputKind enums moved there. Spike: containerSize reports the window (Desktop) and canvas (wasm) correctly, but is 0x0 on the first composition (first frame reads Compact); Android not observed, verify in 1.14. LocalMatutineColors is declared in Modifiers.kt with default FrostLight, so 1.7 must keep exactly one declaration and provide it. Place focusRing before the focusable modifier and minTouchTarget after the pressable one; the focus ring may show after a click on Desktop if Compose's input mode stays Keyboard, so check it in 1.14. |
| 7 | 1.7 Rebuild MatutineTheme with a compatibility shim | Sonnet 5.5 | | todo | | |
| 8 | 1.8 Offer Follow system, Light and Dark | Sonnet 5.5 | D5 | todo | | |
| 9 | 1.9 Draw the icon set | Sonnet 5.5 | D11 | todo | | |
| 10 | 1.10 Build buttons, key hints and shortcut tooltips | Sonnet 5.5 | | todo | | |
| 11 | 1.11 Build the text fields | Sonnet 5.5 | | todo | | |
| 12 | 1.12 Build the selection controls | Sonnet 5.5 | | todo | | |
| 13 | 1.13 Build the structure and feedback components | Sonnet 5.5 | | todo | | |
| 14 | 1.14 Add a component gallery | Sonnet 5.5 | | todo | | |
| 15 | 2.1 Build the shell, the bar and the footer | Sonnet 5.5 | D1 | todo | | |
| 16 | 2.2 Open secondary actions in a sheet or a menu | Sonnet 5.5 | | todo | | |
| 17 | 2.3 Add the key layer and the command field | Sonnet 5.5 | | todo | | |
| 18 | 2.4 Wire the theme setting and Android back | Sonnet 5.5 | D4 | todo | | |
| 19 | 2.5 Size the desktop window and draw the mark | Sonnet 5.5 | | todo | | |
| 20 | 2.6 Draw Android edge to edge with the mark | Sonnet 5.5 | | todo | | |
| 21 | 2.7 Restyle the web token gate and boot spinner | Sonnet 5.5 | | todo | | |
| 22 | 2.8 Preload fonts on the web and center the opening state | Sonnet 5.5 | | todo | | |
| 23 | 3.1 Put the front page on the shell | Composer 2.5 | D3 | todo | | |
| 24 | 3.2 Set the masthead, status line, notices and edition switcher | Composer 2.5 | | todo | | |
| 25 | 3.3 Design the loading and non-ready states | Composer 2.5 | | todo | | |
| 26 | 3.4 Set the briefing and the stories by rank | Composer 2.5 | | todo | | |
| 27 | 3.5 Set the calendar and the tasks | Composer 2.5 | | todo | | |
| 28 | 3.6 Add the story cursor and the front-page keys | Sonnet 5.5 | | todo | | |
| 29 | 3.7 Restyle light edit and the web front page | Composer 2.5 | D16 | todo | | |
| 30 | 4.1 Put the typewriter in its new frame | Composer 2.5 | | todo | | |
| 31 | 4.2 Style each line by its role and show the ranks | Sonnet 5.5 | | todo | | |
| 32 | 4.3 Move stories with Alt arrows | Sonnet 5.5 | | todo | | |
| 33 | 4.4 Keep the rank slots when the typewriter saves | Sonnet 5.5 | D8 | todo | | |
| 34 | 4.5 Discard changes back to the opening text | Sonnet 5.5 | D9 | todo | | |
| 35 | 5.1 Rebuild Interests with chips and saving as you go | Composer 2.5 | D6 | todo | | |
| 36 | 5.2 Preview the next lead and generate from Interests | Composer 2.5 | | todo | | |
| 37 | 5.3 Store own topics and day lines apart | Sonnet 5.5 | D7 | todo | | |
| 38 | 6.1 Group Settings and pin Generate | Composer 2.5 | D14 | todo | | |
| 39 | 6.2 List many feeds and calendar links | Sonnet 5.5 | D15 | todo | | |
| 40 | 6.3 Summarise interests in Settings | Composer 2.5 | | todo | | |
| 41 | 7.1 Group Admin and show its loading state | Composer 2.5 | | todo | | |
| 42 | 7.2 List the server's feeds as rows | Composer 2.5 | | todo | | |
| 43 | 8.1 Remove the old theme and dead code | Composer 2.5 | | todo | | |
| 44 | 8.2 Polish and verify the whole redesign | Sonnet 5.5 | | todo | | |
| 45 | 9.1 Check the architecture and store source entries | Sonnet 5.5 | D10 | todo | | |
| 46 | 9.2 Cap stories per source and break ties by date | Sonnet 5.5 | D10 | todo | | |
| 47 | 9.3 Serve source entries to the web Admin | Sonnet 5.5 | | todo | | |
| 48 | 9.4 Show weight, name, pause and status in Sources | Composer 2.5 | | todo | | |
| 49 | 9.5 Verify the Sources feature | Sonnet 5.5 | | todo | | |
