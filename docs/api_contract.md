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

Returns `{ nodes, edges }`.

Node: id, label, type, riskLevel (optional), properties (optional).
Node type: APPLICANT, DEVICE, IP_ADDRESS, ALERT.

Edge: id, source, target, label.
Edge label: USES_DEVICE, USES_IP, TRIGGERED_FOR.

Content:
- The requested applicant.
- Its devices and IPs.
- Other applicants sharing them (maximum 25 per device or IP).
- Alert nodes of the requested applicant, built from PostgreSQL.

Rules:
- All applicant node IDs are PostgreSQL UUIDs.
- The backend converts them to the dataset `ApplicantID` for Neo4j queries.
- Device node ID is `deviceId`. IP node ID is `ipAddress`.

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
