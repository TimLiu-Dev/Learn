#!/usr/bin/env python3
"""
Unified 2027 Senior iOS Curriculum Builder (8 Phases, 71 Units)
Reorders all 67 existing lessons + 4 new Senior lessons into a zero-inversion sequence,
applies WWDC26 / Swift 6.4 upgrades, overhauls weak exercises, balances all 142 quizzes,
and synchronizes lessons/, exercises/, index.html, MASTER_PLAN.md, and reference/*.html.
"""

import copy
import glob
import html as html_lib
import os
import re
import shutil
import sys

WORKSPACE_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SCRIPTS_DIR = os.path.dirname(os.path.abspath(__file__))
LEGACY_DIR = os.path.join(SCRIPTS_DIR, "legacy_data")

sys.path = [SCRIPTS_DIR, LEGACY_DIR, WORKSPACE_ROOT] + [
    p for p in sys.path if p not in (SCRIPTS_DIR, LEGACY_DIR, WORKSPACE_ROOT)
]

from build_template import render_lesson_html
from new_lessons_2027 import NEW_LESSONS_2027
from quiz_normalizer import normalize_all_quizzes
from upgrades_2027 import apply_upgrades_to_lesson

from data_phase1 import PHASE1_LESSONS
from data_phase2_combined import ALL_PHASE2
from data_phase3_combined import ALL_PHASE3
from data_phase4 import PHASE4_LESSONS
from data_phase4_part2 import PHASE4_PART2
from data_phase5 import PHASE5_LESSONS
from data_phase6 import PHASE6_LESSONS
from data_phase7_and_8 import PHASE7_AND_8_LESSONS
from data_phase8_frontier import PHASE8_FRONTIER_LESSONS
from data_phase9_swiftui_mastery import PHASE9_SWIFTUI_LESSONS


