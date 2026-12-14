/* Auto-generated from ./lessons/0001..0020 — 60 verified code quizzes */
window.JSM_QUIZ_BANK = [
  {
    "quizId": "l1-q1",
    "lessonNum": "0001",
    "lessonHref": "lessons/0001-the-tech-hiring-funnel-and-ats-parsing.html",
    "tag": "PDF Parsing · Python",
    "prompt": "You run a Python ATS text-layer audit on a two-column 1–2 YoE Android resume. Why does the Greenhouse query below return NO MATCH?",
    "code": "# Simulated horizontal top-to-bottom PDF text extraction\nextracted_stream = \"\"\"\nALEX RIVERA                SKILLS\nalex@mail.com              Kotlin, Jetpack\nMadison, WI                Compose, Hilt, Room\nPROJECTS                   EXPERIENCE\nSignalApply                Android Developer\nSpring Boot 4 + Postgres   Johnson Health Tech (2025-Present)\n\"\"\"\n\nquery = '(\"Android Developer\" OR \"Android Engineer\") AND \"Jetpack Compose\"'",
    "options": [
      {
        "text": "Horizontal extraction splits Jetpack Compose across two separate text lines",
        "correct": true,
        "why": "Top-to-bottom horizontal parsing extracts 'Kotlin, Jetpack' on line 2 and 'Compose, Hilt, Room' on line 3. Because the exact phrase 'Jetpack Compose' is broken across lines, the quoted phrase match fails."
      },
      {
        "text": "Greenhouse parsers need lowercase operators rather than uppercase query terms",
        "correct": false,
        "why": "Greenhouse and LinkedIn Recruiter require UPPERCASE operators (AND, OR, NOT). Lowercase 'or'/'and' are ignored as operators and treated as plain search words."
      },
      {
        "text": "Android Developer lacks quotation marks inside the candidate experience header",
        "correct": false,
        "why": "Quotation marks belong inside the recruiter's Boolean search query to lock multi-word phrases together, never inside your resume document text."
      },
      {
        "text": "Parentheses around OR phrases always trigger syntax errors in Greenhouse",
        "correct": false,
        "why": "Parentheses around OR statements are valid and required in Greenhouse to group alternative job titles before evaluating AND."
      }
    ]
  },
  {
    "quizId": "l1-q2",
    "lessonNum": "0001",
    "lessonHref": "lessons/0001-the-tech-hiring-funnel-and-ats-parsing.html",
    "tag": "Boolean Precedence · Logic",
    "prompt": "A recruiter runs the unparenthesized Boolean query below (precedence: \"\" -> () -> NOT -> AND -> OR). Which candidate passes despite NOT knowing Kotlin?",
    "code": "query = 'Android AND Kotlin OR \"Jetpack Compose\" NOT Senior'\n\ncandidates = {\n    \"A\": \"iOS Engineer | Swift | SwiftUI | Senior Lead\",\n    \"B\": \"Web Engineer | React | TypeScript | GraphQL\",\n    \"C\": \"Android Developer | Java XML | Jetpack Compose | 2 YoE\",\n    \"D\": \"Android Engineer | Java XML | Jetpack Compose | Senior\"\n}",
    "options": [
      {
        "text": "Candidate A listing Swift SwiftUI and Senior",
        "correct": false,
        "why": "Candidate A lacks Android, Kotlin, and 'Jetpack Compose' (and also contains Senior), so neither branch of the OR expression evaluates to True."
      },
      {
        "text": "Candidate B listing React TypeScript and GraphQL",
        "correct": false,
        "why": "Candidate B has none of the mobile keywords required by either side of the OR clause."
      },
      {
        "text": "Candidate C listing Android Compose without Senior",
        "correct": true,
        "why": "Because AND binds tighter than OR, the query evaluates as (Android AND Kotlin) OR (\"Jetpack Compose\" AND NOT Senior). Candidate C has 'Jetpack Compose' and lacks 'Senior', so the right branch returns True even without Kotlin."
      },
      {
        "text": "Candidate D listing Android Compose and Senior",
        "correct": false,
        "why": "Candidate D lacks Kotlin (left branch False) and contains 'Senior', which fails NOT Senior on the right branch."
      }
    ]
  },
  {
    "quizId": "l1-q3",
    "lessonNum": "0001",
    "lessonHref": "lessons/0001-the-tech-hiring-funnel-and-ats-parsing.html",
    "tag": "Resume Serialization · XYZ Signal",
    "prompt": "You are serializing a 1–2 YoE Android project bullet into resume.json for 2027 roles. Which string optimizes both ATS keyword indexing and the 6-second human scan?",
    "code": "// Target: Pass Kotlin + Compose + Room searches AND satisfy Google's XYZ formula\n// X = Accomplished [X], Y = measured by [Y], Z = by doing [Z]",
    "options": [
      {
        "text": "\"Worked on an Android mobile application and helped teammates improve user screens and speed\"",
        "correct": false,
        "why": "Vague duty phrasing omits concrete stack keywords (Kotlin, Compose, Room) needed for Boolean queries and provides zero quantified impact."
      },
      {
        "text": "\"Used Kotlin Compose Hilt Room Coroutines Flow Retrofit MVVM MVI Clean Architecture mobile apps\"",
        "correct": false,
        "why": "Stuffing 11 unpunctuated technologies into one bullet reads like bot spam during the 6-second human scan and shows no outcome or engineering judgment."
      },
      {
        "text": "\"Built offline-first Room cache using Kotlin and Compose, cutting feed load latency by 42%\"",
        "correct": true,
        "why": "Cleanly indexes exact searchable stack terms (Room, Kotlin, Compose) while delivering a concrete XYZ outcome (42% latency reduction) in one scannable line."
      },
      {
        "text": "\"Built basic Android UI screens [hidden: Kotlin Compose Hilt Room Flow MVVM Senior L5]\"",
        "correct": false,
        "why": "Hidden/white-text keyword injection renders plainly inside ATS text streams and causes immediate human rejection (and potential blacklisting) for deception."
      }
    ]
  },
  {
    "quizId": "l2-q1",
    "lessonNum": "0002",
    "lessonHref": "lessons/0002-packaging-1-2-yoe-android-and-spring-boot.html",
    "tag": "Resume JSON · XYZ Formula",
    "prompt": "You are validating resume bullets in a JSON schema linter for 2027 Android roles. Which classification matches the bullet below?",
    "code": "bullet = \"Cut Compose frame jank by 38% via derivedStateOf and Baseline Profiles\"\nchecks = {\n  \"has_stack_keywords\": True,\n  \"has_quantified_y\": True,\n  \"has_action_z\": True\n}",
    "options": [
      {
        "text": "Metric-free duty phrase lacking stack terms",
        "correct": false,
        "why": "The bullet explicitly names Compose, derivedStateOf, and Baseline Profiles alongside a 38% metric."
      },
      {
        "text": "Quantified XYZ bullet naming Android stack",
        "correct": true,
        "why": "It satisfies X (cut frame jank), Y (by 38%), and Z (derivedStateOf + Baseline Profiles) while indexing modern 2027 Android terms."
      },
      {
        "text": "Keyword-stuffed list missing measurable engineering outcome",
        "correct": false,
        "why": "Every technology named directly explains the engineering mechanism behind the 38% frame-jank reduction."
      },
      {
        "text": "Unverified exaggeration claiming senior lead ownership",
        "correct": false,
        "why": "Eliminating Compose recomposition and JIT jank is verifiable 1–2 YoE craft without inflated Staff/Principal title claims."
      }
    ]
  },
  {
    "quizId": "l2-q2",
    "lessonNum": "0002",
    "lessonHref": "lessons/0002-packaging-1-2-yoe-android-and-spring-boot.html",
    "tag": "Build Pipeline · Resume Variants",
    "prompt": "You maintain one canonical `profile.yaml` and compile PDFs for both Mid-Tech Android and Spring Boot jobs. Which build strategy converts highest?",
    "code": "def render_resume(profile_yaml, target_track):\n    # target_track in {\"android\", \"spring_boot\"}\n    return compile_single_column_pdf(select_bullets(profile_yaml, target_track))",
    "options": [
      {
        "text": "Combined CV blending mixed stack titles",
        "correct": false,
        "why": "Blending Android and Backend into one generic header lowers ATS title relevance and muddies the 6-second recruiter scan."
      },
      {
        "text": "Separate Android and Spring Boot variants",
        "correct": true,
        "why": "Compiling role-targeted 1-page PDFs from one verified YAML source maximizes title and keyword alignment without fabricating experience."
      },
      {
        "text": "Generic software engineer resume omitting Kotlin",
        "correct": false,
        "why": "Dropping Kotlin erases your strongest production proof for both Android teams and Kotlin/Spring Boot backend teams."
      },
      {
        "text": "Two-page biography detailing college course assignments",
        "correct": false,
        "why": "Under 5 YoE, Tech Interview Handbook and Pragmatic Engineer recommend one tight page centered on production impact."
      }
    ]
  },
  {
    "quizId": "l2-q3",
    "lessonNum": "0002",
    "lessonHref": "lessons/0002-packaging-1-2-yoe-android-and-spring-boot.html",
    "tag": "Impact Extraction · Johnson Health Tech",
    "prompt": "Which refactoring turns routine 1 YoE Johnson Health Tech work into a high-signal bullet for Mid-Tech Backend and future Senior Big Tech loops?",
    "code": "raw_note = \"Fixed Bluetooth treadmill telemetry bugs and synced workout logs to backend\"\n# Goal: Surface distributed client-server reliability + quantified latency/error drop",
    "options": [
      {
        "text": "Omitting Johnson Health Tech production metrics",
        "correct": false,
        "why": "Leaving out crash rates, session counts, or sync retry metrics discards your biggest advantage over 0-YoE applicants."
      },
      {
        "text": "Translating BLE telemetry into latency reductions",
        "correct": true,
        "why": "Framing BLE/offline sync as idempotent retry state machines and quantified failure/latency drops signals distributed-systems maturity."
      },
      {
        "text": "Listing daily standups as major accomplishments",
        "correct": false,
        "why": "Agile ceremonies like standups or sprint planning signal zero engineering impact to hiring managers."
      },
      {
        "text": "Copying internal company job descriptions verbatim",
        "correct": false,
        "why": "Job descriptions list generic duties; strong resumes prove measurable outcomes you personally shipped."
      }
    ]
  },
  {
    "quizId": "l3-q1",
    "lessonNum": "0003",
    "lessonHref": "lessons/0003-dual-stack-github-and-60-second-repo-packaging.html",
    "tag": "Spring Boot 4 · Testcontainers",
    "prompt": "You want your GitHub backend repo to pass 2027 Mid-Tech Spring Boot 4 code review. Which integration-testing setup demonstrates true production parity?",
    "code": "@SpringBootTest\n@Testcontainers\nclass JobIngestIT {\n    @Container\n    @ServiceConnection\n    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>(\"postgres:17-alpine\");\n}",
    "options": [
      {
        "text": "Testcontainers PostgreSQL wired via ServiceConnection CI",
        "correct": true,
        "why": "Pairing @ServiceConnection with PostgreSQLContainer inside GitHub Actions runs real Flyway migrations, SQL constraints, and transactions automatically without boilerplate JDBC properties."
      },
      {
        "text": "In-memory H2 database running mocked repositories",
        "correct": false,
        "why": "H2-only demos and mocked repositories miss Postgres-specific JSONB/UPSERT syntax, Flyway errors, and real transaction locking."
      },
      {
        "text": "Swagger UI annotations without persistence layer",
        "correct": false,
        "why": "Controller annotations alone prove routing metadata, not schema design, HikariCP pooling, or ACID consistency."
      },
      {
        "text": "Manual Postman collection exported beside README",
        "correct": false,
        "why": "Static Postman JSON files do not execute automatically on pull requests in CI to prevent regressions."
      }
    ]
  },
  {
    "quizId": "l3-q2",
    "lessonNum": "0003",
    "lessonHref": "lessons/0003-dual-stack-github-and-60-second-repo-packaging.html",
    "tag": "Android 2027 · Signal Density",
    "prompt": "An Android Engineering Manager opens your GitHub profile for 60 seconds. Which pinned client repository signal stands out strongest in 2027?",
    "code": "// Pinned Android Repo Checklist:\n// Kotlin 2.x + Compose + Navigation 3 + Room SSOT + Baseline Profiles + .github/workflows/ci.yml",
    "options": [
      {
        "text": "Compose state tests plus Baseline Profiles",
        "correct": true,
        "why": "Testing unidirectional StateFlow/Navigation 3 state alongside Macrobenchmark Baseline Profiles and green CI proves mid-to-senior Android craft."
      },
      {
        "text": "Ten small calculator and weather clones",
        "correct": false,
        "why": "Tutorial clones signal entry-level coursework and dilute your 1–2 YoE commercial credibility."
      },
      {
        "text": "Single massive commit without README architecture",
        "correct": false,
        "why": "One giant 'initial commit' without ADRs or README context looks like unreviewed boilerplate and hides iterative engineering judgment."
      },
      {
        "text": "Disabled unit tests inside Gradle script",
        "correct": false,
        "why": "Skipping or disabling unit tests in Gradle is an immediate red flag during hiring-manager code inspection."
      }
    ]
  },
  {
    "quizId": "l3-q3",
    "lessonNum": "0003",
    "lessonHref": "lessons/0003-dual-stack-github-and-60-second-repo-packaging.html",
    "tag": "README Packaging · 60-Second Scan",
    "prompt": "Which above-the-fold `README.md` layout maximizes conversion when pitching both Android and Spring Boot hiring managers?",
    "code": "readme_fold = [\n  \"1-Line Summary + Green CI Badge\",\n  \"10s Emulator GIF (Android) OR Mermaid + OpenAPI Link (Spring Boot)\",\n  \"Architecture Tradeoffs + Hard Bug Solved + 1-Command Demo\"\n]",
    "options": [
      {
        "text": "Top-fold GIF diagram tradeoffs setup commands",
        "correct": true,
        "why": "Immediate visual/contract proof, explicit architectural tradeoffs, and zero-secret Docker/APK demo commands let busy reviewers verify quality in under 60 seconds."
      },
      {
        "text": "Five-paragraph essay before any code details",
        "correct": false,
        "why": "Long prose walls bury stack and architecture proof below the fold, causing reviewers to close the tab."
      },
      {
        "text": "Uncompiled source archive emailed as attachment",
        "correct": false,
        "why": "Zip attachments trigger corporate email blocks and hide commit history, pull requests, and CI status."
      },
      {
        "text": "Raw IDE guide requiring private secrets",
        "correct": false,
        "why": "Forcing reviewers to provision private API keys just to inspect or run demo mode guarantees zero engagement."
      }
    ]
  },
  {
    "quizId": "l4-q1",
    "lessonNum": "0004",
    "lessonHref": "lessons/0004-mining-github-job-repos-simplify-and-speedyapply.html",
    "tag": "JSON Schema · SimplifyJobs",
    "prompt": "You are writing `CAP-1` to ingest SimplifyJobs' raw `listings.json`. Which field check accurately filters open listings without throwing key errors?",
    "code": "valid = [\n    r[\"company_name\"] for r in listings\n    if r.get(\"active\") is True and r.get(\"is_visible\", True) is True\n    and any(\"USA\" in loc or \"Remote\" in loc for loc in r.get(\"locations\", []))\n]",
    "options": [
      {
        "text": "Filtering active visible listings matching locations",
        "correct": true,
        "why": "SimplifyJobs stores employer names under `company_name` and gates live postings via `active` and `is_visible` alongside structured `locations` arrays."
      },
      {
        "text": "Parsing HTML tables with brittle XPaths",
        "correct": false,
        "why": "Scraping rendered GitHub HTML is slow and unnecessary when raw structured `listings.json` is publicly available."
      },
      {
        "text": "Applying blindly to archived closed rows",
        "correct": false,
        "why": "Rows with `active == False` point to expired or filled ATS requisitions."
      },
      {
        "text": "Ignoring sponsorship flags and posting timestamps",
        "correct": false,
        "why": "Skipping `date_posted`/`date_updated` and `sponsorship` floods your queue with stale or ineligible listings."
      }
    ]
  },
  {
    "quizId": "l4-q2",
    "lessonNum": "0004",
    "lessonHref": "lessons/0004-mining-github-job-repos-simplify-and-speedyapply.html",
    "tag": "Markdown Parsing · speedyapply",
    "prompt": "When parsing `raw.githubusercontent.com/speedyapply/2027-SWE-College-Jobs/main/NEW_GRAD_USA.md`, how should your script handle rows whose first column is `↳`?",
    "code": "for line in md_text.splitlines():\n    if line.startswith(\"|\") and \"🔒\" not in line and \"---\" not in line:\n        cols = [c.strip() for c in line.strip(\"|\").split(\"|\")]\n        company = prev_company if cols[0] == \"↳\" else clean_md_link(cols[0])\n        prev_company = company",
    "options": [
      {
        "text": "Splitting pipe rows resolving continuation arrows",
        "correct": true,
        "why": "Fetching raw Markdown, skipping locked (`🔒`) rows, and inheriting `prev_company` whenever `cols[0] == '↳'` captures every multi-role company cleanly."
      },
      {
        "text": "Querying GitHub Search API per company",
        "correct": false,
        "why": "GitHub Search API calls hit strict rate limits when a single raw HTTP GET returns the entire table."
      },
      {
        "text": "Rendering raw Markdown inside headless Chromium",
        "correct": false,
        "why": "Launching Chromium to parse a static pipe-delimited text file wastes gigabytes of RAM and seconds of latency."
      },
      {
        "text": "Dropping continuation rows marked with arrows",
        "correct": false,
        "why": "Skipping `↳` rows silently discards secondary Android, Backend, and regional SWE roles at major employers."
      }
    ]
  },
  {
    "quizId": "l4-q3",
    "lessonNum": "0004",
    "lessonHref": "lessons/0004-mining-github-job-repos-simplify-and-speedyapply.html",
    "tag": "2027 Strategy · 2 YoE Targeting",
    "prompt": "At 2 YoE from Johnson Health Tech in 2027, how do you extract maximum value from New-Grad GitHub job repositories?",
    "code": "# Dual extraction:\n# 1) Apply to 0-2 YoE non-campus SWE roles (<24h old)\n# 2) Extract Greenhouse/Ashby/Lever board slugs -> poll 2-YoE Mid-Tech roles!",
    "options": [
      {
        "text": "Pairing new-grad feeds with direct ATS crawlers",
        "correct": true,
        "why": "You capture eligible 0–2 YoE roles immediately while harvesting hundreds of active Greenhouse/Ashby/Lever company tokens to poll 2-YoE Mid-Tech Android and Spring Boot openings."
      },
      {
        "text": "Relying exclusively on college new-grad Markdown repos",
        "correct": false,
        "why": "Mid-Tech L4 Android and Spring Boot requisitions requiring 2+ YoE are not listed in university new-grad tables."
      },
      {
        "text": "Deleting Johnson Health Tech experience for internships",
        "correct": false,
        "why": "Erasing commercial production experience destroys your L4 Mid-Tech eligibility and compensation leverage."
      },
      {
        "text": "Filtering out every role requiring two years",
        "correct": false,
        "why": "At 2 YoE in 2027, 2-YoE Mid-Tech requisitions are your primary target band."
      }
    ]
  },
  {
    "quizId": "l5-q1",
    "lessonNum": "0005",
    "lessonHref": "lessons/0005-linkedin-seo-and-recruiter-ranking-algorithms.html",
    "tag": "Recruiter Search · Field Weights",
    "prompt": "You want Mid-Tech and Big Tech sourcers querying Kotlin and Spring Boot to rank your LinkedIn profile on page 1. Which fields carry the strongest weight?",
    "code": "ranking_score = (\n  0.45 * match(current_title_and_headline, query) +\n  0.30 * match(skills_and_current_role, query) +\n  0.25 * spotlight_responsiveness\n)",
    "options": [
      {
        "text": "Current Job Title and Skills fields",
        "correct": true,
        "why": "LinkedIn Recruiter heavily prioritizes Current Title, Headline, and structured Skills linked to your active role over older entries."
      },
      {
        "text": "Endorsement timestamps from five years ago",
        "correct": false,
        "why": "Legacy peer endorsements carry negligible search weight compared to current role title and verified stack keywords."
      },
      {
        "text": "Profile background banner image file names",
        "correct": false,
        "why": "LinkedIn Recruiter indexes structured profile text fields, never uploaded banner image filenames."
      },
      {
        "text": "Hidden CSS keywords in HTML exports",
        "correct": false,
        "why": "LinkedIn renders structured database fields and strips custom HTML/CSS."
      }
    ]
  },
  {
    "quizId": "l5-q2",
    "lessonNum": "0005",
    "lessonHref": "lessons/0005-linkedin-seo-and-recruiter-ranking-algorithms.html",
    "tag": "Spotlight Filters · Inbound InMails",
    "prompt": "Which LinkedIn configuration boosts inbound sourcer InMails while keeping your 2027 search private from coworkers at Johnson Health Tech?",
    "code": "spotlights = {\n  \"open_to_work\": \"RECRUITERS_ONLY\",\n  \"inmail_reply_rate\": 0.90  # Reply politely even when declining mismatches!\n}",
    "options": [
      {
        "text": "Likely to Respond plus Open signals",
        "correct": true,
        "why": "Recruiters-Only Open to Work combined with high InMail responsiveness places you into LinkedIn Recruiter's top-converting Spotlight filters discreetly."
      },
      {
        "text": "Posting inspirational quotes three times daily",
        "correct": false,
        "why": "Generic feed engagement does not activate LinkedIn Recruiter's talent-sourcing Spotlight facets."
      },
      {
        "text": "Sending fifty blank connection requests hourly",
        "correct": false,
        "why": "High-velocity connection blasts trigger automated LinkedIn account restrictions."
      },
      {
        "text": "Disabling profile visibility for outside recruiters",
        "correct": false,
        "why": "Restricting visibility removes your profile from external sourcer Boolean queries."
      }
    ]
  },
  {
    "quizId": "l5-q3",
    "lessonNum": "0005",
    "lessonHref": "lessons/0005-linkedin-seo-and-recruiter-ranking-algorithms.html",
    "tag": "Conversion Workflow · High-Volume Postings",
    "prompt": "A strong 2-YoE Kotlin/Spring Boot role on LinkedIn already shows 400+ Easy Apply clicks. Which workflow maximizes callback odds?",
    "code": "if listing.easy_apply_count > 200:\n    req_id = submit_on_company_ats(listing.company, listing.title)\n    send_4_sentence_note(find_sourcer_or_em(listing.company), req_id)",
    "options": [
      {
        "text": "Direct ATS application plus hiring-manager note",
        "correct": true,
        "why": "Submitting on the company's canonical ATS with your tailored PDF and messaging the domain sourcer or EM with the Req ID bypasses Easy Apply congestion."
      },
      {
        "text": "Clicking Easy Apply within ten minutes",
        "correct": false,
        "why": "One-click Easy Apply still drops an untailored profile into a crowded, low-signal aggregator queue."
      },
      {
        "text": "Re-applying twice with different email aliases",
        "correct": false,
        "why": "Duplicate ATS records look sloppy and risk recruiter annoyance or deduplication flags."
      },
      {
        "text": "Messaging recruiters before submitting ATS application",
        "correct": false,
        "why": "Sourcers strongly prefer candidates already indexed on the requisition so they can advance your existing ATS record in one click."
      }
    ]
  },
  {
    "quizId": "l6-q1",
    "lessonNum": "0006",
    "lessonHref": "lessons/0006-wellfound-and-built-in-scaleup-playbooks.html",
    "tag": "Channel Mechanics · Wellfound & YC",
    "prompt": "Which structural advantage makes Wellfound and YC Work at a Startup uniquely effective for 1–3 YoE dual-stack engineers?",
    "code": "wellfound_filters = {\n  \"stage\": [\"Series A\", \"Series B\", \"Series C\"],\n  \"salary_and_equity_transparent\": True,\n  \"direct_founder_or_cto_inbox\": True\n}",
    "options": [
      {
        "text": "Series A-C salary, equity, founder access",
        "correct": true,
        "why": "Wellfound and YC expose funding stage, upfront cash/equity ranges, and direct intro notes read by founders, CTOs, or engineering leads."
      },
      {
        "text": "Fortune 500 enterprise Workday portal indexing",
        "correct": false,
        "why": "Legacy Fortune 500 corporations run enterprise Workday portals rather than startup marketplaces."
      },
      {
        "text": "Automated government contractor security clearance feeds",
        "correct": false,
        "why": "Defense clearance roles live on specialized clearance boards, not venture startup directories."
      },
      {
        "text": "Anonymous compensation surveys without job listings",
        "correct": false,
        "why": "Wellfound is an active hiring marketplace with direct application routing, not a survey-only site."
      }
    ]
  },
  {
    "quizId": "l6-q2",
    "lessonNum": "0006",
    "lessonHref": "lessons/0006-wellfound-and-built-in-scaleup-playbooks.html",
    "tag": "Scale-Up Recon · Built In",
    "prompt": "When building your 2027 Mid-Tech target list, how does Built In accelerate both Android and Spring Boot job discovery?",
    "code": "targets = builtin_search(hubs=[\"Chicago\", \"Remote\"], stack=[\"Kotlin\", \"Spring Boot\", \"PostgreSQL\"])",
    "options": [
      {
        "text": "Regional scale-ups plus engineering stack reconnaissance",
        "correct": true,
        "why": "Built In profiles Series B–E and mid-market tech employers with explicit mobile/backend stack tags so you can target Kotlin + Spring Boot teams directly."
      },
      {
        "text": "High-frequency trading algorithms and quant screens",
        "correct": false,
        "why": "Built In indexes broad product and SaaS scale-ups rather than quant puzzle banks."
      },
      {
        "text": "Unfiltered spam boards aggregating expired postings",
        "correct": false,
        "why": "Built In partners directly with employers to curate company engineering profiles and active roles."
      },
      {
        "text": "Peer-to-peer referral marketplaces for staff levels",
        "correct": false,
        "why": "Built In is a company discovery and job marketplace rather than an employee referral broker."
      }
    ]
  },
  {
    "quizId": "l6-q3",
    "lessonNum": "0006",
    "lessonHref": "lessons/0006-wellfound-and-built-in-scaleup-playbooks.html",
    "tag": "Founder / CTO Note · Conversion",
    "prompt": "Wellfound displays 'Write a note to [CTO Name]' before submitting. Which note earns the highest interview conversion?",
    "code": "assert len(note) <= 420 and mentions_product(note) and links_dual_stack_proof(note)",
    "options": [
      {
        "text": "Direct founder pitch referencing production stack",
        "correct": true,
        "why": "A tight 3-sentence note connecting your JHT production reliability + Spring Boot 4 repo directly to their product respects a CTO's inbox."
      },
      {
        "text": "Formal five-paragraph cover letter explaining background",
        "correct": false,
        "why": "Multi-paragraph cover letters overflow mobile previews and bury your engineering signal."
      },
      {
        "text": "Asking compensation bands before stack fit",
        "correct": false,
        "why": "Wellfound already publishes salary/equity ranges; leading with comp questions before showing technical value kills reply rates."
      },
      {
        "text": "Pasting raw resume bullets into chat",
        "correct": false,
        "why": "Your profile and resume are already attached alongside the message; duplicating bullets wastes your pitch hook."
      }
    ]
  },
  {
    "quizId": "l7-q1",
    "lessonNum": "0007",
    "lessonHref": "lessons/0007-hiringcafe-indeed-and-google-xray-ats-recon.html",
    "tag": "Anti-Ghost Hygiene · HiringCafe & Indeed",
    "prompt": "How do you capture mid-market enterprise roles without wasting hours applying to 60-day-old ghost listings?",
    "code": "# Combine direct-ATS stack search (HiringCafe <= 7d)\n# + Indeed secondary sweep locked to fromage=7 + canonical company ATS verification",
    "options": [
      {
        "text": "HiringCafe direct indexing plus seven-day filters",
        "correct": true,
        "why": "Pairing HiringCafe's direct-employer stack/YoE index with strict 1–7 day freshness windows (`fromage=7`) eliminates stale reposts and dead queues."
      },
      {
        "text": "Sorting aggregator feeds by employer ad-spend",
        "correct": false,
        "why": "Sponsored placement reflects recruiting ad budgets rather than role freshness or engineering fit."
      },
      {
        "text": "Targeting sixty-day postings assuming less competition",
        "correct": false,
        "why": "Postings older than 30–60 days are almost always in final onsite rounds, paused, or evergreen ghost pipelines."
      },
      {
        "text": "Filtering salary estimates without posting dates",
        "correct": false,
        "why": "Algorithmic salary estimates on stale listings still route your resume into closed requisitions."
      }
    ]
  },
  {
    "quizId": "l7-q2",
    "lessonNum": "0007",
    "lessonHref": "lessons/0007-hiringcafe-indeed-and-google-xray-ats-recon.html",
    "tag": "Greenhouse X-Ray · 2027 Hostnames",
    "prompt": "Why does an older `site:boards.greenhouse.io` X-Ray tutorial miss a huge share of 2027 Mid-Tech Android and Spring Boot openings?",
    "code": "xray = '(site:job-boards.greenhouse.io OR site:boards.greenhouse.io) (\"Kotlin\" OR \"Spring Boot\") -Senior'",
    "options": [
      {
        "text": "Querying job-boards and boards Greenhouse domains",
        "correct": true,
        "why": "Greenhouse migrated most hosted boards to `job-boards.greenhouse.io` while legacy links still index under `boards.greenhouse.io`; grouping both with OR captures the full pool."
      },
      {
        "text": "Querying legacy Greenhouse boards subdomain exclusively",
        "correct": false,
        "why": "Restricting to `boards.greenhouse.io` omits every company indexed exclusively under modern `job-boards.greenhouse.io`."
      },
      {
        "text": "Scraping viral LinkedIn feed hiring posts",
        "correct": false,
        "why": "Engagement-bait LinkedIn posts rarely link fresh 2-YoE ATS requisitions systematically."
      },
      {
        "text": "Sorting Indeed aggregator mirrors by relevance",
        "correct": false,
        "why": "Default relevance sorting buries today's fresh postings beneath weeks-old sponsored listings."
      }
    ]
  },
  {
    "quizId": "l7-q3",
    "lessonNum": "0007",
    "lessonHref": "lessons/0007-hiringcafe-indeed-and-google-xray-ats-recon.html",
    "tag": "Submission Routing · Canonical Portal",
    "prompt": "You discover a 2-YoE Kotlin + Spring Boot opening on a third-party job aggregator. Where should you submit your PDF?",
    "code": "if found_on_aggregator:\n    ats_url = verify_live_on_employer_ats(company, req_id)\n    submit_tailored_pdf(ats_url)",
    "options": [
      {
        "text": "Direct ATS company portal bypassing aggregators",
        "correct": true,
        "why": "Applying on the employer's live Greenhouse, Ashby, Lever, Rippling, or Workday page confirms the job is genuinely open and preserves clean PDF parsing."
      },
      {
        "text": "Third-party job scraper mirroring expired URLs",
        "correct": false,
        "why": "Scraper portals frequently swallow applications or forward broken plain-text formatting."
      },
      {
        "text": "Unverified email forwarding through staffing spam",
        "correct": false,
        "why": "Unauthorized staffing blasts risk duplicate-submission conflicts and data harvesting."
      },
      {
        "text": "Social media comment thread asking recruiters",
        "correct": false,
        "why": "Public comments never create a candidate record inside the hiring team's ATS."
      }
    ]
  },
  {
    "quizId": "l8-q1",
    "lessonNum": "0008",
    "lessonHref": "lessons/0008-internal-vs-agency-recruiters-and-discovery.html",
    "tag": "Incentive Alignment · Recruiter Models",
    "prompt": "Why does a reputable contingent agency recruiter push aggressively for fast hiring-manager feedback when you strongly match a client requisition?",
    "code": "agency_fee = candidate_starts * (0.20 * year1_base_salary)\n# Internal corporate sourcer = base salary + pipeline conversion KPIs",
    "options": [
      {
        "text": "Contingent agencies get paid only placements",
        "correct": true,
        "why": "Contingent recruiters earn zero fee unless their candidate accepts and starts, aligning them strongly with prepping and closing qualified Mid-Tech candidates."
      },
      {
        "text": "Internal sourcers earn twenty percent commissions",
        "correct": false,
        "why": "In-house corporate sourcers are salaried employees, not 20% placement brokers."
      },
      {
        "text": "Retained firms process unpaid internship cohorts",
        "correct": false,
        "why": "Retained search firms focus on executive and Staff/VP leadership hires."
      },
      {
        "text": "Agency recruiters control Big Tech leveling",
        "correct": false,
        "why": "Big Tech hiring committees and technical interviewers decide L4/L5 leveling independently of recruiters."
      }
    ]
  },
  {
    "quizId": "l8-q2",
    "lessonNum": "0008",
    "lessonHref": "lessons/0008-internal-vs-agency-recruiters-and-discovery.html",
    "tag": "Sourcer Discovery · Org Targeting",
    "prompt": "You want to reach a corporate recruiter for a 2-YoE Android or Spring Boot opening at Stripe or Toast. Who should your query target?",
    "code": "query = 'site:linkedin.com/in \"Toast\" (\"Technical Recruiter\" OR \"Engineering Sourcer\") (Mobile OR Backend) -Campus'",
    "options": [
      {
        "text": "Targeting domain mobile or backend team sourcers",
        "correct": true,
        "why": "Domain-aligned technical sourcers directly manage Mobile and Backend requisitions and recognize Kotlin, Compose, and Spring Boot signals immediately."
      },
      {
        "text": "Messaging university campus recruiters at two YoE",
        "correct": false,
        "why": "University recruiters own intern and new-grad campus pipelines rather than experienced L4 requisitions."
      },
      {
        "text": "Asking general HR benefits coordinators to forward",
        "correct": false,
        "why": "HR operations and benefits teams have zero ownership over engineering ATS pipelines."
      },
      {
        "text": "Contacting executive search partners for L4 roles",
        "correct": false,
        "why": "Executive recruiters manage Director/VP searches rather than IC L4 engineering roles."
      }
    ]
  },
  {
    "quizId": "l8-q3",
    "lessonNum": "0008",
    "lessonHref": "lessons/0008-internal-vs-agency-recruiters-and-discovery.html",
    "tag": "Agency Hygiene · Right-to-Represent",
    "prompt": "Two external agencies message you in the same week about a mysterious 'Series C Chicago Kotlin/Spring Boot fintech.' What protects your candidacy?",
    "code": "assert agency.disclosed_company_name not in submitted_ats_companies, \"Prevent duplicate ATS ownership conflict!\"",
    "options": [
      {
        "text": "Confirming exclusive representation before any submission",
        "correct": true,
        "why": "Requiring the exact client name upfront and authorizing only one submission prevents ATS fee-ownership disputes that get candidates auto-rejected."
      },
      {
        "text": "Letting three agencies submit same requisition",
        "correct": false,
        "why": "Duplicate agency submissions trigger legal fee conflicts that cause employers to drop the candidate."
      },
      {
        "text": "Sharing target minimum salary in email",
        "correct": false,
        "why": "Stating your rock-bottom salary floor upfront anchors downstream negotiations downward."
      },
      {
        "text": "Signing blanket exclusives without reading terms",
        "correct": false,
        "why": "Overbroad representation agreements can restrict you from applying directly across multiple employers."
      }
    ]
  },
  {
    "quizId": "l9-q1",
    "lessonNum": "0009",
    "lessonHref": "lessons/0009-cold-outreach-followups-and-comp-deflection.html",
    "tag": "Outreach Structure · Sourcer Conversion",
    "prompt": "Which cold note to an in-house Mid-Tech or Big Tech sourcer converts into phone screens at the highest rate?",
    "code": "msg = f\"{jht_title_yoe}. Applied to {req_id}. {xyz_metric} + {github_url}. Open to 10m chat?\"",
    "options": [
      {
        "text": "Four-sentence pitch naming role and impact",
        "correct": true,
        "why": "Citing the exact Req ID you already applied to alongside 1–2 YoE Kotlin/Spring Boot proof lets a sourcer advance your ATS record in seconds."
      },
      {
        "text": "Seven-paragraph autobiography covering high school projects",
        "correct": false,
        "why": "Walls of biographical text exceed mobile previews and get archived unread."
      },
      {
        "text": "One-word greeting asking for open roles",
        "correct": false,
        "why": "Vague 'Any openings?' pings shift all matching work onto the sourcer and receive near-zero replies."
      },
      {
        "text": "Follow-up ping sent every four hours",
        "correct": false,
        "why": "Same-day pinging triggers spam perception and damages professional goodwill."
      }
    ]
  },
  {
    "quizId": "l9-q2",
    "lessonNum": "0009",
    "lessonHref": "lessons/0009-cold-outreach-followups-and-comp-deflection.html",
    "tag": "Phone Screen · Salary Deflection",
    "prompt": "During a 15-minute intro call for a 2027 Mid-Tech role, the recruiter asks 'What salary are you currently making or targeting?' What preserves leverage?",
    "code": "def handle_early_comp_screen():\n    return \"Ask for the requisition's leveled total-comp band first\"",
    "options": [
      {
        "text": "Deflecting gently until team scope aligns",
        "correct": true,
        "why": "Politely requesting the role's budgeted band first avoids anchoring on your 1-YoE salary and keeps the top of the L4 band open."
      },
      {
        "text": "Quoting your current base salary immediately",
        "correct": false,
        "why": "Disclosing a 1-YoE junior salary anchors your 2-YoE Mid-Tech offer tens of thousands below market."
      },
      {
        "text": "Accepting the lowest range band verbally",
        "correct": false,
        "why": "Agreeing early to the bottom of the band undercuts your post-onsite counter-offer leverage."
      },
      {
        "text": "Refusing to speak unless guaranteed L5",
        "correct": false,
        "why": "Combative ultimatums before technical rounds end the process prematurely."
      }
    ]
  },
  {
    "quizId": "l9-q3",
    "lessonNum": "0009",
    "lessonHref": "lessons/0009-cold-outreach-followups-and-comp-deflection.html",
    "tag": "CRM Cadence · Follow-Up Timing",
    "prompt": "A recruiter expressed interest or went quiet after receiving your req ID note. Which follow-up schedule balances persistence with professionalism?",
    "code": "FOLLOW_UP_BUSINESS_DAYS = [5, 12]  # Max 2 concise nudges, then move forward",
    "options": [
      {
        "text": "Polite bump after five business days",
        "correct": true,
        "why": "A brief 2-sentence nudge at 5 business days (and one final check at ~12 business days) rescues buried threads cleanly."
      },
      {
        "text": "Daily automated LinkedIn DMs for weeks",
        "correct": false,
        "why": "Daily automated DMs read like spam bots and burn bridges across recruiting orgs."
      },
      {
        "text": "Complaining publicly about slow recruiting teams",
        "correct": false,
        "why": "Public complaints signal high interpersonal risk to hiring teams."
      },
      {
        "text": "Never following up after initial screen",
        "correct": false,
        "why": "Sourcers juggle 15–25 active reqs; zero follow-up forfeits easy callbacks."
      }
    ]
  },
  {
    "quizId": "l10-q1",
    "lessonNum": "0010",
    "lessonHref": "lessons/0010-employee-referral-engine-and-communities.html",
    "tag": "ATS Attribution · Referral Mechanics",
    "prompt": "What is the exact operational benefit of a genuine internal employee referral inside a Mid-Tech or FAANG ATS?",
    "code": "if referral_token_used and not candidate_already_in_req(email, req_id):\n    route_to(\"PRIORITIZED_HUMAN_SOURCER_QUEUE\")",
    "options": [
      {
        "text": "Referrals bypass crowded cold ATS queues",
        "correct": true,
        "why": "Submitting through an employee's referral token before applying cold places your profile into a prioritized human-reviewed queue."
      },
      {
        "text": "Referrals skip every technical coding interview",
        "correct": false,
        "why": "Referred candidates still pass the exact same DSA, AI-coding, System Design, and behavioral bar."
      },
      {
        "text": "Referrals guarantee immediate Senior L5 placement",
        "correct": false,
        "why": "Hiring committees determine L4 vs L5 strictly from interview loop performance and scope evidence."
      },
      {
        "text": "Referrals replace background checks at onboarding",
        "correct": false,
        "why": "Employment dates and titles are verified identically during pre-hire background checks."
      }
    ]
  },
  {
    "quizId": "l10-q2",
    "lessonNum": "0010",
    "lessonHref": "lessons/0010-employee-referral-engine-and-communities.html",
    "tag": "Endorsement Weight · Target Selection",
    "prompt": "Which referral source carries genuine credibility with a Big Tech recruiter reviewing internal referral notes?",
    "code": "referrer_credibility = {\n  \"former_jht_coworker_or_vetted_alum\": \"HIGH\",\n  \"anonymous_paid_referral_stranger\": \"NONE\"\n}",
    "options": [
      {
        "text": "Alumni or former colleagues verifying craft",
        "correct": true,
        "why": "Former teammates, classmates, or engineers who inspected your GitHub and chatted with you can write specific technical endorsements."
      },
      {
        "text": "Random strangers asked only for referrals",
        "correct": false,
        "why": "Cold referral begging produces 'I do not know this candidate' flags that carry zero priority weight."
      },
      {
        "text": "Company executives never met in person",
        "correct": false,
        "why": "C-suite and VP leaders do not process cold IC referral requests."
      },
      {
        "text": "Automated bot accounts selling referral links",
        "correct": false,
        "why": "Paid referral marketplaces violate corporate policies and get discounted or flagged by recruiting ops."
      }
    ]
  },
  {
    "quizId": "l10-q3",
    "lessonNum": "0010",
    "lessonHref": "lessons/0010-employee-referral-engine-and-communities.html",
    "tag": "Sequence Discipline · Referral vs Cold Apply",
    "prompt": "You spot an ideal 2027 L4 Android/Kotlin role at Google and have a warm university alum on another Google team. What is the right sequence?",
    "code": "# Sequence matters: Google/Greenhouse block retroactive referral credit once applied!",
    "options": [
      {
        "text": "Securing referral token before submitting application",
        "correct": true,
        "why": "Waiting 24–48h to get the alum's referral invite link (and sending them your Req ID + 3-sentence blurb) locks in priority queue routing."
      },
      {
        "text": "Submitting online first then requesting referral",
        "correct": false,
        "why": "Applying cold first registers your email on the req and blocks retroactive referral attribution in most ATSs."
      },
      {
        "text": "Attaching resume demanding referral in message",
        "correct": false,
        "why": "Leading with a transactional demand before reconnecting hurts response rates."
      },
      {
        "text": "Messaging twenty engineers across random teams",
        "correct": false,
        "why": "Mass-messaging employees inside the same company triggers internal awkwardness and spam reports."
      }
    ]
  },
  {
    "quizId": "l11-q1",
    "lessonNum": "0011",
    "lessonHref": "lessons/0011-frontier-ai-agents-and-web-crawlers.html",
    "tag": "Tier-1 Ingestion · Public ATS JSON",
    "prompt": "You want your Python worker to poll 150 Greenhouse and Ashby scale-ups every 4 hours with minimal bandwidth and zero browser overhead. What is optimal?",
    "code": "gh = f\"https://boards-api.greenhouse.io/v1/boards/{token}/jobs?content=true\"\nashby = f\"https://api.ashbyhq.com/posting-api/job-board/{board}?includeCompensation=true\"",
    "options": [
      {
        "text": "Unauthenticated Greenhouse boards-api JSON plus content",
        "correct": true,
        "why": "Polling public JSON endpoints with `?content=true` (and ETag headers) fetches full JDs and Ashby comp bands in milliseconds without headless Chromium."
      },
      {
        "text": "Scraping rendered JavaScript pages without caching",
        "correct": false,
        "why": "Launching 150 headless browser instances every 4 hours wastes RAM/CPU and risks WAF rate-limiting."
      },
      {
        "text": "Parsing compressed binary screenshots via OCR",
        "correct": false,
        "why": "Running vision OCR on structured web job boards introduces needless latency and text errors."
      },
      {
        "text": "Manual copy-pasting from LinkedIn search tabs",
        "correct": false,
        "why": "Manual copying cannot monitor 150+ Mid-Tech boards for sub-24h freshness."
      }
    ]
  },
  {
    "quizId": "l11-q2",
    "lessonNum": "0011",
    "lessonHref": "lessons/0011-frontier-ai-agents-and-web-crawlers.html",
    "tag": "Tier-2 Crawling · Crawl4AI + Stagehand",
    "prompt": "You need to extract structured `min_yoe`, `stack`, and `sponsorship` fields from 40 custom JS-rendered career portals whose CSS classes change monthly. Which stack stays resilient?",
    "code": "class ExtractedJob(BaseModel):\n    title: str\n    min_yoe: int | None\n    stack_tags: list[str]\n    canonical_url: str",
    "options": [
      {
        "text": "Crawl4AI Markdown feeding Stagehand Pydantic extraction",
        "correct": true,
        "why": "Crawl4AI renders JS portals into clean Markdown while Stagehand/LLM schema extraction populates typed Pydantic models without brittle XPath/CSS selectors."
      },
      {
        "text": "Hardcoding brittle CSS paths across sites",
        "correct": false,
        "why": "Site-specific CSS class selectors break silently whenever frontend bundles recompile."
      },
      {
        "text": "Ignoring dynamic JS rendering on portals",
        "correct": false,
        "why": "Plain HTTP GETs on Workday or SPA career portals return empty `<div id='root'></div>` shells."
      },
      {
        "text": "Downloading gigabytes of images per page",
        "correct": false,
        "why": "Fetching hero videos and marketing images wastes bandwidth and adds zero JD text signal."
      }
    ]
  },
  {
    "quizId": "l11-q3",
    "lessonNum": "0011",
    "lessonHref": "lessons/0011-frontier-ai-agents-and-web-crawlers.html",
    "tag": "Eval Engineering · Frontier Baseline",
    "prompt": "Why should you benchmark your JD-scoring and extraction prompts on frontier APIs across 50 real JDs before migrating bulk runs local?",
    "code": "# 1) Generate 50 verified golden JSON outputs via Claude / Gemini / Codex\n# 2) Assert local 128GB Qwen3-Coder / Muse Glimmer matches >= 95% schema accuracy!",
    "options": [
      {
        "text": "Prototyping schema evals on frontier APIs first",
        "correct": true,
        "why": "Establishing a 50-JD golden evaluation set on frontier models lets you measure exact accuracy regressions when quantizing or switching local 128GB models."
      },
      {
        "text": "Fine-tuning custom LoRA weights before inspecting data",
        "correct": false,
        "why": "Training LoRA adapters before defining schemas or collecting eval examples wastes compute on unverified targets."
      },
      {
        "text": "Running unvalidated local 7B prompts in production",
        "correct": false,
        "why": "Small unbenchmarked models frequently hallucinate YoE requirements or drop visa restrictions."
      },
      {
        "text": "Hardcoding brittle regular expressions for every portal",
        "correct": false,
        "why": "Regexes fail on nuanced phrases like '2+ years commercial Kotlin or equivalent JVM backend experience'."
      }
    ]
  },
  {
    "quizId": "l12-q1",
    "lessonNum": "0012",
    "lessonHref": "lessons/0012-local-128gb-inference-m5-max-and-ryzen-ai-max.html",
    "tag": "Hardware Physics · Memory Bandwidth",
    "prompt": "You run the exact same 4-bit 70B dense model on your Apple M5 Max (128GB) and AMD Ryzen AI Max+ 395 (128GB). Why does the M5 Max decode tokens roughly 2.3x faster?",
    "code": "# Single-stream autoregressive decode reads active model weights every token:\n# M5 Max (40c GPU) = ~614 GB/s vs Ryzen AI Max+ 395 = ~256 GB/s",
    "options": [
      {
        "text": "M5 Max 614GB/s drives faster decode",
        "correct": true,
        "why": "Single-batch LLM token generation is memory-bandwidth bound; ~614 GB/s vs ~256 GB/s directly scales token-per-second throughput."
      },
      {
        "text": "Ryzen AI Max lacks unified RAM",
        "correct": false,
        "why": "Strix Halo features 128GB unified LPDDR5X memory shared between Zen 5 cores and its 40-CU Radeon 8060S iGPU."
      },
      {
        "text": "M5 Max requires Linux ROCm drivers",
        "correct": false,
        "why": "Apple Silicon runs macOS Metal and Apple's native MLX framework rather than AMD ROCm."
      },
      {
        "text": "Both chips share PCIe 8GB VRAM",
        "correct": false,
        "why": "Both workstations use 128GB unified memory architectures rather than narrow 8GB discrete PCIe cards."
      }
    ]
  },
  {
    "quizId": "l12-q2",
    "lessonNum": "0012",
    "lessonHref": "lessons/0012-local-128gb-inference-m5-max-and-ryzen-ai-max.html",
    "tag": "Linux ROCm & llama-server · Strix Halo",
    "prompt": "You want to load a 72GB Q4 `Qwen3.5-122B-A10B` GGUF model with a 64K context window on your Ryzen AI Max+ 395 Linux server without OOM or CLI flag errors. Which setup works?",
    "code": "# BIOS UMA = 512MB + GRUB: ttm.pages_limit=30720000 ttm.page_pool_size=30720000\nexport ROCBLAS_USE_HIPBLASLT=1\n./llama-server -m qwen3.5-122b.gguf --port 8080 -ngl 99 --flash-attn on -c 65536",
    "options": [
      {
        "text": "Unlocking ttm.pages_limit with hipBLASLt and Flash-Attention on",
        "correct": true,
        "why": "`ttm.pages_limit` expands Linux GTT past the 64GB default to ~120GB, `hipBLASLt` speeds prefill, and `--flash-attn on` satisfies modern llama-server syntax."
      },
      {
        "text": "Using deprecated amdgpu.gttsize with bare --flash-attn flag",
        "correct": false,
        "why": "`amdgpu.gttsize` is deprecated on modern kernels, and passing bare `--flash-attn` before `-c` crashes `llama-server` argument parsing."
      },
      {
        "text": "Running unaccelerated CPU-only Python loops without ROCm",
        "correct": false,
        "why": "Leaving the 40-CU Radeon 8060S idle forfeits GPU prefill acceleration on long job descriptions."
      },
      {
        "text": "Locking BIOS static VRAM allocation at 64GB",
        "correct": false,
        "why": "Hard-carving 64GB in BIOS still leaves too little VRAM for a 72GB model while permanently starving Linux system RAM."
      }
    ]
  },
  {
    "quizId": "l12-q3",
    "lessonNum": "0012",
    "lessonHref": "lessons/0012-local-128gb-inference-m5-max-and-ryzen-ai-max.html",
    "tag": "Hybrid Router · Structured Output",
    "prompt": "Which client pattern lets `SignalApply` switch cleanly between Claude/Gemini/Codex and your local 128GB servers without JSON parsing failures?",
    "code": "resp = openai_client.chat.completions.create(\n    model=os.getenv(\"LLM_MODEL\"),\n    messages=msgs,\n    response_format={\"type\": \"json_schema\", \"json_schema\": JobScore.model_json_schema()}\n)",
    "options": [
      {
        "text": "Standardized OpenAI-compatible port 8080 endpoint routing",
        "correct": true,
        "why": "Using the OpenAI `/v1/chat/completions` contract on port 8080 with `json_schema` (GBNF grammar decoding) guarantees valid Pydantic JSON across cloud and local nodes."
      },
      {
        "text": "Coupling modules directly to vendor-specific SDKs",
        "correct": false,
        "why": "Scattering proprietary SDK calls across crawlers forces rewrites when shifting bulk workloads local."
      },
      {
        "text": "Parsing free-form Markdown prose with regexes",
        "correct": false,
        "why": "Unconstrained local chat outputs add conversational preambles that break fragile regex extractors."
      },
      {
        "text": "Running unquantized FP16 120B across swap",
        "correct": false,
        "why": "Unquantized FP16 120B (~240GB) thrashes NVMe swap and collapses throughput by 100x."
      }
    ]
  },
  {
    "quizId": "l13-q1",
    "lessonNum": "0013",
    "lessonHref": "lessons/0013-auto-apply-engineering-honeypots-and-ban-survival.html",
    "tag": "DOM Safety · ATS Honeypots",
    "prompt": "Your Playwright pre-fill worker opens a Greenhouse/Workday form. Which check prevents filling invisible anti-bot honeypot inputs?",
    "code": "box = await field.bounding_box()\nif await field.is_visible() and box and box[\"width\"] > 8 and box[\"height\"] > 8:\n    await field.fill(answer)",
    "options": [
      {
        "text": "Checking visibility plus non-zero bounding boxes",
        "correct": true,
        "why": "Confirming `is_visible()`, non-zero opacity/`aria-hidden`, and real pixel dimensions (>8px) skips hidden CSS trap inputs reliably."
      },
      {
        "text": "Iterating every input element in document",
        "correct": false,
        "why": "Filling every `<input>` node hits zero-height and off-screen honeypot fields, flagging your submission as bot spam."
      },
      {
        "text": "Passing force=True on Playwright fill calls",
        "correct": false,
        "why": "`force=True` disables Playwright's built-in visibility and actionability protections, writing directly into hidden traps."
      },
      {
        "text": "Checking only whether type != 'hidden'",
        "correct": false,
        "why": "ATS honeypots routinely use `<input type='text'>` concealed with CSS opacity, clipping, or negative coordinates."
      }
    ]
  },
  {
    "quizId": "l13-q2",
    "lessonNum": "0013",
    "lessonHref": "lessons/0013-auto-apply-engineering-honeypots-and-ban-survival.html",
    "tag": "Access Controls · Verification Gates",
    "prompt": "While pre-filling an application portal, your Playwright session encounters a CAPTCHA, Turnstile challenge, or 2FA prompt. What must your runner do?",
    "code": "if await has_verification_gate(page):\n    await persist_storage_state(context)\n    await pause_for_human_handoff(job_id)",
    "options": [
      {
        "text": "Pausing cleanly for human CAPTCHA handoff",
        "correct": true,
        "why": "Preserving session state and pausing for human completion keeps your pipeline compliant, reliable, and safe from account or IP bans."
      },
      {
        "text": "Deploying automated CAPTCHA cracking solver scripts",
        "correct": false,
        "why": "Attempting to defeat CAPTCHAs or anti-bot gates violates platform boundaries and triggers bans."
      },
      {
        "text": "Hammering login endpoints fifty times hourly",
        "correct": false,
        "why": "Rapid automated auth retries lock accounts and trip WAF protections."
      },
      {
        "text": "Spoofing employee corporate SSO security tokens",
        "correct": false,
        "why": "Spoofing authentication credentials violates security boundaries completely."
      }
    ]
  },
  {
    "quizId": "l13-q3",
    "lessonNum": "0013",
    "lessonHref": "lessons/0013-auto-apply-engineering-honeypots-and-ban-survival.html",
    "tag": "Resume Integrity · Truth Subset Guard",
    "prompt": "Your local 128GB model selects and orders bullets for a 2027 Spring Boot role. Which deterministic unit check prevents hallucinated resume claims?",
    "code": "assert set(tailored.skills).issubset(master_profile.verified_skills)\nassert tailored.dates == master_profile.verified_dates",
    "options": [
      {
        "text": "Asserting tailored skills exist in profile",
        "correct": true,
        "why": "Enforcing a Python/Java `issubset` invariant guarantees the LLM only highlights verified Kotlin, Compose, Java, and Spring Boot skills you actually own."
      },
      {
        "text": "Allowing LLM rewrites to invent Rust",
        "correct": false,
        "why": "Unverified skills implode during technical screens and cause permanent recruiter blacklisting."
      },
      {
        "text": "Replacing 1YoE JHT dates with 5YoE",
        "correct": false,
        "why": "Falsifying employment tenure fails standard pre-onboarding background verification."
      },
      {
        "text": "Submitting static untailored PDFs across boards",
        "correct": false,
        "why": "Refusing to select track-specific verified bullets leaves your strongest Android or Spring Boot proof buried."
      }
    ]
  },
  {
    "quizId": "l14-q1",
    "lessonNum": "0014",
    "lessonHref": "lessons/0014-dsa-oas-and-ai-assisted-coding-rounds.html",
    "tag": "2027 Onsite · AI-Enabled Coding Round",
    "prompt": "In Meta's 60-minute multi-file CoderPad round with a sandboxed AI assistant, which workflow scores 'Strong Hire' on the AI-fluency rubric?",
    "code": "# Multi-file repo (12 files + pytest/JUnit suite) + sandboxed LLM chat panel\n# Goal: Extend feature cleanly across 3 modules without breaking invariants",
    "options": [
      {
        "text": "Writing failing tests before prompting incrementally",
        "correct": true,
        "why": "Tracing existing modules first, locking behavior in unit tests, prompting for small scoped diffs, and auditing edge cases proves senior engineering ownership."
      },
      {
        "text": "Pasting unverified multi-file AI dumps blindly",
        "correct": false,
        "why": "Blind copy-pasting introduces subtle regressions and fails the output-validation and code-ownership rubric immediately."
      },
      {
        "text": "Refusing sandboxed AI tools on principle",
        "correct": false,
        "why": "Multi-part AI rounds are calibrated assuming effective AI leverage; refusing the tool often leaves Part 3 unfinished."
      },
      {
        "text": "Asking AI for entire app architecture",
        "correct": false,
        "why": "Overbroad prompts produce hallucinated imports and incompatible signatures across multi-file codebases."
      }
    ]
  },
  {
    "quizId": "l14-q2",
    "lessonNum": "0014",
    "lessonHref": "lessons/0014-dsa-oas-and-ai-assisted-coding-rounds.html",
    "tag": "No-AI DSA · Grind 75 Execution",
    "prompt": "During a classic 45-minute no-AI Google or Amazon DSA round, what differentiates an L4/L5 pass from a borderline reject when both candidates write working code?",
    "code": "// Problem: Merge K sorted telemetry streams / Sliding Window rate limiter\n// Candidate must demonstrate algorithmic clarity + production hygiene",
    "options": [
      {
        "text": "Stating loop invariants and complexity aloud",
        "correct": true,
        "why": "Confirming constraints upfront, stating data-structure invariants, dry-running empty/skewed edge cases, and proving exact time/space Big-O earns clean hire signals."
      },
      {
        "text": "Memorizing LeetCode solutions without explaining tradeoffs",
        "correct": false,
        "why": "Reciting memorized code breaks down as soon as the interviewer mutates a constraint in the follow-up."
      },
      {
        "text": "Coding silently for thirty straight minutes",
        "correct": false,
        "why": "Silent coding prevents the interviewer from course-correcting misunderstandings or crediting your reasoning."
      },
      {
        "text": "Skipping edge cases and null inputs",
        "correct": false,
        "why": "Unhandled empty collections, integer overflows, or single-node graphs sink otherwise correct algorithms."
      }
    ]
  },
  {
    "quizId": "l14-q3",
    "lessonNum": "0014",
    "lessonHref": "lessons/0014-dsa-oas-and-ai-assisted-coding-rounds.html",
    "tag": "Mid-Tech Loops · Scoped Take-Homes",
    "prompt": "A 2027 Mid-Tech scale-up sends a 3-hour Android Compose or Spring Boot take-home followed by a live extension round. How should you scope it?",
    "code": "take_home_budget_hours = 3.5\n# Follow-up round: Live 45m screen-share adding caching/pagination without AI",
    "options": [
      {
        "text": "Timeboxing clean architecture tests plus README",
        "correct": true,
        "why": "Shipping clean layer boundaries, high-value unit/integration tests, and a short README listing production next-steps sets you up to ace the live extension round."
      },
      {
        "text": "Building twenty unfinished screens without tests",
        "correct": false,
        "why": "Sprawling untested features signal poor prioritization and make live refactoring painful."
      },
      {
        "text": "Submitting unreviewed AI boilerplate lacking documentation",
        "correct": false,
        "why": "If you cannot explain or modify generated abstractions live without AI, interviewers fail the debrief immediately."
      },
      {
        "text": "Hardcoding local file paths breaking Gradle",
        "correct": false,
        "why": "A submission that fails `./gradlew test` or `./mvnw test` on the reviewer's machine is an instant rejection."
      }
    ]
  },
  {
    "quizId": "l15-q1",
    "lessonNum": "0015",
    "lessonHref": "lessons/0015-android-craft-and-spring-boot-4-interviews.html",
    "tag": "Android 2027 · Navigation 3 & Performance",
    "prompt": "In a 2027 Mid-Tech or Big Tech Android craft interview, which architectural pairing reflects modern Jetpack navigation and cold-start optimization?",
    "code": "val backStack = rememberNavBackStack(FeedRoute)\n// Paired with MacrobenchmarkRule generating baseline-prof.txt in CI",
    "options": [
      {
        "text": "Declarative state-list backstack plus Baseline Profiles",
        "correct": true,
        "why": "Navigation 3 treats the back stack as observable state (`SnapshotStateList`) for clean deep-link/multi-pane control, while Baseline Profiles AOT-compile startup paths."
      },
      {
        "text": "Launching GlobalScope coroutines with Eagerly everywhere",
        "correct": false,
        "why": "`GlobalScope` leaks work past lifecycle destruction and `SharingStarted.Eagerly` keeps upstream sensors/queries running in background."
      },
      {
        "text": "Using StateFlow for one-shot navigation toasts",
        "correct": false,
        "why": "`StateFlow` replays sticky state across configuration changes; navigation belongs in state-list routes or explicitly consumed UI state."
      },
      {
        "text": "Mutating Compose state from background threads",
        "correct": false,
        "why": "Unsynchronized snapshot mutations across background threads risk frame corruption unless snapshot-aware APIs or main-safe flows are used."
      }
    ]
  },
  {
    "quizId": "l15-q2",
    "lessonNum": "0015",
    "lessonHref": "lessons/0015-android-craft-and-spring-boot-4-interviews.html",
    "tag": "Spring Boot 4 · JPA N+1 Elimination",
    "prompt": "Your Spring Boot endpoint loads 100 `JobPosting` rows and reads `job.getCompany().getName()` in a mapper, triggering 101 SQL queries. What is the clean fix?",
    "code": "@Query(\"SELECT j FROM JobPosting j JOIN FETCH j.company WHERE j.score >= :min\")\nList<JobPosting> findTopScoredWithCompany(@Param(\"min\") int min);",
    "options": [
      {
        "text": "JOIN FETCH or EntityGraph batching queries",
        "correct": true,
        "why": "Using JPQL `JOIN FETCH`, `@EntityGraph`, or DTO projections collapses 101 lazy round-trips into a single predictable SQL join."
      },
      {
        "text": "Enabling Open Session in View globally",
        "correct": false,
        "why": "OSIV is an anti-pattern that holds HikariCP connections open during JSON serialization and hides N+1 bottlenecks."
      },
      {
        "text": "Fetching full entities inside nested loops",
        "correct": false,
        "why": "Repository calls inside loops directly cause N+1 latency spikes under load."
      },
      {
        "text": "Turning off HikariCP connection pool bounds",
        "correct": false,
        "why": "Unbounded DB pools exhaust PostgreSQL memory and lock tables under virtual-thread concurrency."
      }
    ]
  },
  {
    "quizId": "l15-q3",
    "lessonNum": "0015",
    "lessonHref": "lessons/0015-android-craft-and-spring-boot-4-interviews.html",
    "tag": "Spring AOP · @Transactional Self-Invocation",
    "prompt": "Inside `OrderService`, non-transactional `submit()` calls `this.saveOutbox()` annotated with `@Transactional(REQUIRES_NEW)`, yet no transaction opens. Why?",
    "code": "public void submit(Order o) {\n    this.saveOutbox(o); // Direct internal method call on 'this'\n}",
    "options": [
      {
        "text": "Proxy bypass on same-class self-invocation calls",
        "correct": true,
        "why": "Spring's `@Transactional` interceptor wraps external bean proxy calls; invoking `this.saveOutbox()` internally skips the proxy completely."
      },
      {
        "text": "PostgreSQL rejecting all write operations automatically",
        "correct": false,
        "why": "The bug occurs in Spring's in-memory AOP dispatch before any JDBC statement reaches PostgreSQL."
      },
      {
        "text": "Spring Boot disabling transactions in production",
        "correct": false,
        "why": "Spring Boot auto-configures `PlatformTransactionManager` whenever `spring-boot-starter-data-jpa` is present."
      },
      {
        "text": "Checked exceptions triggering automatic rollbacks natively",
        "correct": false,
        "why": "By default Spring rolls back only on unchecked `RuntimeException`/`Error`, not checked exceptions — and here no proxy transaction started at all."
      }
    ]
  },
  {
    "quizId": "l16-q1",
    "lessonNum": "0016",
    "lessonHref": "lessons/0016-mobile-bff-and-backend-system-design.html",
    "tag": "Mobile System Design · Offline-First SSOT",
    "prompt": "In a Mobile System Design round, you must architect a workout-log and feed app that works smoothly on subway/gym Wi-Fi dead zones. Which data flow wins?",
    "code": "UI <-- StateFlow -- Repository <-- Room SSOT <-- WorkManager (Idempotency UUID + Backoff) --> API",
    "options": [
      {
        "text": "Room source-of-truth plus WorkManager sync retries",
        "correct": true,
        "why": "Rendering UI reactively from Room while queuing background mutations in WorkManager with UUID idempotency keys survives flaky networks and process death."
      },
      {
        "text": "Storing feeds solely inside ViewModel RAM",
        "correct": false,
        "why": "Volatile ViewModel memory wipes unsent user workouts on OS process death or app restart."
      },
      {
        "text": "Polling remote REST APIs every second",
        "correct": false,
        "why": "1-second radio wakeups drain mobile battery rapidly and DDOS backend endpoints during reconnect storms."
      },
      {
        "text": "Loading ten thousand items without pagination",
        "correct": false,
        "why": "Unbounded payloads blow out mobile heap budgets and cause `CursorWindow` / Compose frame-drop failures."
      }
    ]
  },
  {
    "quizId": "l16-q2",
    "lessonNum": "0016",
    "lessonHref": "lessons/0016-mobile-bff-and-backend-system-design.html",
    "tag": "Backend System Design · Dual-Write Trap",
    "prompt": "A Spring Boot service saves an application record in PostgreSQL and publishes a `JobApplied` Kafka event. How do you prevent lost events or duplicate writes on crashes?",
    "code": "@Transactional\npublic void apply(Application a, UUID idemKey) {\n    appRepo.insertIfAbsent(a, idemKey);\n    outboxRepo.save(OutboxEvent.of(a)); // Atomic ACID transaction!\n}",
    "options": [
      {
        "text": "Transactional Outbox pattern plus idempotency keys",
        "correct": true,
        "why": "Committing state and the outbox row in one Postgres transaction guarantees at-least-once event publication, while idempotency keys deduplicate retries."
      },
      {
        "text": "Two-phase network commits across five microservices",
        "correct": false,
        "why": "Cross-service XA/2PC locks degrade availability and latency severely under partial network partitions."
      },
      {
        "text": "Swallowing Kafka exceptions without retry queues",
        "correct": false,
        "why": "Ignoring broker errors silently drops downstream notifications after the database commit succeeds."
      },
      {
        "text": "Letting mobile retries create duplicate rows",
        "correct": false,
        "why": "Without client-generated idempotency keys, flaky gym/cellular retries create duplicate records."
      }
    ]
  },
  {
    "quizId": "l16-q3",
    "lessonNum": "0016",
    "lessonHref": "lessons/0016-mobile-bff-and-backend-system-design.html",
    "tag": "BFF & Storage · High-Scale Pagination",
    "prompt": "Your Spring Boot feed API serves millions of ranked job postings to mobile clients scrolling deep pages. Which pagination and indexing design stays fast?",
    "code": "SELECT id, title, score FROM jobs\nWHERE active = true AND (score, id) < (:lastScore, :lastId)\nORDER BY score DESC, id DESC LIMIT 25;",
    "options": [
      {
        "text": "Keyset cursor pagination with composite indexes",
        "correct": true,
        "why": "Seek/cursor pagination `(score, id) < (...)` backed by a matching composite B-Tree index runs in O(log N) without skipping/duplicating live feed rows."
      },
      {
        "text": "OFFSET pagination scanning ten million rows",
        "correct": false,
        "why": "`OFFSET 500000` forces PostgreSQL to scan and discard 500,000 rows per request and drifts when new items insert."
      },
      {
        "text": "Returning fifty megabyte unpaginated JSON blobs",
        "correct": false,
        "why": "Massive JSON payloads saturate server egress and crash mobile clients with OutOfMemoryError."
      },
      {
        "text": "Caching mutable user state without invalidation",
        "correct": false,
        "why": "Infinite unversioned caches serve stale application statuses after user mutations."
      }
    ]
  },
  {
    "quizId": "l17-q1",
    "lessonNum": "0017",
    "lessonHref": "lessons/0017-senior-l5-behavioral-team-match-and-leveling.html",
    "tag": "Hiring Committee · L4 vs L5 Scope",
    "prompt": "Which behavioral STAR evidence separates a Senior Big Tech (L5/E5/L6) hire from a solid Mid-Level (L4/E4/L5) hire?",
    "code": "l5_signals = [\"ambiguous_rfc\", \"cross_team_tradeoffs\", \"incident_ownership\", \"mentoring_l3_l4\"]",
    "options": [
      {
        "text": "Quantified tradeoffs, cross-team alignment, conflict resolution",
        "correct": true,
        "why": "Senior rubrics require resolving ambiguous multi-team problems via data-backed design tradeoffs and elevating surrounding engineers."
      },
      {
        "text": "Describing team wins using only 'we'",
        "correct": false,
        "why": "Habitual 'we' phrasing hides your individual technical decisions and triggers conservative down-leveling."
      },
      {
        "text": "Highlighting fast solo delivery without metrics",
        "correct": false,
        "why": "Fast isolated coding without cross-team scope or post-launch metrics calibrates at L3/L4."
      },
      {
        "text": "Recounting routine Jira tickets resolved cleanly",
        "correct": false,
        "why": "Executing pre-scoped tickets proves junior reliability rather than senior problem framing."
      }
    ]
  },
  {
    "quizId": "l17-q2",
    "lessonNum": "0017",
    "lessonHref": "lessons/0017-senior-l5-behavioral-team-match-and-leveling.html",
    "tag": "Post-Onsite · Google & Meta Team Match",
    "prompt": "You cleared Hiring Committee at Google or Meta and entered the Team Matching pool. How does your dual stack accelerate getting a signed offer?",
    "code": "matchable_orgs = [\"Android Client\", \"Kotlin Multiplatform\", \"Mobile BFF\", \"Java/Kotlin Backend\"]",
    "options": [
      {
        "text": "Pitching dual Android and JVM versatility",
        "correct": true,
        "why": "Demonstrating production Kotlin/Compose craft alongside Java/Kotlin Spring Boot backend readiness opens headcount across both mobile and backend orgs."
      },
      {
        "text": "Treating Hiring Committee pass as offer",
        "correct": false,
        "why": "Without a matched Hiring Manager claiming headcount, HC approval expires without a written offer."
      },
      {
        "text": "Showing zero curiosity about team roadmaps",
        "correct": false,
        "why": "Hiring managers reject passive candidates in Team Match calls when competing matches show strong product ownership."
      },
      {
        "text": "Rejecting backend BFF or platform squads",
        "correct": false,
        "why": "Dismissing high-scale BFF or JVM backend squads needlessly shrinks your match surface area and L5 promo runway."
      }
    ]
  },
  {
    "quizId": "l17-q3",
    "lessonNum": "0017",
    "lessonHref": "lessons/0017-senior-l5-behavioral-team-match-and-leveling.html",
    "tag": "Level Defense · Anti-Downleveling",
    "prompt": "How do experienced candidates protect themselves against an unnecessary down-level during Mid-Tech and Big Tech evaluations?",
    "code": "// Down-leveling usually stems from weak System Design depth OR L3/L4-scoped behavioral stories",
    "options": [
      {
        "text": "Defending L4/L5 scope with design artifacts",
        "correct": true,
        "why": "Preparing stories anchored in RFC tradeoffs, failure recovery, cross-team alignment, and concrete metrics prevents interviewers from defaulting to a lower band."
      },
      {
        "text": "Accepting L3 down-level at four YoE",
        "correct": false,
        "why": "Taking an entry-level L3 seat at 4+ YoE sacrifices massive equity and adds ~2 years before re-reaching Senior scope."
      },
      {
        "text": "Arguing leveling without quantified system metrics",
        "correct": false,
        "why": "Compensation and hiring committees only overturn conservative leveling when backed by concrete scope and interview rubric evidence."
      },
      {
        "text": "Ignoring eighteen-month Big Tech promo lag",
        "correct": false,
        "why": "Recruiters often pitch 'easy 6-month promos,' whereas real Big Tech promo cycles typically take 18–30+ months."
      }
    ]
  },
  {
    "quizId": "l18-q1",
    "lessonNum": "0018",
    "lessonHref": "lessons/0018-offer-math-and-compensation-negotiation.html",
    "tag": "Comp Committee · Flexible Levers",
    "prompt": "A recruiter notes your base salary is already capped at the L4/L5 ceiling. Which levers still carry the highest upside in counter-offers?",
    "code": "levers = {\"base\": \"capped\", \"rsu_4yr_grant\": \"flexible\", \"sign_on_cash\": \"flexible\"}",
    "options": [
      {
        "text": "RSU equity grant plus sign-on bonus",
        "correct": true,
        "why": "Comp committees routinely authorize 15–40% larger 4-year RSU grants and Year-1/2 sign-on cash even when base salary hits a rigid band ceiling."
      },
      {
        "text": "Demanding forty percent base salary override",
        "correct": false,
        "why": "Pushing exclusively on capped base salary stalls approval when equity and sign-on cash can deliver the exact same annual TC."
      },
      {
        "text": "Asking for extra vacation days instead",
        "correct": false,
        "why": "Corporate PTO policies are fixed company-wide and cannot be customized by technical recruiters."
      },
      {
        "text": "Signing first verbal offer without countering",
        "correct": false,
        "why": "Initial offers almost always reserve budgeted RSU and sign-on headroom for polite negotiation."
      }
    ]
  },
  {
    "quizId": "l18-q2",
    "lessonNum": "0018",
    "lessonHref": "lessons/0018-offer-math-and-compensation-negotiation.html",
    "tag": "Negotiation Posture · Closing Leverage",
    "prompt": "Which counter-offer framing gives your recruiter the strongest ammunition to win compensation-committee sign-off?",
    "code": "pitch = f\"Team is #1 choice; at {target_rsu} RSU + {target_signon} sign-on, I sign today.\"",
    "options": [
      {
        "text": "Anchoring on competing offers and readiness",
        "correct": true,
        "why": "Combining truthful market/competing anchors with an unambiguous commitment to sign gives recruiters certainty that committee approval closes the req."
      },
      {
        "text": "Fabricating fake competing offer letter figures",
        "correct": false,
        "why": "Bluffing with fabricated letters risks verification checks and immediate offer revocation."
      },
      {
        "text": "Sharing your lowest acceptable salary number",
        "correct": false,
        "why": "Naming your floor ensures the revised offer stops right at your minimum."
      },
      {
        "text": "Threatening to decline unless answered immediately",
        "correct": false,
        "why": "Aggressive ultimatums alienate the hiring manager before Day 1."
      }
    ]
  },
  {
    "quizId": "l18-q3",
    "lessonNum": "0018",
    "lessonHref": "lessons/0018-offer-math-and-compensation-negotiation.html",
    "tag": "Offer Normalization · Liquid vs Paper",
    "prompt": "You are comparing a Series B startup offer ($175K base + $200K paper ISOs) against a public Mid-Tech offer ($168K base + $160K liquid RSUs). How should you model them?",
    "code": "effective_equity = face_grant * (1.0 - illiquidity_haircut) # Haircut 50-70% + check 90d exercise window!",
    "options": [
      {
        "text": "Comparing risk-adjusted four-year TC on Levels.fyi",
        "correct": true,
        "why": "Discounting illiquid paper options (and checking 409A strike + 90-day exercise windows) against liquid quarterly RSUs reveals true expected annual cash value."
      },
      {
        "text": "Ignoring back-loaded or front-loaded vesting cliffs",
        "correct": false,
        "why": "Skipping year-by-year schedules hides steep Year-3 drops when front-loaded RSUs or Year-1/2 sign-ons expire."
      },
      {
        "text": "Treating one-time sign-on as recurring base",
        "correct": false,
        "why": "Sign-on bonuses do not compound into annual bonus percentages or Year-3 base pay."
      },
      {
        "text": "Valuing illiquid startup paper above cash",
        "correct": false,
        "why": "Private options carry dilution, liquidation-preference, and tax-exercise risks absent from public RSUs."
      }
    ]
  },
  {
    "quizId": "l19-q1",
    "lessonNum": "0019",
    "lessonHref": "lessons/0019-progression-playbook-jht-to-midtech-to-senior-bigtech.html",
    "tag": "Career Sequencing · 2-YoE Inflection",
    "prompt": "Why is the 2-YoE mark in 2027 the ideal inflection point to jump from a junior role into a Mid-Tech Android or Spring Boot scale-up?",
    "code": "trajectory = [\"1 YoE JHT Foundation\", \"2 YoE Mid-Tech Scale-Up (L4)\", \"5+ YoE Senior Big Tech (L5)\"]",
    "options": [
      {
        "text": "Moving at 2YoE for scale ownership",
        "correct": true,
        "why": "Crossing 2 YoE clears junior ATS filters, unlocks L4 Mid-Tech compensation, and puts you into distributed-scale RFC environments required for future L5 loops."
      },
      {
        "text": "Job-hopping every four months without shipping",
        "correct": false,
        "why": "Sub-year stints prevent multi-quarter ownership and trigger retention concerns."
      },
      {
        "text": "Waiting ten years without architectural scope",
        "correct": false,
        "why": "Repeating identical single-app tasks for a decade still fails Big Tech L5 System Design bars."
      },
      {
        "text": "Refusing Mid-Tech offers waiting for L5",
        "correct": false,
        "why": "Direct external L5 hires require ~5+ YoE of multi-team architecture scope; Mid-Tech L4 is the fastest bridge."
      }
    ]
  },
  {
    "quizId": "l19-q2",
    "lessonNum": "0019",
    "lessonHref": "lessons/0019-progression-playbook-jht-to-midtech-to-senior-bigtech.html",
    "tag": "Compound Evidence · Friday Brag Doc",
    "prompt": "Which low-friction weekly habit guarantees effortless Google XYZ resume updates and L5 STAR stories in 2027 and beyond?",
    "code": "every_friday_5_min -> append(brag_doc, [shipped, metric, design_tradeoff, cross_team_win])",
    "options": [
      {
        "text": "Weekly brag doc logging metrics tradeoffs",
        "correct": true,
        "why": "Recording fresh latency/reliability numbers, tradeoffs, and cross-team wins every Friday prevents memory decay over multi-year stretches."
      },
      {
        "text": "Scrambling before interviews remembering old bugs",
        "correct": false,
        "why": "Reconstructing metrics 18 months after the fact produces vague, unconvincing behavioral answers."
      },
      {
        "text": "Tracking only Jira ticket ID numbers",
        "correct": false,
        "why": "Internal ticket numbers mean nothing outside your company and omit measurable outcomes."
      },
      {
        "text": "Copying proprietary employer code onto GitHub",
        "correct": false,
        "why": "Publishing employer source code violates IP agreements; log anonymized metrics in a private brag doc and keep public repos 100% clean-room."
      }
    ]
  },
  {
    "quizId": "l19-q3",
    "lessonNum": "0019",
    "lessonHref": "lessons/0019-progression-playbook-jht-to-midtech-to-senior-bigtech.html",
    "tag": "IP & Moonlighting Hygiene · Clean Room",
    "prompt": "While employed at Johnson Health Tech, how must you build and host `SignalApply` and your portfolio repositories?",
    "code": "assert hardware in {\"personal_m5_max\", \"personal_strix_halo\"}\nassert used_employer_vpn_or_code is False",
    "options": [
      {
        "text": "Personal hardware off-hours zero employer code",
        "correct": true,
        "why": "Developing strictly on your own M5 Max / Ryzen AI Max+ 395 outside work hours with zero JHT assets keeps your open-source IP indisputably clean."
      },
      {
        "text": "Pushing personal commits from work laptop",
        "correct": false,
        "why": "Committing side projects from company-owned hardware or during work hours risks employer IP ownership claims."
      },
      {
        "text": "Importing internal BLE schemas into repos",
        "correct": false,
        "why": "Reusing proprietary company protocols in public GitHub repos breaches confidentiality obligations."
      },
      {
        "text": "Running crawlers through corporate office VPN",
        "correct": false,
        "why": "Routing personal web crawlers over corporate networks triggers security alerts and violates acceptable-use policies."
      }
    ]
  },
  {
    "quizId": "l20-q1",
    "lessonNum": "0020",
    "lessonHref": "lessons/0020-capstone-signalapply-end-to-end-architecture.html",
    "tag": "Slice A · Ingestion & Sequencing",
    "prompt": "Why should you ship Slice A (`CAP-1` Python ingestor + `CAP-3` Spring Boot 4 Postgres API) before building the full Android UI and auto-filler?",
    "code": "slice_a = [\"CAP-1: Direct JSON/MD Ingestor\", \"CAP-3: Spring Boot 4 + Testcontainers CI\"]",
    "options": [
      {
        "text": "Immediate job alerts plus backend proof",
        "correct": true,
        "why": "Slice A starts surfacing fresh <24h openings right away while putting a CI-tested Spring Boot 4 + PostgreSQL repo on your GitHub before outreach begins."
      },
      {
        "text": "Delaying job applications for six months",
        "correct": false,
        "why": "Over-building all five modules before applying misses early 2027 hiring waves."
      },
      {
        "text": "Scraping single career pages manually daily",
        "correct": false,
        "why": "Manual single-company checking misses hundreds of scale-up boards and generates zero portfolio code."
      },
      {
        "text": "Skipping deduplication and Testcontainers integration tests",
        "correct": false,
        "why": "Omitting unique constraints and Testcontainers leaves duplicate listings and weakens backend code reviews."
      }
    ]
  },
  {
    "quizId": "l20-q2",
    "lessonNum": "0020",
    "lessonHref": "lessons/0020-capstone-signalapply-end-to-end-architecture.html",
    "tag": "CAP-3 & CAP-4 · Dual-Stack Credibility",
    "prompt": "What makes `SignalApply` far more persuasive to 2027 Mid-Tech hiring managers than standalone tutorial repositories?",
    "code": "// Cohesive production architecture:\n// Spring Boot 4 (@ServiceConnection, Outbox, Keyset SQL) <-> Compose (Nav 3, Room SSOT, Baseline Profiles)",
    "options": [
      {
        "text": "Tested Spring Boot API syncing Compose",
        "correct": true,
        "why": "A real distributed system pairing Spring Boot 4/PostgreSQL/Testcontainers with an offline-first Compose/Navigation 3 client proves end-to-end ownership."
      },
      {
        "text": "Single static HTML file without persistence",
        "correct": false,
        "why": "Static pages demonstrate neither relational modeling, transaction boundaries, nor mobile state management."
      },
      {
        "text": "Storing credentials plaintext inside public Git",
        "correct": false,
        "why": "Committing secrets or plaintext credentials triggers immediate rejection during technical review."
      },
      {
        "text": "Omitting GitHub Actions and architecture diagrams",
        "correct": false,
        "why": "Repos lacking green CI badges and visual 60-second README diagrams fail initial screening."
      }
    ]
  },
  {
    "quizId": "l20-q3",
    "lessonNum": "0020",
    "lessonHref": "lessons/0020-capstone-signalapply-end-to-end-architecture.html",
    "tag": "CAP-5 · Resume Serialization",
    "prompt": "Once `SignalApply` is live on your 128GB cluster, which bullet format maximizes both ATS indexing and Engineering Manager curiosity?",
    "code": "\"Engineered SignalApply (Spring Boot 4, Java 25, PostgreSQL, Compose) ingesting 1.2K+ daily ATS postings with 92% @ServiceConnection Testcontainers coverage.\"",
    "options": [
      {
        "text": "Quantified pipeline throughput plus engineering metrics",
        "correct": true,
        "why": "Pairing exact 2027 stack keywords with real ingestion throughput and Testcontainers CI coverage satisfies both recruiter Boolean filters and senior engineers."
      },
      {
        "text": "Listing twenty libraries without throughput metrics",
        "correct": false,
        "why": "Unquantified library dumps fail Google's XYZ formula and show zero system scale."
      },
      {
        "text": "Labeling production architecture as beginner homework",
        "correct": false,
        "why": "Underselling a tested multi-service system wastes valuable 2-YoE Mid-Tech engineering signal."
      },
      {
        "text": "Claiming automated CAPTCHA bypasses on resumes",
        "correct": false,
        "why": "Never build or claim access-control bypasses; highlight compliant human-in-the-loop workflow engineering instead."
      }
    ]
  }
];
