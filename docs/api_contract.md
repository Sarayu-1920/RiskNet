# RiskNet API Contract

Version 2.1. Base path: `/api`. Format: JSON.

Source of truth: `frontend/src/types/risknet.ts`, `frontend/src/services/api.ts` and the PostgreSQL schema.

## Rules

- Applicant, alert, case, decision and audit IDs are PostgreSQL UUID strings.
- `deviceId` and `ipAddress` are plain text.
- Timestamps are ISO-8601 UTC with a trailing `Z`. The database stores them without a time zone, so the backend must add the `Z`.
- Field names are camelCase, exactly as in `risknet.ts`.
- Errors: 400 invalid input, 404 not found, 409 conflict. Body: `{"message": "..."}`.
- CORS must allow the frontend origin.

## Enums

- RiskLevel: LOW, MEDIUM, HIGH, CRITICAL
- AlertStatus: OPEN, IN_PROGRESS, CLOSED, ESCALATED
- CaseStatus: OPEN, IN_PROGRESS, CLOSED
- CasePriority: LOW, MEDIUM, HIGH, URGENT
- Decision: CLEAR, ESCALATE, REPORT_SUSPICIOUS, FALSE_POSITIVE

## 1. GET /api/alerts

Optional query: `status`, `riskLevel`.

Returns `Alert[]`.
Alert fields: alertId, applicantId, riskScore, riskLevel, alertType, isFalsePositive, status, generatedAt.

Sorted by riskScore, highest first. Maximum 500 rows.

## 2. GET /api/alerts/{alertId}

Returns one `Alert`. 404 if missing.

## 3. PUT /api/alerts/{alertId}/status

Body: `{ "status": AlertStatus }`.
Returns the updated `Alert`.
Writes audit action `ALERT_STATUS_CHANGED`.

## 4. GET /api/applicants/{applicantId}

Returns `Applicant`.
Fields: applicantId, applicantExternalId, name, email, phone, dateOfBirth, customerAge, employmentStatus, housingStatus, income, creditRiskScore, accountCreatedAt, updatedAt.

`name` is nullable. Names are synthetic demo data, not real identities.

## 5. GET /api/graph/{applicantId}

Returns an applicant-link graph: `{ nodes, edges }`.

Node fields: id, label, applicantId, externalApplicantId, riskLevel, root.
- `id` and `applicantId` are the PostgreSQL UUID.
- `externalApplicantId` is the dataset ID (for example `APP00000001`).
- `label` is the applicant name.
- `riskLevel` is LOW, MEDIUM, HIGH or CRITICAL. It can be null.
- `root` is true only for the requested applicant.

Edge fields: source, target, relationship, sharedIdentifier.
- `source` and `target` are node IDs.
- `relationship` is SHARES_DEVICE or SHARES_IP.
- `sharedIdentifier` is the device ID or IP address that links the two applicants.
- Edges have no ID. The frontend creates one.

Content:
- The requested applicant, and other applicants who share one of its devices or IPs (direct neighbours only).
- At most 25 neighbours per shared device or IP.
- Edges run from the requested applicant to each neighbour.

Rules:
- The backend converts the UUID to the dataset ID for Neo4j, then converts neighbour dataset IDs back to UUIDs.
- Neighbour links to each other are not returned.
- Device and IP nodes and alert nodes are not returned. Alerts come from the alert endpoints.
- 400 for a malformed UUID. 404 for an unknown applicant.

## 6. POST /api/cases

Body: `{ "alertId", "assignedAnalyst" }`. Nothing else.
Returns `InvestigationCase`.
Fields: caseId, alertId, assignedAnalyst, priority, status, openedAt, closedAt, remarks.

Backend sets:
- status OPEN.
- priority from alert risk level: LOW, MEDIUM, HIGH stay the same. CRITICAL becomes URGENT.
- alert status becomes IN_PROGRESS.
- audit action `CASE_CREATED`.

409 if the alert already has a case.

## 7. GET /api/cases/{caseId}

Returns `InvestigationCase`. 404 if missing.

## 8. PUT /api/cases/{caseId}/decision

Body: `{ "decision": Decision, "remarks"?, "performedBy"? }`.
Returns the updated `InvestigationCase`.

Backend does:
- Saves the analyst decision.
- Sets case status CLOSED and closedAt.
- ESCALATE sets alert status ESCALATED. Every other decision sets it CLOSED.
- FALSE_POSITIVE also sets `isFalsePositive` true on the alert.
- Writes audit action `DECISION_RECORDED`.

All of this runs in one database transaction. If any step fails, nothing is saved.

## 9. GET /api/audit/{caseId}

Returns `AuditLog[]`, oldest first.
Fields: auditId, applicantId, alertId, caseId, decisionId, action, performedBy, actionTimestamp, details.

`decisionId` is null until a decision is recorded.

## Frontend type changes required

- `AuditLog.decisionId`: `string | null`.
- `Applicant.name`: `string | null`.

## Assumptions to confirm

- 500-row cap on the alert list.
- Case closes on every decision, including ESCALATE.
- Audit list is oldest first.
- Frontend handles a null applicant `name`.