UNIFIED_PHASES_2027 = [
    {
        "num": 1,
        "title": "Phase 1: Xcode 27 Anatomy, Swift 6.4 Compiler & Memory Internals",
        "subtitle": "Xcode 27 & simctl, Value Semantics, CoW, ARC, ~Copyable/Span, Witness Tables, Macros & @resultBuilder",
        "badge": "11 Lessons Available",
        "cheatsheet_url": "../reference/swift-syntax-cheatsheet.html",
        "cheatsheet_title": "Swift Syntax & Memory Cheatsheet",
        "stems": [
            "xcode27-anatomy-spm-and-simctl",
            "swift-types-and-mutability",
            "value-vs-reference-types",
            "arc-and-memory-safety",
            "noncopyable-types-inlinearray-and-span",
            "enums-and-pattern-matching",
            "protocol-oriented-programming",
            "closures-and-error-handling",
            "generics-and-metaprogramming",
            "property-wrappers-and-macros",
            "result-builders-and-viewbuilder",
        ],
    },
    {
        "num": 2,
        "title": "Phase 2: Swift 6.4 Concurrency, Approachable Isolation & Networking",
        "subtitle": "Tasks, Actors, Strict Sendable, SE-0461 Approachable Concurrency & Mutex, Combine, URLSession & Streaming/WebSockets",
        "badge": "12 Lessons Available",
        "cheatsheet_url": "../reference/swift-concurrency-cheatsheet.html",
        "cheatsheet_title": "Swift Concurrency & Networking Cheatsheet",
        "stems": [
            "concurrency-fundamentals",
            "structured-concurrency",
            "async-stream",
            "actors-and-thread-safety",
            "global-actors-and-mainactor",
            "swift6-strict-concurrency-and-sendable",
            "swift62-approachable-concurrency-and-mutex",
            "combine-essentials-and-async",
            "production-urlsession",
            "robust-codable-architecture",
            "enterprise-network-layer",
            "streaming-websockets-background-urlsession",
        ],
    },
    {
        "num": 3,
        "title": "Phase 3: High-Performance SwiftUI, Liquid Glass, Graphics & UIKit",
        "subtitle": "AttributeGraph, @Observable & SE-0475, #Preview/DocC, Custom Layout, ScrollView, Universal Links, Liquid Glass, Charts, ImageIO & UIKit",
        "badge": "16 Lessons Available",
        "cheatsheet_url": "../reference/swiftui-architecture-cheatsheet.html",
        "cheatsheet_title": "SwiftUI & UI Architecture Cheatsheet",
        "stems": [
            "swiftui-render-tree",
            "modern-state-management",
            "observation-framework",
            "docc-previews-and-swiftui-inspector",
            "layout-mastery-and-custom-layouts",
            "scrollview-performance-and-preferencekey",
            "type-safe-navigation",
            "universal-links-associated-domains-and-app-clips",
            "adaptive-navigation-transitions-and-drag-drop",
            "design-systems-and-viewmodifiers",
            "liquid-glass-animations-and-localization",
            "animations-and-microinteractions",
            "swift-charts-canvas-and-timelineview",
            "image-pipeline-downsampling-and-jetsam-defense",
            "uikit-core-architecture",
            "uikit-interoperability",
        ],
    },
    {
        "num": 4,
        "title": "Phase 4: Sandbox Security, Persistence (SwiftData / SQLite / Core Data) & Sync",
        "subtitle": "FileProtection, Keychain, CryptoKit, SwiftData (iOS 27 Observers), SQLite3/GRDB, Core Data, Vector Clocks & CKSyncEngine",
        "badge": "8 Lessons Available",
        "cheatsheet_url": "../reference/persistence-and-storage-cheatsheet.html",
        "cheatsheet_title": "Persistence & Security Cheatsheet",
        "stems": [
            "filesystem-data-protection-and-sqlite",
            "lightweight-storage-and-keychain",
            "app-security-and-cryptokit",
            "swiftdata-fundamentals",
            "advanced-swiftdata-and-migrations",
            "core-data-enterprise-essentials",
            "offline-first-sync-architecture",
            "cloudkit-and-cksyncengine",
        ],
    },
    {
        "num": 5,
        "title": "Phase 5: Modular Enterprise Architecture, TCA, Binary SDKs & Obj-C",
        "subtitle": "Clean Architecture & UDF, TCA Trade-Offs, Scoped DI, Multi-Package SPM (Swift Build), XCFrameworks, Obj-C/@c & dyld4 Launch",
        "badge": "7 Lessons Available",
        "cheatsheet_url": "../reference/architecture-and-modularization-cheatsheet.html",
        "cheatsheet_title": "Architecture & Modularization Cheatsheet",
        "stems": [
            "enterprise-clean-architecture-and-udf",
            "tca-and-modern-state-architectures",
            "scalable-dependency-injection",
            "multi-package-spm-modularization",
            "xcframeworks-and-binary-distribution",
            "objc-interop-and-runtime-bridging",
            "schemes-xcconfig-and-launch-time",
        ],
    },
    {
        "num": 6,
        "title": "Phase 6: Testing, Quality Gates, LLDB, Instruments & Telemetry",
        "subtitle": "Swift Testing (@Test/#expect), Sendable Spies, XCUITest/Snapshots, swift-format/.xctestplan, LLDB, Instruments & MetricKit/OSLog",
        "badge": "7 Lessons Available",
        "cheatsheet_url": "../reference/profiling-and-testing-cheatsheet.html",
        "cheatsheet_title": "Profiling & Testing Cheatsheet",
        "stems": [
            "modern-swift-testing-framework",
            "test-doubles-and-viewmodel-tests",
            "ui-testing-and-snapshot-testing",
            "code-quality-linting-and-test-plans",
            "advanced-lldb-and-view-debugging",
            "instruments-profiling-leaks-and-time",
            "metrickit-and-unified-logging",
        ],
    },
    {
        "num": 7,
        "title": "Phase 7: Apple Intelligence, Ecosystem, Monetization & Release DevOps",
        "subtitle": "HIG & PrivacyInfo, BGTaskScheduler/APNs, WidgetKit, AppIntents, FoundationModels & Evaluations, StoreKit 2/Passkeys, Signing & CI/CD",
        "badge": "9 Lessons Available",
        "cheatsheet_url": "../reference/release-and-ecosystem-cheatsheet.html",
        "cheatsheet_title": "Release & Ecosystem Cheatsheet",
        "stems": [
            "apple-hig-accessibility-and-privacy",
            "background-tasks-and-push-notifications",
            "app-extensions-and-widgetkit",
            "appintents-and-system-intelligence",
            "foundation-models-and-coreml",
            "storekit2-and-passkeys",
            "provisioning-certificates-and-code-signing",
            "cicd-pipelines-and-release-automation",
            "xcode-cloud-and-release-engineering",
        ],
    },
    {
        "num": 8,
        "title": "Phase 8: Capstone Portfolio Project ('PulseFlow Enterprise')",
        "subtitle": "End-to-End 2027 Multi-Package Swift 6 SPM Workspace (capstone/PulseFlowEnterprise) & Coordinator Verification",
        "badge": "Capstone Available",
        "cheatsheet_url": "../reference/2027-frontier-cheatsheet.html",
        "cheatsheet_title": "2027 Frontier Cheatsheet",
        "stems": [
            "capstone-portfolio-blueprint",
        ],
    },
]


