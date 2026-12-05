package com.meditrack.servlet;

import com.meditrack.util.DBConnection;
import com.meditrack.util.HtmlUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * DBTestServlet serves as an authenticated diagnostic endpoint to verify
 * MySQL database connectivity without exposing internal exceptions or credentials.
 *
 * URL pattern: /db-test
 */
@WebServlet(name = "DBTestServlet", urlPatterns = {"/db-test"})
public class DBTestServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendRedirect(request.getContextPath() + "/login?error=unauthorized");
            return;
        }

        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);
        response.setContentType("text/html;charset=UTF-8");

        boolean isSuccess = false;
        String dbName = "Unknown";
        String dbProduct = "MySQL";
        String serverTime = "Unknown";

        try (Connection conn = DBConnection.getConnection()) {
            if (conn != null && !conn.isClosed()) {
                DatabaseMetaData meta = conn.getMetaData();
                dbProduct = meta.getDatabaseProductName();
                dbName = conn.getCatalog();

                try (Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery("SELECT NOW() AS currentTime")) {
                    if (rs.next()) {
                        serverTime = rs.getString("currentTime");
                    }
                }
                isSuccess = true;
            }
        } catch (SQLException e) {
            getServletContext().log("[DBTestServlet] Database connectivity verification failed.", e);
        }

        String contextPath = HtmlUtil.escape(request.getContextPath());

        try (PrintWriter out = response.getWriter()) {
            out.println("<!DOCTYPE html>");
            out.println("<html lang=\"en\">");
            out.println("<head>");
            out.println("    <meta charset=\"UTF-8\">");
            out.println("    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">");
            out.println("    <title>System Database Status – MediTrack</title>");
            out.println("    <link rel=\"stylesheet\" href=\"" + contextPath + "/css/style.css\">");
            out.println("</head>");
            out.println("<body>");

            out.println("    <header class=\"public-navbar\">");
            out.println("        <a href=\"" + contextPath + "/dashboard\" class=\"brand-link\">");
            out.println("            <span class=\"brand-icon\">+</span>");
            out.println("            <span class=\"brand-text\">Medi<span class=\"brand-accent\">Track</span></span>");
            out.println("        </a>");
            out.println("        <a href=\"" + contextPath + "/dashboard\" class=\"btn btn-outline btn-sm\">&larr; Back to Dashboard</a>");
            out.println("    </header>");

            out.println("    <main class=\"public-container\" style=\"max-width: 720px;\">");
            out.println("        <div class=\"card\">");
            out.println("            <div class=\"card-header\">");
            out.println("                <div>");
            out.println("                    <h2 class=\"card-title\">Database Connectivity Diagnostic</h2>");
            out.println("                    <p class=\"card-subtitle\">Verified runtime connection status for MediTrack</p>");
            out.println("                </div>");
            if (isSuccess) {
                out.println("                <span class=\"badge badge-success\">CONNECTED</span>");
            } else {
                out.println("                <span class=\"badge badge-danger\">UNAVAILABLE</span>");
            }
            out.println("            </div>");

            out.println("            <div class=\"card-body\">");
            if (isSuccess) {
                out.println("                <div class=\"alert alert-success\">MySQL database connection is active and healthy.</div>");
                out.println("                <div class=\"table-responsive\">");
                out.println("                    <table class=\"data-table\">");
                out.println("                        <tbody>");
                out.println("                            <tr><td><strong>Database Engine</strong></td><td>" + HtmlUtil.escape(dbProduct) + "</td></tr>");
                out.println("                            <tr><td><strong>Target Schema</strong></td><td><code>" + HtmlUtil.escape(dbName) + "</code></td></tr>");
                out.println("                            <tr><td><strong>Server Timestamp</strong></td><td>" + HtmlUtil.escape(serverTime) + "</td></tr>");
                out.println("                            <tr><td><strong>Status</strong></td><td><span class=\"badge badge-success\">ACTIVE</span></td></tr>");
                out.println("                        </tbody>");
                out.println("                    </table>");
                out.println("                </div>");
            } else {
                out.println("                <div class=\"alert alert-danger\">");
                out.println("                    Unable to establish a database connection at this time. Please inspect server logs or contact your administrator.");
                out.println("                </div>");
            }

            out.println("                <div style=\"display: flex; gap: 0.75rem; margin-top: 1.5rem;\">");
            out.println("                    <a href=\"" + contextPath + "/dashboard\" class=\"btn btn-primary\">Return to Dashboard</a>");
            out.println("                    <a href=\"" + contextPath + "/db-test\" class=\"btn btn-outline\">Re-test Connection</a>");
            out.println("                </div>");
            out.println("            </div>");
            out.println("        </div>");
            out.println("    </main>");

            out.println("</body>");
            out.println("</html>");
        }
    }
}
