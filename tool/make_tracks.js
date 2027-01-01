// Writes docs/tracks/NN-name.md and PROMPTS.md from the definitions below and docs/design/screens.js.
// Fails if a screen has no owner. Run: node tool/make_tracks.js
const fs = require('fs');
const path = require('path');
const repo = path.dirname(__dirname);
const src = fs.readFileSync(path.join(repo, 'docs/design/screens.js'), 'utf8');
const screens = src.split(/\r?\n/).filter(l => l.startsWith('@')).map(l => { const [id, name, stage, from] = l.slice(1).split('|'); return { id, name, stage, from }; });

// Screens owned by a track other than their section's.
const OVERRIDE = {
  A03: '01', F35: '00', F38: '00', F56: '00', F57: '00', M08: '06',
  E16: '04', E24: '04', E25: '04', E26: '04',
  B42: '07', B43: '07', B47: '07', B48: '07', B49: '07', B50: '07', J24: '07', J26: '08',
};
const SECTION = { A: '03', B: '06', C: '04', D: '01', E: '07', F: '08', G: '09', H: '10', I: '11', J: '03', M: '00', N: '05' };
const notBuilt = screens.filter(s => s.stage === 'Parked');
const owner = s => OVERRIDE[s.id] || SECTION[s.id[0]];
const built = screens.filter(s => !notBuilt.includes(s));