def collect_source_lessons() -> dict[str, dict]:
    raw_existing = (
        PHASE1_LESSONS
        + ALL_PHASE2
        + ALL_PHASE3
        + PHASE4_LESSONS
        + PHASE4_PART2
        + PHASE5_LESSONS
        + PHASE6_LESSONS
        + PHASE7_AND_8_LESSONS
        + PHASE8_FRONTIER_LESSONS
        + PHASE9_SWIFTUI_LESSONS
    )
    by_stem: dict[str, dict] = {}
    for item in raw_existing:
        stem = item["slug"][5:]
        by_stem[stem] = copy.deepcopy(item)
    for stem, item in NEW_LESSONS_2027.items():
        by_stem[stem] = copy.deepcopy(item)
    return by_stem


def build_ordered_lessons() -> list[dict]:
    by_stem = collect_source_lessons()
    ordered: list[dict] = []
    seen_stems: set[str] = set()

    global_idx = 0
    for phase in UNIFIED_PHASES_2027:
        p_num = phase["num"]
        p_title = phase["title"]
        for local_idx, stem in enumerate(phase["stems"], start=1):
            if stem not in by_stem:
                raise KeyError(f"Missing lesson stem: {stem}")
            seen_stems.add(stem)
            global_idx += 1
            lesson = by_stem[stem]
            lesson["stem"] = stem
            lesson["id"] = f"{global_idx:04d}"
            lesson["slug"] = f"{global_idx:04d}-{stem}"
            lesson["phase_num"] = p_num
            lesson["phase_title"] = p_title
            lesson["lesson_num"] = (
                f"Milestone {p_num}.{local_idx}"
                if stem == "capstone-portfolio-blueprint"
                else f"Lesson {p_num}.{local_idx}"
            )
            # Keep 2027 Frontier cheatsheet on frontier lessons if originally linked there, else phase cheatsheet
            orig_cs = lesson.get("cheatsheet_url", "")
            if "2027-frontier-cheatsheet.html" in orig_cs:
                lesson["cheatsheet_url"] = "../reference/2027-frontier-cheatsheet.html"
                lesson["cheatsheet_title"] = "2027 Frontier Cheatsheet"
            else:
                lesson["cheatsheet_url"] = phase["cheatsheet_url"]
                lesson["cheatsheet_title"] = phase["cheatsheet_title"]

            apply_upgrades_to_lesson(lesson, stem)
            ordered.append(lesson)

    unused = set(by_stem.keys()) - seen_stems
    if unused:
        raise RuntimeError(f"Unmapped lesson stems detected: {unused}")

    # Wire clean relative prev_url / next_url chain
    total = len(ordered)
    for idx, lesson in enumerate(ordered):
        lesson["prev_url"] = "../index.html" if idx == 0 else f"./{ordered[idx - 1]['slug']}.html"
        lesson["next_url"] = "../index.html" if idx == total - 1 else f"./{ordered[idx + 1]['slug']}.html"

    # Normalize all 142 quizzes (equal word counts + 25/25/25/25 A/B/C/D balance)
    normalize_all_quizzes(ordered)
    return ordered


def write_lessons_and_exercises(ordered: list[dict]) -> None:
    lessons_dir = os.path.join(WORKSPACE_ROOT, "lessons")
    exercises_dir = os.path.join(WORKSPACE_ROOT, "exercises")

    if os.path.exists(lessons_dir):
        for old_html in glob.glob(os.path.join(lessons_dir, "*.html")):
            os.remove(old_html)
    else:
        os.makedirs(lessons_dir, exist_ok=True)

    if os.path.exists(exercises_dir):
        shutil.rmtree(exercises_dir)
    os.makedirs(exercises_dir, exist_ok=True)

    for lesson in ordered:
        html_out = render_lesson_html(lesson)
        lesson_path = os.path.join(lessons_dir, f"{lesson['slug']}.html")
        with open(lesson_path, "w", encoding="utf-8") as f:
            f.write(html_out)

        ex_folder = os.path.join(exercises_dir, lesson["slug"])
        os.makedirs(ex_folder, exist_ok=True)
        ex_path = os.path.join(ex_folder, "practice.swift")
        with open(ex_path, "w", encoding="utf-8") as f:
            f.write(lesson["exercise"]["starter_code"].rstrip() + "\n")


