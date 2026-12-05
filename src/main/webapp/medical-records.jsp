<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="com.meditrack.model.MedicalRecord" %>
<%@ page import="com.meditrack.model.MedicalDocument" %>
<%@ page import="com.meditrack.util.HtmlUtil" %>
<%@ page import="java.util.List" %>
<%
    Integer userId = (session != null) ? (Integer) session.getAttribute("userId") : null;
    String userName = (session != null) ? (String) session.getAttribute("userName") : null;
    if (userId == null) {
        response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
        return;
    }

    List<MedicalRecord> records = (List<MedicalRecord>) request.getAttribute("records");
    int recordCount = (request.getAttribute("recordCount") != null) ? (Integer) request.getAttribute("recordCount") : (records != null ? records.size() : 0);

    List<MedicalDocument> documents = (List<MedicalDocument>) request.getAttribute("documents");
    int docCount = (request.getAttribute("docCount") != null) ? (Integer) request.getAttribute("docCount") : (documents != null ? documents.size() : 0);
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Medical History &amp; Documents – MediTrack</title>
    <link rel="stylesheet" href="<%= request.getContextPath() %>/css/style.css">
</head>
<body>

<div class="app-layout">
    <jsp:include page="includes/sidebar.jsp">
        <jsp:param name="active" value="records" />
    </jsp:include>

    <div class="app-main">
        <jsp:include page="includes/topbar.jsp">
            <jsp:param name="pageTitle" value="Medical Records &amp; Documents" />
            <jsp:param name="pageSubtitle" value="Track clinical histories, diagnoses, treatments, and digital files." />
        </jsp:include>

        <main class="app-content">

            <%
                String successMessage = (String) request.getAttribute("successMessage");
                if (successMessage != null && !successMessage.isEmpty()) {
            %>
                <div class="alert alert-success" role="alert">
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="flex-shrink: 0; margin-top: 1px;"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
                    <span><%= HtmlUtil.escape(successMessage) %></span>
                </div>
            <% } %>

            <%
                String errorMessage = (String) request.getAttribute("errorMessage");
                if (errorMessage != null && !errorMessage.isEmpty()) {
            %>
                <div class="alert alert-danger" role="alert">
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="flex-shrink: 0; margin-top: 1px;"><circle cx="12" cy="12" r="10"/><line x1="12" x2="12" y1="8" y2="12"/><line x1="12" x2="12.01" y1="16" y2="16"/></svg>
                    <span><%= HtmlUtil.escape(errorMessage) %></span>
                </div>
            <% } %>

            <!-- Section 1: Clinical Records (Powder Blue Themed) -->
            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1.125rem;">
                <div class="section-title" style="margin-bottom: 0;">
                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M14.5 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7.5L14.5 2z"/><polyline points="14 2 14 8 20 8"/><line x1="16" x2="8" y1="13" y2="13"/><line x1="16" x2="8" y1="17" y2="17"/></svg>
                    <span>Clinical Consultation Records (<%= recordCount %>)</span>
                </div>
                <div style="display: flex; gap: 0.5rem;">
                    <a href="<%= request.getContextPath() %>/medical-records/add" class="btn btn-primary btn-sm">+ Add Clinical Record</a>
                    <a href="#upload-section" class="btn btn-outline btn-sm">Upload File</a>
                </div>
            </div>

            <% if (records == null || records.isEmpty()) { %>
                <div class="empty-state" style="margin-bottom: 2.25rem;">
                    <div class="empty-state-icon" style="background-color: var(--mod-records-badge); color: var(--mod-records-accent);">
                        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14.5 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7.5L14.5 2z"/><polyline points="14 2 14 8 20 8"/></svg>
                    </div>
                    <div class="empty-state-title">No Clinical Records Yet</div>
                    <p class="empty-state-description">Record diagnoses, doctor observations, and treatment plans for long-term health tracking.</p>
                    <a href="<%= request.getContextPath() %>/medical-records/add" class="btn btn-sm btn-primary">+ Add First Clinical Record</a>
                </div>
            <% } else { %>
                <div style="display: flex; flex-direction: column; gap: 1.25rem; margin-bottom: 2.5rem;">
                    <% for (MedicalRecord rec : records) { %>
                        <div class="card" id="record-<%= rec.getRecordId() %>" style="border-left: 4px solid var(--mod-records-accent); margin-bottom: 0;">
                            <div class="card-header">
                                <div>
                                    <div style="display: flex; align-items: center; gap: 0.625rem;">
                                        <span class="card-title" style="font-size: 1.0625rem;"><%= HtmlUtil.escape(rec.getConditionName()) %></span>
                                        <span class="badge badge-blue"><%= rec.getVisitDate().toString() %></span>
                                    </div>
                                    <div class="text-secondary" style="font-size: 0.8125rem; margin-top: 0.25rem;">
                                        <% if (rec.getDoctorName() != null && !rec.getDoctorName().trim().isEmpty()) { %>
                                            <span>Dr. <%= HtmlUtil.escape(rec.getDoctorName()) %></span>
                                        <% } %>
                                        <% if (rec.getHospitalName() != null && !rec.getHospitalName().trim().isEmpty()) { %>
                                            <span> &bull; <%= HtmlUtil.escape(rec.getHospitalName()) %></span>
                                        <% } %>
                                    </div>
                                </div>
                                <div style="display: flex; gap: 0.375rem;">
                                    <a href="<%= request.getContextPath() %>/medical-records/edit?id=<%= rec.getRecordId() %>" class="btn btn-sm btn-outline">Edit</a>
                                    <form action="<%= request.getContextPath() %>/medical-records/delete" method="POST" style="display: inline;" onsubmit="return confirm('Are you sure you want to delete this medical record? Any attached files will remain in your document repository.');">
                                        <input type="hidden" name="csrfToken" value="<%= session.getAttribute("csrfToken") %>">
                                        <input type="hidden" name="recordId" value="<%= rec.getRecordId() %>">
                                        <button type="submit" class="btn btn-sm btn-outline-danger">Delete</button>
                                    </form>
                                </div>
                            </div>

                            <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 1rem;">
                                <div>
                                    <span class="text-secondary" style="font-size: 0.75rem; text-transform: uppercase; font-weight: 700; font-family: var(--font-heading);">Diagnosis</span>
                                    <div style="margin-top: 0.35rem; font-size: 0.875rem; background: var(--bg-main); padding: 0.875rem; border-radius: var(--radius-sm); border: 1px solid var(--border-color);">
                                        <%= HtmlUtil.escapeWithLineBreaks(rec.getDiagnosis()) %>
                                    </div>
                                </div>
                                <div>
                                    <span class="text-secondary" style="font-size: 0.75rem; text-transform: uppercase; font-weight: 700; font-family: var(--font-heading);">Treatment &amp; Prescriptions</span>
                                    <div style="margin-top: 0.35rem; font-size: 0.875rem; background: var(--bg-main); padding: 0.875rem; border-radius: var(--radius-sm); border: 1px solid var(--border-color);">
                                        <%= HtmlUtil.escapeWithLineBreaks(rec.getTreatment()) %>
                                    </div>
                                </div>
                            </div>

                            <% if (rec.getNotes() != null && !rec.getNotes().trim().isEmpty()) { %>
                                <div style="margin-top: 1rem;">
                                    <span class="text-secondary" style="font-size: 0.75rem; text-transform: uppercase; font-weight: 700; font-family: var(--font-heading);">Additional Notes</span>
                                    <div style="margin-top: 0.35rem; font-size: 0.875rem; background: var(--bg-main); padding: 0.875rem; border-radius: var(--radius-sm); border: 1px solid var(--border-color);">
                                        <%= HtmlUtil.escapeWithLineBreaks(rec.getNotes()) %>
                                    </div>
                                </div>
                            <% } %>

                            <!-- Attached Documents -->
                            <% if (rec.getAttachedDocuments() != null && !rec.getAttachedDocuments().isEmpty()) { %>
                                <div style="margin-top: 1rem; padding-top: 0.875rem; border-top: 1px solid var(--border-color);">
                                    <span class="text-secondary" style="font-size: 0.75rem; text-transform: uppercase; font-weight: 700; font-family: var(--font-heading);">Attached Documents (<%= rec.getAttachedDocuments().size() %>)</span>
                                    <div style="display: flex; flex-wrap: wrap; gap: 0.5rem; margin-top: 0.5rem;">
                                        <% for (MedicalDocument attDoc : rec.getAttachedDocuments()) { %>
                                            <div style="display: flex; align-items: center; gap: 0.5rem; padding: 0.4rem 0.75rem; background: var(--mod-docs-bg); border: 1px solid var(--mod-docs-border); border-radius: var(--radius-sm);">
                                                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" color="var(--mod-docs-accent)"><path d="M14.5 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7.5L14.5 2z"/><polyline points="14 2 14 8 20 8"/></svg>
                                                <span style="font-size: 0.8125rem; font-weight: 600; color: var(--deep-forest);"><%= HtmlUtil.escape(attDoc.getOriginalFilename()) %></span>
                                                <span class="text-muted" style="font-size: 0.75rem;">(<%= attDoc.getFormattedFileSize() %>)</span>
                                                <a href="<%= request.getContextPath() %>/medical-documents/download?id=<%= attDoc.getDocumentId() %>" class="btn btn-sm btn-outline" style="padding: 0.15rem 0.5rem; font-size: 0.75rem;">Download</a>
                                            </div>
                                        <% } %>
                                    </div>
                                </div>
                            <% } %>
                        </div>
                    <% } %>
                </div>
            <% } %>

            <!-- Section 2: Uploaded Documents Repository (Lavender Themed) -->
            <div id="upload-section">
                <div class="section-title">
                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" x2="12" y1="3" y2="15"/></svg>
                    <span>Medical Documents Repository (<%= docCount %>)</span>
                </div>

                <!-- Upload Form Card -->
                <div class="card" style="background: var(--mod-docs-bg); border-color: var(--mod-docs-border); border-top: 4px solid var(--mod-docs-accent);">
                    <div class="card-header" style="border-bottom-color: var(--mod-docs-border);">
                        <span class="card-title">Upload New Medical Document</span>
                        <span class="text-secondary" style="font-size: 0.75rem;">PDF, JPG, PNG &bull; Max 10 MB</span>
                    </div>

                    <form action="<%= request.getContextPath() %>/medical-documents/upload" 
                          method="POST" 
                          enctype="multipart/form-data" 
                          id="docUploadForm">
                        <input type="hidden" name="csrfToken" value="<%= session.getAttribute("csrfToken") %>">

                        <div class="form-row">
                            <div class="form-group">
                                <label class="form-label" for="docFile">Document File <span class="required">*</span></label>
                                <input type="file" 
                                       name="file" 
                                       id="docFile" 
                                       class="form-control" 
                                       accept=".pdf,.jpg,.jpeg,.png" 
                                       required>
                            </div>

                            <div class="form-group">
                                <label class="form-label" for="documentType">Document Type <span class="required">*</span></label>
                                <select name="documentType" id="documentType" class="form-select" required>
                                    <option value="Prescription">Prescription</option>
                                    <option value="Lab Report">Lab Report</option>
                                    <option value="Blood Test">Blood Test</option>
                                    <option value="X-Ray">X-Ray</option>
                                    <option value="MRI / CT Scan">MRI / CT Scan</option>
                                    <option value="Discharge Summary">Discharge Summary</option>
                                    <option value="Medical Certificate">Medical Certificate</option>
                                    <option value="Other">Other</option>
                                </select>
                            </div>

                            <div class="form-group">
                                <label class="form-label" for="recordId">Link to Clinical Record</label>
                                <select name="recordId" id="recordId" class="form-select">
                                    <option value="">-- Standalone (No Link) --</option>
                                    <% if (records != null && !records.isEmpty()) { %>
                                        <% for (MedicalRecord r : records) { %>
                                            <option value="<%= r.getRecordId() %>">
                                                <%= HtmlUtil.escape(r.getConditionName()) %> (<%= r.getVisitDate() %>)
                                            </option>
                                        <% } %>
                                    <% } %>
                                </select>
                            </div>
                        </div>

                        <div class="form-group">
                            <label class="form-label" for="description">Description / Notes</label>
                            <input type="text" 
                                   name="description" 
                                   id="description" 
                                   class="form-control" 
                                   placeholder="e.g. Annual blood profile and lipid panel report"
                                   maxlength="255">
                        </div>

                        <div style="display: flex; justify-content: flex-end;">
                            <button type="submit" class="btn btn-primary" id="btnUploadSubmit">
                                Upload Document
                            </button>
                        </div>
                    </form>
                </div>

                <!-- Documents Table -->
                <% if (documents == null || documents.isEmpty()) { %>
                    <div class="empty-state">
                        <div class="empty-state-icon" style="background-color: var(--mod-docs-badge); color: var(--mod-docs-accent);">
                            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" x2="12" y1="3" y2="15"/></svg>
                        </div>
                        <div class="empty-state-title">No Uploaded Files</div>
                        <p class="empty-state-description">Upload doctor prescriptions, diagnostic reports, and medical imaging scans to have them safely stored.</p>
                    </div>
                <% } else { %>
                    <div class="card" style="padding: 0; overflow: hidden;">
                        <div class="table-responsive">
                            <table class="table">
                                <thead>
                                    <tr>
                                        <th>File Name</th>
                                        <th>Type</th>
                                        <th>Associated Record</th>
                                        <th>Size</th>
                                        <th>Date</th>
                                        <th style="text-align: right;">Actions</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <% for (MedicalDocument doc : documents) { %>
                                        <tr>
                                            <td>
                                                <div style="font-weight: 700; color: var(--deep-forest);"><%= HtmlUtil.escape(doc.getOriginalFilename()) %></div>
                                                <% if (doc.getDescription() != null && !doc.getDescription().trim().isEmpty()) { %>
                                                    <div class="text-secondary" style="font-size: 0.75rem;"><%= HtmlUtil.escape(doc.getDescription()) %></div>
                                                <% } %>
                                            </td>
                                            <td>
                                                <span class="badge badge-lavender"><%= HtmlUtil.escape(doc.getDocumentType()) %></span>
                                            </td>
                                            <td>
                                                <% if (doc.getRecordId() != null && doc.getRecordId() > 0) { %>
                                                    <a href="#record-<%= doc.getRecordId() %>" style="font-size: 0.8125rem; font-weight: 600;">
                                                        <%= (doc.getConditionName() != null) ? HtmlUtil.escape(doc.getConditionName()) : ("Record #" + doc.getRecordId()) %>
                                                    </a>
                                                <% } else { %>
                                                    <span class="text-muted" style="font-size: 0.75rem;">Standalone</span>
                                                <% } %>
                                            </td>
                                            <td style="font-size: 0.8125rem; color: var(--text-secondary);"><%= doc.getFormattedFileSize() %></td>
                                            <td style="font-size: 0.8125rem; color: var(--text-secondary);"><%= doc.getUploadedAt() != null ? doc.getUploadedAt().toString().substring(0, 10) : "-" %></td>
                                            <td style="text-align: right; white-space: nowrap;">
                                                <a href="<%= request.getContextPath() %>/medical-documents/download?id=<%= doc.getDocumentId() %>" class="btn btn-sm btn-outline">Download</a>
                                                <form action="<%= request.getContextPath() %>/medical-documents/delete" method="POST" style="display: inline;" onsubmit="return confirm('Are you sure you want to delete this medical document?');">
                                                    <input type="hidden" name="csrfToken" value="<%= session.getAttribute("csrfToken") %>">
                                                    <input type="hidden" name="documentId" value="<%= doc.getDocumentId() %>">
                                                    <button type="submit" class="btn btn-sm btn-outline-danger">Delete</button>
                                                </form>
                                            </td>
                                        </tr>
                                    <% } %>
                                </tbody>
                            </table>
                        </div>
                    </div>
                <% } %>
            </div>

        </main>
    </div>
</div>

<script src="<%= request.getContextPath() %>/js/app.js"></script>
</body>
</html>