const T = [
  { n: '00', slug: 'foundation', title: 'Foundation', wave: 0, after: 'nothing; everything else waits for it', modules: '`settings.gradle`, `app`, `core-model`, `core-design`, `core-data`, `core-ui`',
    goal: 'A PaperVault that builds, starts and navigates, with the shared look and the contracts every other track codes against.',
    needs: ['Artefact: `ui/glass/`, `ui/theme/`, `DESIGN.md` (keep its licence notices).', '`docs/design/MOTION.md` and `docs/BACKUP-FORMATS.md`.'],
    steps: ['First pull request, small: the Gradle project with app ID `com.worloncode.papervault`, Kotlin, Compose, a version catalog, `android.builder.sdkDownload=false`, and **every module in this table of tracks declared empty** so later tracks never edit `settings.gradle`.',
      'Design system in `core-design`: colours, type, glass components, springs, haptics, light and dark.',
      'Contracts in `core-model`, each with a fake for tests: `PasswordVault` (candidates for a file, save, remember), `FileStore` (list, open, copy, move, delete, recycle), `LibraryStore`, `PdfEngine`, `BackupCodec`, `SaveTarget` (app library or phone).',
      'Navigation: one route per screen group, each opening a placeholder, so tracks only replace their own.',
      'Room database with the tables in `docs/BACKUP-FORMATS.md`, and the Keystore key that locks passwords.',
      'Shared pieces in `core-ui`: messages with Undo, loading, empty and error states, the save sheets, file options menu.',
      'Make the Gradle project meet `docs/RELEASE.md`, so that the CI and release workflows pass.'],
    done: ['The app opens on the emulator and reaches every placeholder.', 'Another track can add a screen without editing a shared file.'] },
  { n: '01', slug: 'backup', title: 'Backups and restore', wave: 1, after: '00 first pull request (the skeleton); contracts before the screens', modules: '`core-backup` (plain Kotlin), `feature-backup`',
    goal: 'Everything in the old app\'s local and Google Drive backups comes back.', spec: 'docs/plans/stage-1-backups.md',
    needs: ['`docs/BACKUP-FORMATS.md`.', '**Ask the user** to make an Android OAuth client in the Flutter app\'s Google Cloud project for `com.worloncode.papervault`: one with the release SHA-1, one with the SHA-1 of your debug key (`keytool -list -v -keystore $env:ANDROID_USER_HOME\\debug.keystore -storepass android`).', 'Test files made by the Flutter code from made-up data, on a copy of the Flutter repo under `E:\\Repo`, never in `D:\\Repo\\passwordpdf`.'],
    done: ['Every format opens; wrong passphrase and changed bytes are refused, in tests.', 'A Drive backup made by the old app restores on the emulator.', 'A PaperVault backup restores in the old app.'] },
  { n: '02', slug: 'engine', title: 'PDF and document engine', wave: 1, after: '00 first pull request', modules: '`engine` (Rust through UniFFI)',
    goal: 'Artefact\'s engine builds for the phone and answers the `PdfEngine` contract.',
    needs: ['`docs/references/ARTEFACT.md`; `D:\\Repo\\Artefact\\engine` and its `NOTICE`.', 'Rust: install with `rustup` into the `RUSTUP_HOME` that `env.ps1` sets, then `cargo install cargo-ndk`. The user may have Rust on C:; do not use it.', 'NDK 28.2 is in the shared SDK. Artefact itself uses NDK 29 and compileSdk 37: if that is needed, ask, and put an SDK of your own under `E:\\Repo\\PaperVault-build\\common`, never in the shared one.'],
    steps: ['Prove first: arm64 and x86_64 build, APK size, render a page, open a password file. Report before going on.', 'Then: encrypt, sign, forms, redact, text extraction, Word, Excel, PowerPoint, with tests on the Flutter app\'s test files.', 'Record what the engine cannot do (XFA and certificate locking are the doubtful ones) and propose a free library for those.'],
    done: ['Other tracks can use `PdfEngine` from a built artifact without installing Rust, or the build says exactly what to install.'] },
  { n: '03', slug: 'lock-settings', title: 'Opening, lock, settings, updates, developer', wave: 1, after: '00', modules: '`feature-lock`, `feature-settings`',
    goal: 'The app opens, locks and is set up as the old one, in the new look.', spec: 'docs/plans/behaviour-rules.md (Lock and privacy, Updates, Security question)',
    needs: ['**Ask the user** how the developer password check is provided (a build secret; the repo is public, so never commit it or its hash).', 'Releases are GitHub Releases on this repo (`docs/RELEASE.md`): the update check reads them.'],
    done: ['PIN, fingerprint, auto-lock and the security question behave as the rules say, with tests.'] },
  { n: '04', slug: 'passwords', title: 'Passwords and locked PDFs', wave: 2, after: '00; 01 for backup and restore buttons', modules: '`feature-passwords`',
    goal: 'The password vault, and saved passwords opening locked PDFs by themselves.', spec: 'docs/plans/behaviour-rules.md (Locked PDFs, Lock and privacy)',
    needs: ['You own `PasswordVault`: the viewer, preview and tools tracks call it. Merge its real form early.', 'Flutter: `services/password_candidates.dart`, `features/documents/widgets/password_selection_dialog.dart`.'],
    done: ['A locked file opens with a saved password without asking; the order of tries has a test.'] },
  { n: '05', slug: 'files', title: 'File manager', wave: 2, after: '00', modules: '`feature-files`',
    goal: 'Our own file manager for the whole phone, and the pickers other tracks use.', spec: 'docs/plans/stage-2-library-viewer.md (File manager)',
    needs: ['Flutter: `features/documents/screens/file_system_browser.dart`; approved drawing `file-manager.png` there.', 'You own `FileStore` and the file, folder and destination pickers. Merge the pickers early: tracks 06, 08 and 09 use them.'],
    done: ['Copy, move, rename, ZIP and recycle bin have tests on real files; nothing is lost when a copy is cancelled.'] },
  { n: '06', slug: 'library', title: 'Home, library, opening files, notifications', wave: 2, after: '00; 05 for pickers', modules: '`feature-library`',
    goal: 'Home, My Library, On Phone, file options, incoming files, shortcuts and job notifications.', spec: 'docs/plans/stage-2-library-viewer.md and behaviour-rules.md (Files, Incoming files)',
    needs: ['You own `LibraryStore`.', 'Approved drawing `library-and-pdf.png` and `password-conflicts-tools.png` in the Flutter repo.'],
    done: ['A restored library opens its files; name clashes never overwrite without asking.'] },
  { n: '07', slug: 'reader', title: 'Reader and Quick Preview', wave: 3, after: '02 and 04', modules: '`feature-reader`',
    goal: 'Reading PDFs: viewer, find, pages, read aloud, comments, tabs, Quick Preview.', spec: 'docs/design/MOTION.md (Opening files)',
    needs: ['`PdfEngine` from 02 and `PasswordVault` from 04.', 'Artefact: `ui/viewer/`, `preview/`.'],
    done: ['Large files open and scroll smoothly on the emulator; Quick Preview works from another app.'] },
  { n: '08', slug: 'tools', title: 'PDF tools and signing', wave: 4, after: '02, 05 and 07', modules: '`feature-tools`',
    goal: 'Every tool, saving a copy to the app library or the phone.', spec: 'docs/plans/stage-3-pdf-tools.md',
    needs: ['Reader entry points from 07, pickers from 05, save sheets from 00.', 'The Flutter app\'s test certificates in `test/fixtures` (copy to E:, do not edit there).'],
    done: ['Redaction is proven to remove the text; signatures verify in another tool; warnings appear as the rules say.'] },
  { n: '09', slug: 'scan', title: 'Scan and create', wave: 3, after: '02 and 05', modules: '`feature-scan`',
    goal: 'Camera and gallery to PDF: edges, filters, ID card, OCR.', spec: 'docs/plans/stage-3-pdf-tools.md (Scan)',
    needs: ['**Ask the user**: Google\'s ML Kit scanner is not open source; use CameraX and our own edge finding unless they accept it.', 'Flutter: `services/document_edges.dart`, `image_enhancement_service.dart` (uncommitted there: read the working files).'],
    done: ['All nine filters, both sides of an ID card, corrected OCR text searchable in the PDF.'] },
  { n: '10', slug: 'office', title: 'Word, Excel, PowerPoint', wave: 4, after: '02 and 05', modules: '`feature-office`',
    goal: 'View and edit office files.', spec: 'docs/plans/stage-4-office.md',
    needs: ['`PdfEngine` and the document parts of the engine from 02.'],
    done: ['Saving keeps what we did not change, tested with real files; unsaved changes are never lost silently.'] },
  { n: '11', slug: 'extras', title: 'Notes, voice, photos, QR, widgets, languages', wave: 3, after: '00', modules: '`feature-extras`',
    goal: 'Artefact\'s extras.', spec: 'docs/plans/stage-5-extras.md',
    needs: ['Artefact: `ui/notes/`, `ui/qr/`, `todo/`, `widget/`.', 'Your data is in no old backup: agree a new format version with track 01 before adding it to backups.'],
    done: ['Camera and microphone are asked only when used.'] },
];

