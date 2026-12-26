# Changelog

All notable changes to the "Copy with inline issues" plugin will be documented in this file.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.4/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.2.15] - 2026-12-26

### Fixed

- Issues could land on the wrong line right after an edit. If you added or removed lines and copied before the IDE had analyzed the file again, issues below the edit were placed by their old position in the text, so their comments appeared under other lines and a copied selection could miss them. Issues now stay with the code they belong to.

## [1.2.14] - 2026-12-21

### Fixed

- Some inspection messages were copied with an unfilled placeholder. When the IDE had not yet highlighted the copied code, the plugin ran inspections itself, and their messages reached the clipboard as raw templates such as `Suspicious text #ref`, where the IDE would show `Suspicious text hello`. The placeholder is now replaced with the code the problem refers to, as in the editor.

## [1.2.13] - 2026-12-14

### Fixed

- A clean copy was reported as a warning. When the copied code had no issues, the "Copied with inline issues" notification appeared with the yellow warning style, as if something had gone wrong. A copy with no issues is a successful copy, so it now uses the same information style as any other copy.

## [1.2.12] - 2026-12-06

### Fixed

- Wrong file path in the header for files next to the project. "Copy file with inline issues" writes the file's project-relative path on the first line. A file outside the project, in a directory whose name starts with the project directory's name, was treated as if it were inside: with a project in `app`, a file in `app-backup/notes.txt` got the header `-backup/notes.txt`. Such files now keep their full path. Headers for files inside the project are unchanged.

## [1.2.11] - 2026-11-26

### Fixed

- Cancel did not stop the analysis. Pressing Cancel on the "Analyzing with inline issues" progress bar had no effect: the scan ran to the end and the result was still copied to the clipboard, replacing whatever was there. The scan ignored the cancel request. It now checks for it at each step and stops at once, leaving the clipboard untouched.

## [1.2.10] - 2026-09-15

### Fixed

- **Copy notification could overstate how many issues were inlined** — The count came from re-scanning the generated text for the literal pattern `ERROR:`, `WARNING:`, etc., so a source line that legitimately contained one of those words followed by a colon, such as a log statement, was counted as an inlined issue even though no comment was added for it. The count is now taken directly from the issues that were actually inlined while the text was built, so it can no longer diverge from what the comments show.

## [1.2.9] - 2026-09-03

### Fixed

- **Menu label differed from the label everywhere else** — Both actions rewrote their own label every time the menu opened, using a capitalisation that did not match the one declared for the plugin. The context menu therefore read "Copy with Inline Issues" while Find Action, Settings → Keymap and the shortcut list read "Copy with inline issues", so searching for the action by the name shown in the menu could fail to find it. The label is now declared in one place only.

## [1.2.8] - 2026-08-25

### Fixed

- **Errors sitting on the edge of a selection were dropped** — Parsers report faults such as an unclosed tag or a missing token as a zero-width position rather than as a span of text, and the test deciding whether an issue falls inside the copied region could never match a zero-width position on the region's boundary. Copying the exact line that carried such an error produced the code with no comment attached, even though copying the whole file reported it correctly, so the two actions disagreed about the same file. Zero-width positions are now matched by position and both actions agree. Whole-file output is unchanged, and across 628 file and range combinations diffed against the previous implementation no combination reported fewer issues than before.

## [1.2.7] - 2026-08-19

### Changed

- **Syntax-error scanning no longer depends on where the scan starts** — The scan derived its root element from the offset it was asked to begin at, so it silently did nothing whenever that lookup came back empty, which is what happens at and past the end of a file. It now walks the file directly. A second, bounded pass that re-inspected up to ten elements was also removed, after confirming it could only ever re-find elements the main walk already covers. Reported issues are unchanged for every range the plugin actually asks for: 51 file and range combinations were diffed against the previous implementation, and the only difference is that negative start offsets, which the plugin never produces, now behave sensibly instead of returning nothing.

## [1.2.6] - 2026-08-16

### Fixed

- **Large-selection confirmation dialog no longer runs inside a read action** — The prompt shown before copying a selection above 500 lines was wrapped in an explicit read action. A modal dialog pumps a nested event loop, and doing so while holding the read lock is a documented platform anti-pattern that can stall other IDE activity. The action already runs on the EDT with implicit read access and the dialog needs no read access at all, so the wrapper was removed. The prompt itself is unchanged.

## [1.2.5] - 2026-08-09

### Fixed

