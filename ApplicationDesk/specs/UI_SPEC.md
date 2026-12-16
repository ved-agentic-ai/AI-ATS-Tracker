# UI specification

## 1. Layout

- **Side panel (rail)**: brand, navigation (New application, Applications with count, Replies, Ask your history, My work and projects, Master CV and letter, Settings), the *Companies* folder tree (F-ORG-01), save state and the theme palette.
- **Top bar** (sticky): icon + breadcrumb of the current view on the left; theme selector on the right (current theme name + seven theme tiles).
- **Main area**: one view at a time, selected by the URL hash (`#new`, `#apps`, `#app`, `#replies`, `#history`, `#work`, `#master`, `#settings`). Unknown hash → `#new`.
- Narrow screens (≤ 860 px): the rail stacks above the content and the layout becomes one column; the top bar keeps working at phone width.

## 2. Views

| View | Hash | Content | Requirements |
|---|---|---|---|
| New application | `#new` | 4-step guide, posting textarea, link field, *Generate CV, cover letter and fit check*, live progress per step, Stop. | F-GEN-01, F-LANG-01 |
| Applications | `#apps` | Summary strip (count, average score, interviews…), search, status filter, cards with CV score ring and status. | F-ORG-02, F-ATS-01 |
| Application | `#app` | Title, company, location, status select, *Preview and download* letter/CV; tabs **CV** (score ring + Improve, truth check, Revise, editor, live PDF preview), **Cover letter** (same), **Fit check**, **Replies**, **Chat**, **Posting and match** (English/Original/Side by side, highlighted keywords, requirement checklist). | F-EDIT-01/02, F-ATS-01…04, F-FIT-01/02, F-REP-01, F-CHAT-01, F-LANG-01 |
| Replies | `#replies` | All conversations, latest activity first. | F-REP-01 |
| Ask your history | `#history` | Chat over everything, suggested questions, Clear. | F-CHAT-02 |
| My work and projects | `#work` | Import (JSON or text, file or paste), list with expand/edit/delete/reorder/use toggle, export. | F-WORK-01 |
| Master CV and letter | `#master` | Tabs CV / Cover letter, section editors, candidate notes, import CV, live preview. | F-MASTER-01…03 |
| Settings | `#settings` | Appearance (themes), AI model connection, AI activity, Your data (backup/restore), Run it anywhere. | F-THEME-01, F-AI-01/02, F-DATA-02/03 |

Export modal: preview on the left (pdf.js render of the real PDF), formats on the right: PDF (as shown), Word (.docx), OpenDocument (.odt, disabled inside Claude), Plain text (.txt).

## 3. Interaction rules

- Destructive actions ask once inline ("Confirm delete") instead of a dialog.
- Every AI action shows a working state and a **Stop** button; the rest of the app stays usable.
- After an AI rewrite, a toast shows the score change and **Undo** restores the previous version.
- Score rings animate from the previous value; deltas show as green/red chips.
- Keyboard: Enter sends in chats (Shift+Enter new line); Escape closes menus; all controls reachable by Tab with a visible focus ring.

## 4. Document design (PDF) — `src/export/desk-pdf.js`

The PDFs reproduce the candidate's original design and do not follow the app theme.

| Token | Value |
|---|---|
| Page | A4, points; margins left 51, right 555.3, top 42, bottom 790 |
| Font | Helvetica (regular/bold/oblique); text mapped to WinAnsi |
| Navy | `#2E3A4F` (name band, headings) |
| Teal | `#4A9B9C` (accents, title, contact labels, dates) |
| Ink / gray / light rule | `#1F1F1F` / `#7A7A7A` / `#CFDCDD` |
| CV sections | Header (name, title, contacts right), Summary, Work experience (role · company, dates · location, blurb, bullets with bold labels), Live projects, Selected projects, Technical skills (two-column table), Certifications, Education, Languages |
| Letter | Sender block, date, recipient (`toLabel`, `toLine`), `re`, salutation, paragraphs with bold lead-ins, closing, name |

## 5. Themes (F-THEME-01) — `src/ui/themes.js`, `themes-and-components.css`

| Id | Name | Kind | Swatch (bg, dark, accent) |
|---|---|---|---|
| nordic | Nordic | follows OS light/dark | `#EEF1F3` `#2E3A4F` `#4A9B9C` |
| ocean | Ocean | light | `#EEF5FB` `#0A3D6E` `#1E88E5` |
| sakura | Sakura | light | `#FBF4F6` `#7A2148` `#E05A8A` |
| sunset | Sunset | light | `#FFF6EF` `#7C2D12` `#F97316` |
| aurora | Aurora | dark | `#0B1622` `#3B5BA9` `#42D3A6` |
| midnight | Midnight | dark | `#0E0C1A` `#6D4AE0` `#A78BFA` |
| graphite | Graphite | dark | `#121315` `#3A3F46` `#F2B544` |

Themes set `html[data-skin]` and only change CSS variables. Each theme has an illustrated icon (mountains, waves, blossom, sunset, aurora, moon, gem) on a gradient tile of its own colours.

## 6. Icons

A hand-drawn duotone set (`ui/icons.js`): a tinted shape under a crisp stroke, coloured by `currentColor`. No third-party or brand logos.
