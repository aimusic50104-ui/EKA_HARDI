# Next Steps

No implementation is authorized. Keep `DESIGN APPROVED = BELUM` and `IMPLEMENTATION APPROVED = BELUM`.

1. Request official current legal texts and annexes: Permendagri 1/2023, Perbup Kapuas 22/2023, Peraturan ANRI 5/2021, national Village/BPD rules and amendments, and applicable Kapuas/village/provincial instruments.
2. Request local policies/delegations, official samples, numbering registers, and program-specific rules from the Village, BPD, Kecamatan, Kabupaten Kapuas, and relevant program owner.
3. Verify each source's status, scope, amendments, clauses/annexes, and applicability to the Village, BPD, or other issuer.
4. Resolve every row in `LEGAL_VERIFICATION.md`; document which authority supplied evidence and which points still require confirmation.
5. Establish approved structures for old templates, all 18 SK subtypes, 10 Surat Tugas types, BPD, institutions, Surat Penetapan, Berita Acara, and annexes. Mark unverified templates as draft-only.
6. Verify typography, fonts, embedding/fallback, page size, margins, kop/logo, numbering/date/recipient fields, signature/stamp placement, and continuation pages from official sources/examples.
7. Finalize the v2.9.9 design and obtain explicit user approval.
8. Only after implementation approval: design backward-compatible data migration and transactional number reservation; preserve old archives and settings.
9. Implement and add regression tests without losing existing templates, PDF, archive, backup/restore, identity, logo, signer, preview, export, or print behavior.
10. Run build and unit/integration checks; create PDFs for all layouts; inspect every page in a separate PDF viewer; test print, device compatibility, archive, backup, and restore.
11. Do not produce a production APK until all required technical/legal gates and user approval are complete.

## Release gate

Before any source edit, confirm source branch/version and worktree. Before committing, review only intended files, run available secret scanning, and verify no personal data or credentials. Do not alter `main` or push unapproved source changes.
