# **RiskNet API Contract**

Version 2.3. Base path: `/api`. Format: JSON.

Source of truth: `frontend/src/types/risknet.ts`, `frontend/src/services/api.ts` and the PostgreSQL schema.

## **Rules**

- Applicant, alert, case, decision and audit IDs are PostgreSQL UUID strings.
- `deviceId` and `ipAddress` are plain text.
- Timestamps are ISO-8601 UTC with a trailing `Z`. The database stores them without a time zone, so the backend must add the `Z`.
- Field names are camelCase, exactly as in `risknet.ts`.
- Errors: 400 invalid input, 404 not found, 409 conflict. Body: `{"message": "..."}`. Validation errors are joined as `field: message; field: message`.
- CORS must allow the frontend origin.

## **Enums**

- RiskLevel: LOW, MEDIUM, HIGH, CRITICAL
- AlertStatus: OPEN, IN_PROGRESS, CLOSED, ESCALATED
- CaseStatus: OPEN, IN_PROGRESS, CLOSED
- CasePriority: LOW, MEDIUM, HIGH, URGENT
- Decision: CLEAR, ESCALATE, REPORT_SUSPICIOUS, FALSE_POSITIVE

## **1. GET /api/alerts**

Optional query: `status`, `riskLevel`. A blank value means no filter. An unknown value returns 400.

Returns `Alert[]`.
Alert fields: alertId, applicantId, applicantName, externalApplicantId, riskScore, riskLevel, alertType, isFalsePositive, status, generatedAt.

- `applicantName` and `externalApplicantId` come from the applicant record. `applicantName` can be null.
- Filters are applied first. Sorted by riskScore, highest first. Maximum 500 rows.

## **1a. GET /api/alerts/summary**

Returns real totals over all alerts, not limited to 500.

Fields: totalAlerts, byStatus, byRiskLevel, highestRiskScore.
- `byStatus` has the keys OPEN, IN_PROGRESS, CLOSED, ESCALATED.
- `byRiskLevel` has the keys LOW, MEDIUM, HIGH, CRITICAL.
- A key with no alerts has the value 0.

## **2. GET /api/alerts/{alertId}**

Returns one `Alert`, with the same fields as section 1. 400 for a malformed UUID. 404 if missing.

## **3. PUT /api/alerts/{alertId}/status**

Body: `{ "status": AlertStatus }`.
Returns the updated `Alert`.
Writes audit action `ALERT_STATUS_CHANGED`.

- A blank status returns 400 "status is required". An unknown status returns 400.
- The UI does not call this endpoint. Alert status changes through cases: creating a case sets IN_PROGRESS, and a decision sets CLOSED or ESCALATED.

## **4. GET /api/applicants/{id}**

`{id}` is either the PostgreSQL UUID or the dataset ID (`APP` followed by digits, for example `APP00000001`).

Returns `Applicant`.
Fields: applicantId, applicantExternalId, name, email, phone, dateOfBirth, customerAge, employmentStatus, housingStatus, income, creditRiskScore, accountCreatedAt, updatedAt.

- `name` is nullable. Names are synthetic demo data, not real identities.
- `income` is a normalized ratio between 0 and 1, not a currency amount.
- `employmentStatus`, `housingStatus` and `creditRiskScore` are original dataset values, anonymized.
- 400 for an invalid ID. 404 if not found.

## **4a. GET /api/applicants/{applicantId}/risk**

Returns `RiskAssessment` for the applicant.
Fields: assessmentId, applicantId, isolationForestScore, riskScore, riskLevel, degreeCentrality, communityId, connectedApplicants, assessedAt.

These are the drivers behind the risk score. 404 if the applicant has no assessment.

## **5. GET /api/graph/{applicantId}**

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

## **6. POST /api/cases**

Body: `{ "alertId", "assignedAnalyst" }`. Nothing else.
Returns `InvestigationCase`.
Fields: caseId, alertId, assignedAnalyst, priority, status, openedAt, closedAt, remarks.

Backend sets:
- status OPEN.
- priority from alert risk level: LOW, MEDIUM, HIGH stay the same. CRITICAL becomes URGENT.
- alert status becomes IN_PROGRESS.
- audit action `CASE_CREATED`.

409 if the alert already has a case.

## **7. GET /api/cases/{caseId}**

Returns `InvestigationCase`. 404 if missing.

## **7a. GET /api/cases**

Optional query: `status`, `alertId`.
Returns `InvestigationCase[]`, newest openedAt first. Maximum 100 rows.

- `alertId` lets the UI check whether an alert already has a case.

## **8. PUT /api/cases/{caseId}/decision**

Body: `{ "decision", "remarks", "performedBy"? }`.
- `decision` is required: CLEAR, ESCALATE, REPORT_SUSPICIOUS or FALSE_POSITIVE. Any other value returns 400.
- `remarks` is required, 10 to 5000 characters.
- `performedBy` is optional. It defaults to the case's assigned analyst.

Returns the updated `InvestigationCase`, flat, with `remarks` and `closedAt` set.

Backend does, in one database transaction:
- Saves the analyst decision, with `remarks` as the reason.
- Sets case status CLOSED and closedAt.
- ESCALATE sets the alert status ESCALATED. Every other decision sets it CLOSED.
- FALSE_POSITIVE also sets `isFalsePositive` true on the alert.
- Writes audit action `DECISION_RECORDED`.

If any step fails, nothing is saved. 409 if the case is already CLOSED.

## **9. GET /api/audit/{caseId}**

Returns `AuditLog[]`, oldest first.
Fields: auditId, applicantId, alertId, caseId, decisionId, action, performedBy, actionTimestamp, details.

`decisionId` is null until a decision is recorded.

## **Frontend type changes required**

- `AuditLog.decisionId`: `string | null`.
- `Applicant.name`: `string | null`.
- `Alert`: add `applicantName: string | null` and `externalApplicantId: string`.
- New type `AlertSummary` for section 1a.
- `DecisionRequest.remarks`: required.
- New call for `GET /api/cases` (section 7a) and `GET /api/applicants/{id}/risk` (section 4a).

## **Confirmed decisions**

- The alert list is capped at 500 rows, highest risk first.
- A case closes on every decision, including ESCALATE.
- The audit API lists oldest first. The page may show newest first.
- A null applicant name is allowed as a safeguard.
- Graph is an applicant-link view with direct neighbours only (section 5).