def update_index_html(ordered: list[dict]) -> None:
    index_path = os.path.join(WORKSPACE_ROOT, "index.html")
    with open(index_path, "r", encoding="utf-8") as f:
        content = f.read()

    phase_cards = []
    for phase in UNIFIED_PHASES_2027:
        p_lessons = [l for l in ordered if l["phase_num"] == phase["num"]]
        items = []
        for l in p_lessons:
            esc_link_title = html_lib.escape(f"{l['lesson_num']}: {l['title']}", quote=False)
            esc_desc = html_lib.escape(l["subtitle"], quote=False)
            items.append(
                f"""          <li class="lesson-item">
            <input type="checkbox" class="lesson-checkbox" id="chk-{l['id']}" onchange="updateProgress()">
            <div class="lesson-info">
              <a href="./lessons/{l['slug']}.html" class="lesson-link">{esc_link_title}</a>
              <p class="lesson-desc">{esc_desc}</p>
            </div>
            <span class="badge badge-status done">Available</span>
          </li>"""
            )
        esc_p_title = html_lib.escape(phase["title"], quote=False)
        esc_p_sub = html_lib.escape(phase["subtitle"], quote=False)
        esc_badge = html_lib.escape(phase["badge"], quote=False)
        phase_cards.append(
            f"""    <!-- PHASE {phase['num']} -->
    <div class="phase-card" id="phase-{phase['num']}">
      <div class="phase-header" onclick="togglePhase('phase-{phase['num']}')">
        <div class="phase-title-group">
          <div class="phase-number">{phase['num']}</div>
          <div>
            <div class="phase-title">{esc_p_title}</div>
            <div class="phase-subtitle">{esc_p_sub}</div>
          </div>
        </div>
        <div style="display: flex; align-items: center; gap: 0.75rem;">
          <span class="badge badge-status done">{esc_badge}</span>
          <span class="phase-toggle-icon">▼</span>
        </div>
      </div>
      <div class="phase-content">
        <ul class="lesson-list">
{chr(10).join(items)}
        </ul>
      </div>
    </div>"""
        )

    content = re.sub(
        r'<span id="progress-count"[^>]*>[^<]+</span>',
        f'<span id="progress-count" style="font-size: 0.9rem; color: var(--text-muted); margin-left: 0.5rem;">0 of {len(ordered)} completed</span>',
        content,
    )

    curriculum_regex = re.compile(r"<!-- PHASE 1 -->.*?<!-- CAPSTONE SPECIFICATION SHOWCASE -->", re.DOTALL)
    replacement = "\n\n".join(phase_cards) + "\n  </section>\n\n  <!-- CAPSTONE SPECIFICATION SHOWCASE -->"
    if not curriculum_regex.search(content):
        raise RuntimeError("Could not locate PHASE 1 .. CAPSTONE markers in index.html")
    content = curriculum_regex.sub(replacement, content)

    # Ensure id="capstone-card" exists for anchor links
    content = content.replace('<section class="capstone-card">', '<section id="capstone-card" class="capstone-card">')

    with open(index_path, "w", encoding="utf-8") as f:
        f.write(content)