- **Copy could fail outright on a file edited while analysis was running** — Issue positions come from the IDE markup model and the PSI tree, and both can briefly describe a longer text than the document currently holds, for example when an edit lands while analysis is still in flight. Converting such a position to a line number threw `IndexOutOfBoundsException` from outside the guarded block, so the whole copy was aborted and nothing reached the clipboard. Out-of-range positions are now clamped into the document.

## [1.2.4] - 2026-07-31

### Fixed

- **Unterminated block comments** — Ten file types opened a block or template comment without ever emitting its closing delimiter, so everything after the inserted comment was swallowed by the reader. Affected `.md`, `.svg`, `.twig`, `.jinja`, `.j2`, `.hbs`, `.erb`, `.ejs`, `.ml`, and `.mli`. Markdown was the worst case: `<!-- ERROR: …` with no `-->` hid the entire remainder of the copied file in any renderer, defeating the point of pasting into an AI assistant.
- **Spurious comment terminator on CSS preprocessors** — SCSS resolved to the `// ` line-comment prefix but still received CSS's ` */` suffix, producing `// ERROR: message */`. The prefix and the suffix were chosen by two independent code paths, so any language ID merely *containing* `css`, `html`, or `xml` could inherit a mismatched terminator (XHTML, for example, produced `// ERROR: message -->`).
- **Wrong comment style when a language plugin is not installed** — The file-extension fallback deliberately omitted extensions whose language ID was already mapped, but that layer exists precisely for IDEs where the language plugin is absent. As a result `.py` and `.rb` emitted `// ` instead of `# `, `.css` emitted `// ` instead of `/* … */`, and `.sql` and `.lua` emitted `// ` instead of `-- `. Every language-ID entry now has a matching extension entry.

- **Extension-less file names** — `Dockerfile`, `Makefile`, `CMakeLists.txt`, `Gemfile`, `Rakefile`, `Jenkinsfile`, `.gitignore`, `.dockerignore`, `.editorconfig`, and `.env` now resolve to the correct comment style instead of falling through to `// `. These files have no extension, so the extension layer could never classify them.
- **Unreachable and duplicated mapping entries** — Removed the uppercase `"R"` key, which could never match because lookups are lowercased, and the duplicated `"v"` and `"vhd"` keys, which were silently shadowed.

### Changed

- **Comment delimiters are now inseparable pairs** — Opening and closing delimiters are stored together in a single `CommentStyle` value instead of being derived by two separate functions, so an opener can no longer be emitted without its closer. Language mapping tables moved to the companion object rather than being rebuilt for every action instance.

### Added

- **Broader language coverage** — `.fish`, `.pyi`, `.tfvars`, `.elm`, `.edn`, `.scm`, `.tex`, `.styl`, `.htm`, `.xhtml`, `.xsd`, `.xsl`, `.jinja2`, `.mustache`, and `.cljc`.

## [1.2.3] - 2026-05-17

### Removed

- **Empty stub XML files** — Deleted `java-support.xml`, `python-support.xml`, and `webstorm-support.xml`, along with the three optional `<depends>` declarations in `plugin.xml` that loaded them. The plugin never used any Java/Python/JavaScript-specific APIs, so these were dead weight that produced "Dependency not resolved" warnings in the plugin verifier.
- **Dead duplicate elements in `plugin.xml`** — Removed `<name>`, `<version>`, `<description>`, `<change-notes>`, and `<idea-version>` from the source `plugin.xml`. These are injected at build time by `patchPluginXml` from `gradle.properties`, `README.md`, and `CHANGELOG.md`, so the values in source had no runtime effect and were misleading (e.g. the source still listed `<version>1.1.3</version>`).

### Changed

- **README documents current behavior** — Marketplace description and GitHub README now reflect features added in 1.2.x: background threading, settings page, severity filter, copy notification, large-selection safety dialog, and expanded language coverage. Previously the listing described 1.1.x behavior only.

## [1.2.2] - 2026-04-26

### Added

- **Copy notification** — After copying, a toast shows how many lines were copied and how many issues were inlined. Notification type adapts to issue count (information when issues found, warning when none found).
- **Large-file safety check** — When the selection exceeds 500 lines, a confirmation dialog warns that inspection may cause brief UI lag and lets you cancel before the operation starts. Silently skipped in unit tests.
- **Robust language matching** — Comment-prefix selection now uses a layered approach (exact language ID → file extension → restricted substring → default). This fixes incorrect comment styles for files whose IntelliJ language ID doesn't match the plugin's substring list (e.g. `.cs` files, `.h` headers, Jinja templates, Rust files).

## [1.2.1] - 2026-04-26

### Fixed