const name = t => `${t.n}-${t.slug}`;
const out = path.join(repo, 'docs/tracks');
fs.mkdirSync(out, { recursive: true });
const lost = built.filter(s => !T.some(t => t.n === owner(s)));
if (lost.length) throw new Error('screens without a track: ' + lost.map(s => s.id).join(' '));

const list = a => a.map(x => `- ${x}`).join('\n');
let total = 0;
for (const t of T) {
  const mine = built.filter(s => owner(s) === t.n);
  total += mine.length;
  fs.writeFileSync(path.join(out, `${name(t)}.md`), `# Track ${t.n}: ${t.title}

| | |
|---|---|
| Branch | \`feat/${name(t)}\` |
| Folder | \`D:\\Repo\\PaperVault-${name(t)}\` |
| Builds in | \`E:\\Repo\\PaperVault-build\\${name(t)}\` |
| Emulator port | ${5600 + 2 * +t.n} |
| Wave | ${t.wave} |
| Start after | ${t.after} |
| You may change | ${t.modules} |
| Screens | ${mine.length} |

Read [README.md](README.md) first: setup, rules and how to finish.

## Goal

${t.goal}
${t.spec ? `\n**Specification:** \`${t.spec}\`\n` : ''}
## Before you start

${list(t.needs)}
${t.steps ? `\n## Steps\n\n${t.steps.map((s, i) => `${i + 1}. ${s}`).join('\n')}\n` : ''}
## Done when

${list([...t.done, 'Every screen below matches its approved picture in `docs/design/approved/`, light and dark.', 'Tests pass and the EGM review has no open blocker.'])}

## Screens

Open \`docs/design/index.html#<id>\` to see one and where its taps go.

| Id | Screen | Comes from |
|---|---|---|
${mine.map(s => `| ${s.id} | ${s.name} | ${s.from} |`).join('\n')}
`);
}

fs.writeFileSync(path.join(out, 'PROMPTS.md'), `# Start prompts

Give one block to one agent (Claude Code, Codex or another that can run commands), on this PC or in the cloud.
Start a wave only when the pull requests it waits for are merged into \`dev-initial\`.
Track 00 is done: its block is kept for reference and does not need to be given to anyone.

${T.map(t => `## ${t.n} ${t.title} (wave ${t.wave})

\`\`\`text
You are building track ${t.n} (${t.title}) of PaperVault, an Android app in Kotlin (github.com/worlon-code/PaperVault, branch dev-initial).
If you work on my Windows PC, keep builds, tools and temporary files on E: only. If you work in the cloud, set up the machine your way (see the README).

1. Read, in this order: AGENTS.md, docs/tracks/README.md, docs/tracks/${name(t)}.md and every file they point to (on my PC the repo is D:\\Repo\\PaperVault).
2. Do the setup in the README: EGM installed, your own branch feat/${name(t)} (on my PC also your own worktree D:\\Repo\\PaperVault-${name(t)}, build folders and emulator).
3. Check "Start after" (${t.after}). If that work is not merged into dev-initial, stop and tell me.
Know this before you start:
- The app is Kotlin; the PDF and document engine is Artefact's Rust engine. ${t.n === '02' ? 'You own it and its contracts; you are the only track writing Rust.' : 'Write Kotlin only, reach the engine through the contracts in core-model, and add no PDF library without asking me.'}
- Track 00 (the foundation) is built and merged. Use what core-model, core-ui and core-design already give; read docs/tracks/design/00-foundation.md.
- Fetch and rebase on origin/dev-initial before you start and again before your pull request.
- Other agents work on this PC at the same time. Never touch their folders or branches, check free memory before a build or an emulator, and never stop a program you did not start.

4. Ask me, in one message, for anything listed under "Ask the user" before you need it.
5. Write your design in docs\\tracks\\design\\${name(t)}.md, review it with EGM, fix it, then build.
6. Commit and push your branch as you go. When done, run the EGM review again and open a pull request into dev-initial. Never merge it, never touch main.

The old app (passwordpdf) and Artefact are read only.
\`\`\`
`).join('\n')}`);

console.log(`screens ${screens.length}: assigned ${total}, not to build ${notBuilt.length} (${notBuilt.map(s => s.id).join(' ')})`);
for (const t of T) console.log(name(t), built.filter(s => owner(s) === t.n).length);
if (total + notBuilt.length !== screens.length) throw new Error('count mismatch');
