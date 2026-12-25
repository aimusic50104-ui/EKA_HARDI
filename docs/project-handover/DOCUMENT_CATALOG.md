# Document Catalog — v2.9.9 Planning

**Status:** planning only. Every legal basis, issuer, signer, procedure, number format, official format, font, margin, stamp rule, and mandatory field not sourced from an official verified document is `PERLU VERIFIKASI`.

## Menu structure

1. Surat Pemerintahan Desa
   - Surat Umum
   - Surat Pernyataan
   - Surat Kuasa
2. SK Pemerintah Desa
3. Surat Tugas
4. Surat Penetapan
5. Keputusan dan Dokumen BPD
6. Dokumen Kelembagaan Desa
7. Berita Acara dan Hasil Musyawarah
8. Surat Keterangan
9. Surat Undangan
10. Surat Pengantar
11. Dokumen Pengangkatan/Pemberhentian
12. Dokumen Lampiran

The menu name “SK Pemerintah Desa” does not make every item a Kepala Desa decision. Issuer and signer must be configured per verified authority rule.

## SK Pemerintah Desa — requested 18-item baseline

All entries below are individually configurable; all remain `PERLU VERIFIKASI` and `TEMPLATE BELUM TERSEDIA` as specialized templates.

1. SK Pembentukan Tim.
2. SK Pembentukan Panitia.
3. SK Tim Penyusun RPJM Desa.
4. SK Tim Penyusun RKP Desa.
5. SK Tim Pelaksana Kegiatan.
6. SK Penetapan Pelaksana Kegiatan.
7. SK Penunjukan Petugas.
8. SK Penetapan Pengurus.
9. SK Tim Verifikasi dan Validasi.
10. SK Tim Monitoring dan Evaluasi.
11. SK Tim Penanggulangan Bencana.
12. SK Penetapan Kader Pembangunan Manusia.
13. SK Penetapan Operator/Pengelola Administrasi.
14. SK Pengangkatan Perangkat Desa.
15. SK Pemberhentian Perangkat Desa.
16. SK Penetapan Penerima Bantuan bila kewenangan tersedia.
17. SK Penetapan Kelompok/Lembaga Desa.
18. SK Penetapan SOP atau SK administratif lain bila ada dasar.

The catalogue is extensible, not legally exhaustive. A new subtype may be enabled only after its legal source, applicability, authority, procedure, number series, and format are reviewed and recorded.

## Surat Tugas

The old generic Surat Tugas template must remain. Separate planned subtypes:

1. Perangkat Desa.
2. Perjalanan Dinas.
3. Pendataan.
4. Monitoring.
5. Verifikasi.
6. Koordinasi.
7. Pelayanan Masyarakat.
8. Pelaksanaan Kegiatan.
9. Menghadiri Rapat.
10. Lainnya with a verified authority basis.

No subtype may inherit an issuer or signer automatically from the recipient address.

## Keputusan and documents BPD

Keep entirely separate from SK Pemerintah Desa:

- Keputusan BPD.
- Tata Tertib BPD.
- Keputusan kelembagaan/internal BPD.
- Pembentukan panitia internal BPD.
- Undangan, rapat, and Berita Acara BPD.
- Surat Tugas BPD, only if its form and authority are verified.

All are `PERLU VERIFIKASI`; specialized templates are not present in v2.9.8.

## Village institution documents

Classify each document by both institution and legal form. Do not default these to SK Kepala Desa.

| Institution | Candidate document forms to verify |
|---|---|
| RT/RW | Election/deliberation results, recognition/appointment, replacement, task assignment, internal record |
| LPM | Formation/recognition, selection, management, internal decision, task assignment |
| PKK | Management/working-group decision, meeting record, assignment |
| Karang Taruna | Formation/recognition, management, internal decision, assignment |
| Satlinmas | Unit/member formation or change, assignment, training/meeting record |
| Posyandu | Management/cadre, assignment, meeting and activity records |
| Kader Pembangunan Manusia | Selection/appointment and task documents |
| Other community groups | Formation/recognition, management, internal decision, assignment |
| Activity/execution teams | Formation, executor determination, assignment, change record |
| Planning/development teams | Planning team, deliberation result, assignment, meeting record and plan annex |

The form may be SK/decision, Surat Penetapan, appointment/dismissal letter, Surat Tugas, Berita Acara, deliberation result, or internal document. Applicable issuer and process remain `PERLU VERIFIKASI`.

## Distinct legal forms

Do not collapse these into one “SK” form:

- SK/Surat Keputusan.
- Keputusan BPD.
- Surat Penetapan.
- Surat Tugas.
- Berita Acara.
- Hasil Musyawarah.
- Surat Pengangkatan.
- Surat Pemberhentian.
- Dokumen internal kelembagaan.
- Dokumen Lampiran.

Surat Penetapan, SK/Keputusan, Surat Tugas, Berita Acara, hasil musyawarah, pengangkatan/pemberhentian, and internal institutional documents must use distinct document-form identifiers. A document's institutional owner alone does not determine its form or issuer.

## Per-template metadata profile

Each enabled subtype must have an independently versioned profile containing:

- Issuing body/agency and signer rule.
- Legal source, clause/annex, scope, current-status evidence, effective dates, and official URL.
- Procedure, required approvals/recommendations, and conditions.
- Numbering profile and uniqueness scope.
- Template/form version, field schema, layout, typography, page/annex behavior.
- Verification state and reviewer/date.

Until verified, display only as `DRAFT—BELUM TERVERIFIKASI`; do not represent the output as an official form.

`LEGAL_VERIFICATION.md` contains a row for each catalog item and records the unresolved source/clause, scope, issuer/signer, format, numbering, and status. No item is approved for official issuance.

## Existing v2.9.8 categories and functions to retain

Existing quick templates: Surat Umum, Undangan, Surat Keterangan, Surat Tugas, Surat Pengantar, Berita Acara, Surat Pernyataan, Surat Kuasa.

Regression checklist: document/template/identity/format tabs; editable number/date/nature/attachment/recipient/subject/body; two letter styles; issuer identity and header/logo settings; signer editing/order and signature-mode disclaimers; F4/A4/Letter, portrait/landscape and margins; PDF preview/export/print; draft/archive open/delete; backup/restore; multipage PDF. Preserve compatibility until separately tested.

Search should support document name, category/subcategory, and year; issuer, legal-form type, and verification status are recommended filters.
