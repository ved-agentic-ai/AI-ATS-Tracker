# Start here: how this project fits together

This page explains the project in plain words: what is in it, how to run it, which branch holds what, and where your data goes. Read it again whenever you get confused.

> **Jaldi samjho (short version)**
> - There is **one app** (the browser app in `ApplicationDesk/`). Everything you see on screen is this app.
> - It can run in **three places**: as a Claude artifact, on Vercel, or inside the Java service on your PC.
> - The **Java service** does not have its own screens. It serves the same app and adds a database and an AI connection behind it.
> - All the new work is on the branch **`feature/java-product-cloud`**. **`main` is older** until you merge.

---

## 1. What is in this repository

| Folder or file | What it is | Do I need it? |
|---|---|---|
| `ApplicationDesk/` | **The app.** Everything you see and click: CV, cover letter, ATS score, fit check, replies, chat, employer documents, themes. Source code is in `ApplicationDesk/src/`. The build joins it into a single file, `ApplicationDesk/index.html`. | Yes, this is the product. |
| `application-desk-java/` | **The Java / Spring Boot service.** A backend that serves the app above and gives it a database, the AI connection (Claude Code login or an API key), RAG search and a REST API. It also has the AWS deployment files (`deploy/aws`). | Only when you want to run on your PC with a database, or deploy to AWS. |
| `ApplicationDesk/specs/` | The written spec: every feature has an ID (like `F-JOB-DOCS`) and a list of the tests that check it. | Read it when you need to explain the design, for example in an interview. |
| `ApplicationDesk/fonts/` | Liberation Sans font files (free license, `OFL.txt`). Used only when a PDF has letters like ł, Greek or Cyrillic, so they print exactly. | Keep them next to `index.html`. |
| `ApplicationDesk/prompts/` | All AI prompts as text files. The browser app and the Java service both use these same files. | Edit here when you want to change what Claude is asked. |
| `src/`, `index.html`, `vite.config.js` (in the root) | The very first React prototype. Kept only for history. | No. |
| `.github/workflows/` | Automatic checks on GitHub (tests) and the AWS deploy pipeline. | It runs on its own after you push. |

---

## 2. Three ways the app runs

It is the **same app** in all three. What changes is where the AI comes from and where your data is saved.

| | **A. Claude artifact** | **B. Vercel (public link)** | **C. Java service on your PC** |
|---|---|---|---|
| Where you open it | The "Application Desk" artifact in Claude | Your Vercel URL | http://localhost:8080 after `mvn spring-boot:run` |
| Which code | The latest build that Claude has put into the artifact (currently from `feature/java-product-cloud`) | Whatever is on the **`main`** branch (Vercel serves `ApplicationDesk/`) | Whatever branch you have checked out on your PC |
| AI comes from | Your Claude account (nothing to set up) | An API key you type into Settings (it stays in that browser) | The Java service: your **Claude Code login** or a server-side API key |
| Your data is saved in | Your Claude account | That browser only (download backups) | A database file in `C:\Users\<you>\.application-desk` (permanent), or temporary memory, or PostgreSQL |
| The header shows | "Saved to your Claude account" | "Saved in this browser" | "Saved on this computer" or "Temporary · cleared on restart" |

**Easiest way to use the app day to day:** A, the Claude artifact.
**To show the backend or the AWS architecture, for example in an interview:** C, the Java service.

---

## 3. Which branch has what

Each phase got its own branch, and each branch was built **on top of the previous one**. So the newest branch contains everything before it.

```
main                                   ← older; this is what Vercel shows
 └─ feature/spec-driven-architecture   ← app made spec-driven (pushed to GitHub)
     └─ feature/java-spring-boot        ← Java phase 1: the core service
         └─ feature/java-advanced-rag   ← Java phase 2: advanced RAG + RAGAS evaluation
             └─ feature/java-product-cloud  ← NEWEST: use this one
```

`feature/java-product-cloud` includes:
- **Java:** the full app served by Java, PDF/DOCX/ODT export, Cognito login, AWS Terraform, CI/CD, permanent local storage, Claude Code fixes for Windows.
- **App:** employer documents, "This is the job posting" checkbox, applying several ATS suggestions at once, CV page layout and "Fit to N pages", changing the CV from chat, notes on status changes, storage shown in the header.

**Rule of thumb:** check out `feature/java-product-cloud` and work there. You never need the older branches, except to show the history of the phases.