- **Crash on settings load** — Fixed `IllegalStateException: Cannot resolve $PRODUCT_WORKSPACE_FILE$` thrown when the plugin tried to access settings from an application-level service. Settings are now stored in a dedicated `copyWithInlineIssues.xml` file under the IDE config directory.
- **Reintroduced deprecated API** — Restored `ApplicationManager.getApplication().runReadAction(Computable)` in both copy actions, replacing the deprecated `ReadAction.compute(ThrowableComputable)` that was accidentally reintroduced in 1.2.0 (originally fixed in 1.1.2).
- **Higher idle resource usage** — Programmatic `LocalInspectionTool` execution is now skipped when the IDE Daemon has already produced highlights for the requested range. This avoids re-running up to five inspections on every copy when the cached results are already available, restoring v1.1.x-level resource usage on already-analyzed files.

## [1.2.0] - 2026-04-26

### Added

- **Settings page** — New "Copy with Inline Issues" settings in Preferences → Tools. Configure which severity levels to include (errors, warnings, weak warnings, info), comment-incompatible language fallback behavior, and notification preference.
- **Background task with progress indicator** — Problem detection now runs off the EDT in a background thread with a status-bar progress indicator. The IDE stays responsive even for large files.
- **Per-line dedup** — Issues are now deduplicated within each line rather than globally, so the same error type on different lines is correctly reported for each occurrence.

### Changed

- **Faster performance** — Problem detection now runs ONCE per file and buckets results by line number, instead of re-running all three detection methods for every line. This gives a ~Nx speedup for N-line files.
- **Detection runs in background** — Both "Copy with inline issues" (editor selection) and "Copy file with inline issues" (project tree) actions now queue detection in a cancellable background task with progress indication.

### Fixed

- **EDT freeze eliminated** — Previously, large file selections could freeze the IDE. Now the detection runs asynchronously with a status-bar progress indicator.

## [1.1.3]

### Changed

- **Improved README** - Rewrote plugin description and README in simple, clear English for better readability; removed duplicate section, fixed Before/After example to match actual plugin output, added PHP and Dockerfile to the supported languages table

## [1.1.2]

### Fixed

- **Deprecated API fix** - Replaced deprecated `ReadAction.compute(ThrowableComputable)` with `ApplicationManager.getApplication().runReadAction(Computable)` in `ProblemDetectionService.runInspectionsOnRange()` to resolve plugin verifier compatibility warning across all supported IDE builds (242–272)

## [1.1.1]

### Fixed

- **Deprecated API migration** - Replaced deprecated `runReadAction(Function0)` Kotlin extension with `ReadAction.compute(ThrowableComputable)` in `ProblemDetectionService.runInspectionsOnRange()` to resolve plugin verifier compatibility warning with IntelliJ Platform 261+

## [1.1.0]

### Changed

- **Renamed to "Copy with inline issues for AI"** - Better discoverability in the marketplace for users looking for AI-powered coding tools
- **Improved plugin description** - Clear before/after code example, step-by-step usage guide, and supported languages table
- **Updated README** - Redesigned GitHub page with better onboarding, fixed incorrect marketplace links, added demo GIF placeholder

## [1.0.9]

### Fixed

- **Deprecated API fix** - Replaced deprecated `HighlightSeverity.INFORMATION` with `HighlightSeverity.TEXT_ATTRIBUTES` to resolve the remaining deprecated API warning with IntelliJ Platform 261+

## [1.0.8]

### Fixed

- **Deprecated API migration** - Replaced deprecated `ReadAction.compute(ThrowableComputable)` with `runReadAction` to resolve compatibility warning with IntelliJ Platform 261+
- **Change notes not displayed** - Fixed build configuration that caused "What's New" section to always be empty in IDE plugin settings
- **Cleaned up plugin description** - Removed emoji icons from plugin description, changelog, and README for a cleaner presentation

## [1.0.7] - 2025-12-15

### Changed

- **Extended IDE compatibility** - Updated compatibility range to support IDE builds up to 272.* (through 2027.2)
- **2025.3 Support** - Now compatible with WebStorm 2025.3, IntelliJ IDEA 2025.3, and all other JetBrains IDEs version 2025.3
- **Improved plugin description** - Simplified and clarified the plugin description for better readability

### Technical

- Updated `pluginUntilBuild` from 252.* to 272.* in gradle.properties
- Streamlined README.md and plugin.xml descriptions for better user experience
- Ensures compatibility with IDE versions 2024.2 through 2027.2

## [1.0.6] - 2025-01-19

### Fixed

