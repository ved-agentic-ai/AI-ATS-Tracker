# Traceability matrix

Requirement → where it is implemented → how it is verified. Update this table in the same pull request as the change.

| Requirement | Implementation | Verification |
|---|---|---|
| F-MASTER-01 Master CV and letter | `ui/views/master.js`, `ui/components/editors.js`, `export/desk-pdf.js` | e2e `test_master_cover_letter_and_pdf` |
| F-MASTER-02 Import a CV | `ui/views/master.js` (`importCV`), prompt `cv.import` | golden `cv.import` |
| F-MASTER-03 Candidate notes | `master.letterFacts`, `ai/knowledge-base.js` (`candidateNotes`) | golden prompts (notes in letter, fit, reply, chat) |
| F-WORK-01 Import project notes | `features/work.js` | e2e `test_generate_application_with_knowledge_base`; unit `rag.test` (toConfirm excluded) |
| F-GEN-01 Generate an application | `services/generation.js`, `domain/merge.js` | e2e `test_generate_application_with_knowledge_base`; unit `json-and-merge.test` |
| F-GEN-02 Retrieval (RAG) | `ai/rag.js`, `ai/knowledge-base.js`, prompt `kb.evidence` | unit `rag.test`; e2e KB-in-prompt assertion; eval retrieval recall@3 |
| F-ORG-01 Company folders | `ui/rail.js` | e2e folder shown in rail; manual drag/rename/delete |
| F-ORG-02 Status tracking | `ui/views/apps.js`, `ui/views/application.js` | e2e boot test (views render) |
| F-EDIT-01 Section-wise editing | `ui/components/editors.js`, `export/files-and-preview.js` | e2e downloads after preview |
| F-EDIT-02 Revise + Undo | `services/generation.js` (`reviseWithClaude`), `features/improve.js` (`undoDoc`) | golden `letter.revise`, `cv.tailor+extra` |
| F-ATS-01 CV score | `domain/ats-engine.js`, `features/scores.js` | unit `ats-engine.test`; eval ATS ranking |
| F-ATS-02 Letter score | `features/scores.js` (`scoreOf`) | e2e `test_improve_shows_before_and_after` |
| F-ATS-03 Improve before → after | `features/improve.js`, prompt `improve.suggest` | e2e `test_improve_shows_before_and_after`; golden `improve.suggest.*` |
| F-ATS-04 Truth check | `ai/prompt-registry.js` (`truthCheck`), `features/improve.js` (`truthPanel`) | unit `registry.test`; live eval truth flags |
| F-FIT-01 Fit check | `features/fit.js`, prompt `fit.assess`, schema `fit-assess` | e2e `test_fit_check_and_gap_answer`; unit contract test; live eval fit accuracy |
| F-FIT-02 Gap answers | `features/fit.js` (`suggestGapAnswer`), prompt `fit.gap-answer` | e2e `test_fit_check_and_gap_answer`; golden `fit.gap-answer` |
| F-LANG-01 Any language | `features/language.js`, prompt `posting.translate` | e2e `test_foreign_posting_is_translated`; unit `language.test`; eval language accuracy |
| F-REP-01 Recruiter replies | `features/replies.js`, prompt `reply.draft` | e2e `test_replies_chat_and_history_rag`; golden `reply.*` |
| F-CHAT-01 Application chat | `features/chat.js`, prompt `chat.application` | e2e `test_replies_chat_and_history_rag`; golden `chat.application` |
| F-CHAT-02 Ask your history | `features/chat.js`, prompt `chat.history` | e2e history prompt contains replies and projects; golden `chat.history`; unit `rag.test` |
| F-EXP-01..03 PDF, DOCX, TXT | `features/export.js` (`EXPORTERS`), `export/*` | e2e `test_downloads[pdf/docx/txt]`; unit `export-blocks.test` |
| F-EXP-04 ODT (self-hosted) | `export/exporters.js` (`blocksToOdt`) | manual (LibreOffice opens the file) |
| F-DATA-01 Never lose work | `storage/store.js`, `storage/indexeddb.js` | e2e `test_backup_and_reload_persistence` |
| F-DATA-02 Backup / restore | `ui/views/settings.js` | e2e backup download; schema `backup.schema.json` |
| F-DATA-03 Download the app | `platform/app-source.js`, `ui/views/settings.js` | manual |
| F-AI-01 Bring your own key | `ai/providers.js`, `ui/views/settings.js` (`connectPanel`) | e2e `test_self_hosted_openai_key_mode` |
| F-EXP-UNICODE Every character in PDFs | `export/desk-pdf.js` (`needsUnicode`, `withFont`), `export/files-and-preview.js` (`loadPdfFonts`, `pdfOpts`), `fonts/`; Java `TrueTypeFont`, `UnicodeFonts`, `PdfDocument` (CID TrueType, ToUnicode), `DeskPdfRenderer#twoPass` | unit `pdf-text.test.mjs`; e2e `test_pdf_prints_every_character`; Java `DocumentExporterTest.pdfUnicode`, `WinAnsiTest` |
| F-REPLY-TONE Reply tone | `features/replies.js` (`REPLY_TONES`, live button state), `prompts/reply.draft.md` v2 (`{{#tone}}`) | e2e `test_reply_tone_and_refine_my_own_draft` |
| F-ATS-MULTI Apply several suggestions | `features/improve.js` (`suggestionsBlock`, `applySuggestions`, `markApplied`, `undoDoc`) | e2e `test_apply_several_suggestions_at_once` |
| F-CV-LAYOUT CV page layout | `export/desk-pdf.js` (`cv.layout`: flow, compact; `cvPages`), `features/cv-layout.js`, `export/files-and-preview.js` (page count) | e2e `test_layout_panel_fits_pages`, `test_chat_changes_the_cv_and_its_layout` |
| F-CHAT-EDIT Change documents from chat | `features/chat.js` (`looksLikeEdit`, `jobChatSend`), `prompts/chat.route.md`, `specs/schemas/ai/chat-route.schema.json` | e2e `test_chat_changes_the_cv_and_its_layout` |
| F-STATUS-NOTE Status notes | `ui/rail.js` (`setStatus`, `statusNoteModal`, `statusHistory`), `ui/views/{application,apps}.js` | e2e `test_status_change_offers_an_optional_note` |
| F-JOB-DOCS Employer documents | `features/employer-docs.js` (`postingWithDocs`, `atsDocsText`, `employerDocsPanel`), `services/generation.js`, `features/{fit,replies,chat,improve,language}.js`, `ai/rag.js`, `ui/views/{new,application}.js` | unit `employer-docs.test.mjs`, `language.test.mjs`; e2e `test_employer_documents_feed_every_step` |
| F-STORE-02 Storage visible / switchable | `ui/rail.js` (`storageInfo`, `storageChip`), `ui/themes.js` (`topBar`), `ui/views/settings.js` (`storageChooser`), `platform/service-bridge.js`; Java `StorageController`, `LocalStorage`, `LocalStorageEnvironmentPostProcessor`, `ServiceRestarter` | e2e `test_header_shows_storage_and_settings_switches_it`, `test_header_shows_browser_storage_outside_the_service`; Java `LocalStorageTest`, `ApiFlowTest.browserAppBridge` |
| F-STORE-01 Service storage | `platform/service-bridge.js`, `storage/store.js`; Java `DocumentController`, `UserDocumentService` | e2e `test_app_runs_on_the_service`; Java `BrowserBridgeServicesTest`, `ApiFlowTest.browserAppBridge` |
| F-AI-03 Service model | `platform/service-bridge.js`, `ai/prompt-registry.js` (prompt id), `ui/views/settings.js`; Java `AiController#complete`, `RelayCompletionService`, `AiGateway#relay` | e2e `test_app_runs_on_the_service`, `test_without_the_marker_the_bridge_stays_off`; Java `BrowserBridgeServicesTest` |
| F-AI-02 AI activity | `ai/prompt-registry.js` (`AIService`, `AI_TRACE`), `ui/views/settings.js` | unit `registry.test` |
| F-THEME-01 Themes | `ui/themes.js`, `styles/themes-and-components.css` | e2e `test_themes_switch_and_persist` |
| NFR-REL-01 No script errors | all | every e2e test asserts no page errors |
| NFR-TRUTH-01 Truthful output | `prompts/rules.truth.md`, `domain/merge.js`, `truthCheck` | golden test "truth rules in every generation prompt"; unit merge tests; live eval |
| NFR-MAINT-01 Reproducible build | `scripts/build.mjs` | CI `npm run build:check` |
| NFR-OBS-01 Observability | `AIService` | unit `registry.test` |