def update_master_plan(ordered: list[dict]) -> None:
    plan_path = os.path.join(WORKSPACE_ROOT, "MASTER_PLAN.md")
    with open(plan_path, "r", encoding="utf-8") as f:
        plan = f.read()

    plan = re.sub(
        r"The curriculum is structured into \d+ progressive phases \([^\)]+\)",
        f"The curriculum is structured into 8 cohesive progressive phases (70 lessons + flagship multi-package SPM capstone = {len(ordered)} units)",
        plan,
    )

    syllabus_lines = []
    tracker_lines = []
    for phase in UNIFIED_PHASES_2027:
        p_lessons = [l for l in ordered if l["phase_num"] == phase["num"]]
        syllabus_lines.append(f"### {phase['title']}")
        tracker_lines.append(f"- [ ] **{phase['title']}**")
        for l in p_lessons:
            syllabus_lines.append(f"- **{l['lesson_num']}**: {l['title']} ({l['subtitle']})")
            tracker_lines.append(f"  - [ ] {l['lesson_num']}: {l['title']}")
        syllabus_lines.append("")

    plan = re.compile(r"### Phase 1:.*?---", re.DOTALL).sub("\n".join(syllabus_lines) + "---", plan, count=1)
    plan = re.compile(r"## Progress Tracker\n\n- \[.\] \*\*Phase 1.*", re.DOTALL).sub(
        "## Progress Tracker\n\n" + "\n".join(tracker_lines) + "\n", plan
    )

    with open(plan_path, "w", encoding="utf-8") as f:
        f.write(plan)


def update_reference_cheatsheets(ordered: list[dict]) -> None:
    stem_to_lesson = {l["stem"]: l for l in ordered}

    # Map each cheatsheet filename to its primary entry lesson stem (and optional secondary stem)
    cheatsheet_targets = {
        "swift-syntax-cheatsheet.html": [("xcode27-anatomy-spm-and-simctl", None)],
        "swift-concurrency-cheatsheet.html": [("concurrency-fundamentals", None)],
        "swiftui-architecture-cheatsheet.html": [
            ("swiftui-render-tree", "result-builders-and-viewbuilder")
        ],
        "persistence-and-storage-cheatsheet.html": [("filesystem-data-protection-and-sqlite", None)],
        "architecture-and-modularization-cheatsheet.html": [("enterprise-clean-architecture-and-udf", None)],
        "profiling-and-testing-cheatsheet.html": [("modern-swift-testing-framework", None)],
        "release-and-ecosystem-cheatsheet.html": [("apple-hig-accessibility-and-privacy", None)],
        "2027-frontier-cheatsheet.html": [("swift62-approachable-concurrency-and-mutex", None)],
    }

    ref_dir = os.path.join(WORKSPACE_ROOT, "reference")
    for fname, pairs in cheatsheet_targets.items():
        fpath = os.path.join(ref_dir, fname)
        if not os.path.exists(fpath):
            continue
        with open(fpath, "r", encoding="utf-8") as f:
            c = f.read()

        primary_stem, secondary_stem = pairs[0]
        primary = stem_to_lesson[primary_stem]
        p_href = f"../lessons/{primary['slug']}.html"
        p_label = primary["lesson_num"]

        if secondary_stem:
            sec = stem_to_lesson[secondary_stem]
            s_href = f"../lessons/{sec['slug']}.html"
            s_label = sec["lesson_num"]
            # Replace header dual link in swiftui-architecture-cheatsheet.html
            c = re.sub(
                r'<a href="\.\./lessons/[^"]+">Lesson [^<]+</a>\s*•\s*<a href="\.\./lessons/[^"]+">Lesson [^<]+</a>',
                f'<a href="{p_href}">{p_label}</a> • <a href="{s_href}">{s_label}</a>',
                c,
            )
            c = re.sub(
                r'<a href="\.\./lessons/[^"]+" class="nav-btn">Proceed to [^<]+</a>',
                f'<a href="{p_href}" class="nav-btn">Proceed to {p_label} →</a>',
                c,
            )
        else:
            c = re.sub(
                r'<a href="\.\./lessons/[^"]+">Lesson [^<]+</a>',
                f'<a href="{p_href}">{p_label}</a>',
                c,
            )
            c = re.sub(
                r'<a href="\.\./lessons/[^"]+" class="nav-btn">Proceed to [^<]+</a>',
                f'<a href="{p_href}" class="nav-btn">Proceed to {p_label} →</a>',
                c,
            )

        with open(fpath, "w", encoding="utf-8") as f:
            f.write(c)


def main() -> None:
    ordered = build_ordered_lessons()
    write_lessons_and_exercises(ordered)
    update_index_html(ordered)
    update_master_plan(ordered)
    update_reference_cheatsheets(ordered)
    print(f"✅ Successfully built all {len(ordered)} reordered 2027 Senior iOS lessons, exercises, index, Master Plan, and cheatsheets!")


if __name__ == "__main__":
    main()