### Getting the newest code from Claude onto your PC

Claude cannot push to GitHub for you. It puts a **`.bundle` file** in your ATSTracker folder instead. To load it, run these commands in the ATSTracker folder:

```
git checkout feature/java-advanced-rag
git fetch java-product-cloud.bundle feature/java-product-cloud:feature/java-product-cloud --force
git checkout feature/java-product-cloud
```

The first line moves you off the branch, because git will not update the branch you are standing on. If git says `feature/java-advanced-rag` does not exist, fetch `java-advanced-rag.bundle` first in the same way.

### Making Vercel show the new features

Vercel shows `main`. To update it, merge the newest branch into `main` and push:

```
git checkout main
git merge feature/java-product-cloud
git push origin main
```

⚠️ **Before you merge:** `ApplicationDesk/my-work-projects.json` holds your personal project notes. It is committed on `main`, so Vercel serves it publicly. Remove it from git first (`git rm --cached ApplicationDesk/my-work-projects.json`, add it to `.gitignore`, then commit), or ask Claude to do it.

---

## 4. Running the Java service on your PC (way C)

You need **JDK 21** and **Maven 3.9 or newer**.

```
cd application-desk-java
mvn verify            # builds and runs all tests (the first run downloads libraries)
mvn spring-boot:run   # starts the service
```

Then open **http://localhost:8080**. The full app opens.

| Address | What you get |
|---|---|
| http://localhost:8080 | The app |
| http://localhost:8080/console.html | The developer console: connect the AI, see AI traces, run the RAG evaluation |
| http://localhost:8080/swagger-ui.html | The REST API docs |

### Connecting the AI (pick one)

1. **Your Claude login, through Claude Code (no key needed).** Open a **normal PowerShell window, outside the IDE**, and run `claude`, then `/login`. Check it with `claude -p "Reply OK"`. Then in the app go to Settings → **Connect Claude Code**.
   *Why the PowerShell step:* when you start the service from inside Claude Code it works without this, because it borrows Claude Code's login. Started from a normal console, the `claude` command needs its own login.
2. **An API key:** add it in `/console.html` (it is kept in server memory only), or in the app's Settings (it is kept in that browser).
3. **Demo model:** no AI at all. Use it only to click through the screens.

### Where your data goes

- **Default:** a permanent database file in `C:\Users\<you>\.application-desk`. Your data survives restarts.
- **Settings → Storage:** switch to **Temporary**, where the data is wiped when the service stops. The service restarts by itself to apply the switch.
- **With `DATABASE_URL` set (PostgreSQL):** the data goes to that database. It cannot be switched from the app.

---

## 5. When something goes wrong

| What you see | What to do |
|---|---|
| "Claude Code is not logged in" | Run `claude`, then `/login`, in a normal PowerShell window (see 4.1). |
| Settings says Claude Code was not found | Install Claude Code, or start the service with `CLAUDE_CODE_PATH` set to the full path of `claude.exe` or `claude.cmd`. Check with `where.exe claude`. |
| The error mentions "requires git-bash" | Install Git for Windows, or set `CLAUDE_CODE_GIT_BASH_PATH=C:\Program Files\Git\bin\bash.exe`. |
| A test or AI call failed and you don't know why | Look at Settings → **AI activity**: the reason is shown under the error. The service terminal also prints `AI call failed: …`. |
| My data disappeared after a restart | The header probably said "Temporary". Switch to "On this computer" in Settings → Storage. |
| Vercel doesn't show new features | Vercel shows `main`. Merge first (see section 3). |
| `git fetch` from a bundle says "refusing to fetch into branch checked out" | Check out another branch first (see section 3). |

---

## 6. Where to read more

| Topic | File |
|---|---|
| Every feature, with its ID and acceptance rules | `ApplicationDesk/specs/SPEC.md` |
| Which code and which tests belong to each feature | `ApplicationDesk/specs/TRACEABILITY.md` |
| Java architecture, design patterns, SOLID, diagrams | `application-desk-java/specs/JAVA_ARCHITECTURE.md` |
| RAG and RAGAS evaluation with benchmark numbers | `application-desk-java/specs/RAG.md` |
| AWS deploy steps, costs, runbook | `application-desk-java/deploy/aws/README.md` |
| What changed in each version | `ApplicationDesk/CHANGELOG.md`, `application-desk-java/CHANGELOG.md` |
| Phases done and phases next | `application-desk-java/specs/ROADMAP.md` |