- **Deprecated API updates** - Replaced deprecated `AnActionEvent.getRequiredData()` calls with modern `getData()` API
- **Enhanced null safety** - Added explicit null checks for improved error handling and compatibility
- **Future-proofing** - Eliminated "scheduled for removal" API warnings in IntelliJ Platform 252+

### Technical

- Updated `CopyWithInlineIssues.kt` to use `getData()` with null safety
- Updated `CopyFileWithInlineIssues.kt` to use `getData()` with null safety
- Maintained identical functionality while improving API compatibility

## [1.0.5] - 2025-01-18

### Changed

- **Complete name consistency** - Updated all references from "Copy File with Problems" to "Copy with inline issues" across the entire project
- **Fixed marketplace display** - Plugin now correctly shows as "Copy with inline issues" in JetBrains Marketplace
- **Updated documentation** - All installation instructions and references use the new name consistently
- **Code cleanup** - Consistent naming throughout codebase, configuration files, and action classes

## [1.0.4] - 2025-01-18

### Changed

- **Plugin name** updated from "Copy File with Problems" to "Copy with inline issues"
- **Plugin description** updated to reflect new branding
- **Version bumped** to 1.0.4 across all configuration files
- **Documentation** updated to reflect new plugin name

### Technical

- Added CLAUDE.md for development guidance and Claude Code integration
- Updated GitHub Actions workflow with proper token usage
- **Automatic deployment** - Added automated plugin publishing to JetBrains Marketplace
- Improved build documentation and distribution paths

## [1.0.0] - 2025-01-13

### Added

- **Copy With Problems** action for selected text in the editor
- **Copy File With Inline Issues** action for entire files in a project tree
- Comprehensive error detection system with multiple detection methods:
  - PSI syntax error detection
  - Editor markup highlight analysis
  - IntelliJ inspection system integration
  - PsiReference resolution for unresolved symbols
- **Java-specific validations:**
  - Split identifier detection (e.g., "cacheM anager" -> "cacheManager")
  - Method declaration validation
  - Annotation placement verification
- **YAML-specific validations:**
  - Block mapping error detection ("Invalid child element in a block mapping")
  - Indentation validation
  - Tab usage detection
  - Special character warnings
- **Smart file headers:**
  - Selected text: Shows filename only
  - Full file: Shows a relative path from the project root
- **Context menu integration:**
  - Editor popup menu for selected text
  - Project view popup menu for files
- **Multi-language support** for all file types
- Custom icons for both actions

### Technical Features

- Multiple error detection strategies for comprehensive coverage
- Relative path calculation from the project root
- Distinct severity levels (ERROR, WARNING, INFO)
- Pattern-based validation for common syntax issues
- Integration with IntelliJ's inspection profile system

### Use Cases

- Code reviews with complete error context
- Bug reporting with precise error information
- Team collaboration without losing IDE context
- Documentation of known issues
- Stack Overflow posts with comprehensive context

### Requirements

- IntelliJ IDEA 2024.2+ (Build 242+)
- Compatible with all IntelliJ-based IDEs

[Unreleased]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.2.15...HEAD
[1.2.15]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.2.14...v1.2.15
[1.2.14]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.2.13...v1.2.14
[1.2.13]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.2.12...v1.2.13
[1.2.12]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.2.11...v1.2.12
[1.2.11]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.2.10...v1.2.11
[1.2.10]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.2.9...v1.2.10
[1.2.9]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.2.8...v1.2.9
[1.2.8]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.2.7...v1.2.8
[1.2.7]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.2.6...v1.2.7
[1.2.6]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.2.5...v1.2.6
[1.2.5]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.2.4...v1.2.5
[1.2.4]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.2.3...v1.2.4
[1.2.3]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.2.2...v1.2.3
[1.2.2]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.2.1...v1.2.2
[1.2.1]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.2.0...v1.2.1
[1.2.0]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.1.3...v1.2.0
[1.1.3]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.1.2...v1.1.3
[1.1.2]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.1.1...v1.1.2
[1.1.1]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.1.0...v1.1.1
[1.1.0]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.0.9...v1.1.0
[1.0.9]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.0.8...v1.0.9
[1.0.8]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.0.7...v1.0.8
[1.0.7]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.0.6...v1.0.7
[1.0.6]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.0.5...v1.0.6
[1.0.5]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.0.4...v1.0.5
[1.0.4]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/compare/v1.0.0...v1.0.4
[1.0.0]: https://github.com/Israel-Kli/jetbrains-plugin-copy-with-inline-issues/commits/v1.0.0
