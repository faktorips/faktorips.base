# Documentation screenshots of the Faktor-IPS Eclipse plug-ins

SWTBot tests that walk through the tutorial (German and English) step by step as a reader would do it and save
a screenshot wherever the tutorial has an image: part 1 "Modeling and product configuration", part 2 "Use of tables and
formulas" and part 3 "Validation" (the chapters are listed in `Chapters.java`). The same tests run
nightly on Linux as UI regression test: if a tutorial step is no longer possible, the test fails.

Plan, decisions and background: FIPS-15845 (spike), FIPS-15846 (implementation). The Jenkins job that
takes the real images on Windows and uploads changed ones to `faktorips.tutorial.asciidoc` is
`.ci/docScreenshots.Jenkinsfile`.

The module is only part of the reactor in the profile `doc-screenshots`. The review and CI builds therefore compile it separately with `mvn test-compile -P doc-screenshots` (no UI tests); the tests run in the nightly build and the docScreenshots job. It runs Eclipse 2026-03 (the baseline of
Faktor-IPS 27.1) twice, with `-nl de` and `-nl en`. Like the tutorial says, Eclipse stays English (the Babel language packs of the
target are not used by the test run, checked on the images) and only Faktor-IPS is translated. Faktor-IPS comes from the reactor, SWTBot
from the Eclipse targets (they contain SWTBot).

## Running

The tests generate the tutorial projects with the archetype and the Maven plug-in from the local
repository, so the build has to `install`:

```sh
mvn install -P doc-screenshots -DskipTests -Drevapi.skip=true -Dtarget-platform=eclipse-2026-03 \
    -pl :org.faktorips.doc.screenshots,:org.faktorips.feature,:org.faktorips.feature.nls1,:org.faktorips.m2e.feature,:org.faktorips.groovy.feature,:org.faktorips.groovy.feature.nls1 -am
```

(Without `-pl`, the whole reactor is built. `-DskipTests` does not skip these tests, they are controlled by
`-Ddocscreenshots.skip=true`.)

Useful properties:

* `-Dtutorial.dir=C:\tutorial` - where the projects are generated. The path is visible in the image of the Maven
  import, so use the path the tutorial shows. The build **deletes** `<tutorial.dir>/Hausratmodell` and
  `<tutorial.dir>/HomeModel` before generating them.
* `-Ddocscreenshots.window=1280x1000` - size of the workbench window.
* `-Ddocscreenshots.skipEnglish=true` - only the German run, for writing a new chapter.
* `-Ddocscreenshots.from=TestCaseScreenshots` - start at this chapter. A complete run saves the projects after every chapter in
  `target/<language>/snapshots`; this run restores the snapshot of the chapter before and skips the chapters before (see
  `Snapshots`; preferences and open editors are not part of a snapshot).
* `-Ddocscreenshots.timeoutFactor=2` - multiplies all timeouts and pauses, for a slow node (parameter `TIMEOUT_FACTOR`
  of the Jenkins job). The base values are all in `Timing.java`, no step has a number of its own.
* `-Ddocscreenshots.verify=false` - switch off the check that the screen copy shows our window.

## Results

| | Location (below `target/`) |
|---|---|
| Images | `doc-screenshots/tutorial/<images folder>/<name>.png` - the layout of `faktorips.tutorial.asciidoc/src/main/jbake/assets/images/content/` |
| Test reports | `{de,en}/surefire-reports/` |
| Screenshot on failure | `error-screenshots-{de,en}/` |
| Eclipse log | `{de,en}/workspace/.metadata/.log` |

## Prerequisites for real documentation images

* JDK 21, Maven 3.9.9+.
* **A real, unlocked desktop session.** The screenshots are copied from the screen. A Jenkins agent running as
  a Windows service (session 0) produces empty images.
* For the "Windows look": display scaling **100 %**, default light theme. Do not touch mouse and keyboard while
  the tests run, focus changes end up in the images.
* The test brings its window to the front before each screenshot and fails if the copied pixels do not match what
  the window renders itself (another window in front, locked desktop).
* If your `settings.xml` mirrors `*` to our Nexus, nothing else is needed for SWTBot (it is downloaded from
  `download.eclipse.org`).

## Running on Linux

Works on any X display, e.g. a nested or virtual one:

```sh
Xvfb :99 -screen 0 1400x1100x24 &     # or Xephyr :99 -screen 1400x1100 -ac &
DISPLAY=:99 mvn install -P doc-screenshots ...
```

Without a window manager there are no title bars in the images - irrelevant for the regression test, but the
reason to take the real images on Windows.

## Writing steps

* A chapter is a class `...Screenshots extends ChapterScreenshots`, with one method per step of the
  tutorial text. The chapters run in the order of the constants in `Chapters.java` (`@Order(Chapters.X)` on the class,
  the numbers have gaps for new chapters), the steps of a chapter by `@Order` on the methods. A chapter continues where
  the one before ended. The base class has the steps of a reader as methods: `openWizardFromToolbar`, `enter`, `next`, `finish`,
  `ok`, `cancel`, `newPart`, `editPart`, `save`, `node`, `importMavenProject`, `createPolicyCmptType`,
  `createProductCmpt`, ... Use and extend them instead of repeating widget lookups.
* Find Faktor-IPS widgets via `Texts.plugin(...)` / `Texts.message(...)` (reads `plugin.properties` / the NLS
  classes of the running language), never with hard-coded German or English texts. Eclipse/m2e texts (`File`,
  `Import...`, `Finish`) are English in both runs.
* No literal timeouts or pauses: use `Timing` (`Timing.settle()`, `Timing.NETWORK_TIMEOUT_MS`, ...). A step the UI
  sometimes does not take over is repeated with `retry(...)`, a different SWTBot timeout is set with `withTimeout(...)`;
  `enter(...)` and `enterInEditor(...)` do that for fields.
* Wizards validate asynchronously: `next`/`finish` wait until the button is enabled, and a screenshot is taken after
  `waitUntilEnabled(...)`.
* Images that are not plain UI states (drag and drop in progress) are created in the model (see `linkCoverage`) or stay manual.

### Names of the tutorial: `TutorialLanguage`

The German and the English tutorial use different names (project, classes, attributes, products, ...). Every name is a method
of `TutorialLanguage` with the German and the English name side by side (`choose("plz", "zipcode")`); a name that changes in the
tutorial is changed in this one line. Do not put `if (language == DE)` into a chapter and do not index arrays: add
a method with a speaking name, or a `record` for a group of values (`EnumValue`, `ValidationRule`, `RatingDistrictRow`).

### Images: `DocImage`

An image is one line in `TutorialLanguage.DocImage`: the part of the tutorial (it gives the folder), the file name (without
`.png`) in the German and in the English tutorial. The English name is `null` if the English tutorial has no such image; the
step is still done, but nothing is saved. `TutorialImagesScreenshots` fails if an image has a German name only without being
listed there on purpose, so a new image can not be forgotten for one language.

`.ci/doc-screenshots/check_image_references.py` compares the generated images with the images the tutorial pages use: it
reports generated images that no page uses (renamed in the tutorial?), and lists the images of the automated parts that are
not generated yet (taken by hand, or the next to automate).

### Source code of the reader: `Template`

The code the reader types into the generated Java classes is a text block with `${name}` placeholders, indented with four spaces
(`Template` turns them into tabs, as the generator indents the classes with tabs). Names and comments that differ between the
languages come from `TutorialLanguage`, a variable name or comment that differs only in this snippet is `language.choose(de, en)`:

```java
Sources.implementMethod(language, coverage, "public void " + computeBase + "()", Template.of("""
        ${rateTable} ${table} = get${RateTableUsage}();
        if (${table} == null) {
            return;
        }
        """)
        .with("rateTable", language.rateTableName())
        .with("table", language.choose("tabelle", "table"))
        .with("RateTableUsage", Widgets.capitalize(language.rateTableUsage())));
```

A placeholder without a value and a value without a placeholder fail the test. Copy the code from the tutorial text, so
the project ends up with the code the tutorial shows.

### Modules

The module `org.faktorips.doc.screenshots.installation` has an Eclipse without Faktor-IPS for the image of the
installation. The helper classes both modules need (`ChapterScreenshots`, `Widgets`, `Timing`, `TutorialLanguage`, ... everything that does not need
Faktor-IPS) are in the bundle `org.faktorips.doc.screenshots.common`. The two modules use the
same display, so they must not run in parallel: the reactor order is forced by a dependency.
