<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Recall search · Shelfcheck</title>
    <link rel="stylesheet" href="<c:url value='/shelfcheck.css' />">
    <script src="<c:url value='/recall-browser.js' />" defer></script>
</head>
<body>
    <c:set var="activeView" value="search" />
    <%@ include file="site-header.jspf" %>
    <main class="container">
        <section class="workspace-heading" aria-labelledby="page-title">
            <h1 id="page-title">Recall archive</h1>
            <c:if test="${not empty earliestRecall}">
                <p class="workspace-meta">Earliest saved notice <span><c:out value="${earliestRecall}" /></span></p>
            </c:if>
        </section>

        <%@ include file="search-form.jspf" %>

        <c:choose>
            <c:when test="${not empty searchError}">
                <p class="import-status" role="status"><c:out value="${searchError}" /></p>
            </c:when>
            <c:when test="${not empty query and empty notices}">
                <p class="import-status" role="status">No matches in the saved CPSC notices for &ldquo;<c:out value="${query}" />&rdquo; on this page.</p>
            </c:when>
            <c:when test="${not empty notices}">
                <div class="results-bar">
                    <span><strong><c:out value="${noticeCount}" /></strong> <c:choose><c:when test="${noticeCount eq 1}">match</c:when><c:otherwise>matches</c:otherwise></c:choose> shown for &ldquo;<c:out value="${query}" />&rdquo;</span>
                    <span>Newest first</span>
                </div>
                <%@ include file="recall-browser.jspf" %>
            </c:when>
        </c:choose>

        <c:if test="${empty searchError and (resultPage gt 1 or hasNext)}">
            <nav class="search-pages" aria-label="Search results pages">
                <c:if test="${resultPage gt 1}">
                    <c:url var="previousPage" value="/search"><c:param name="q" value="${query}" /><c:param name="page" value="${resultPage - 1}" /></c:url>
                    <a href="<c:out value='${previousPage}' />">Previous</a>
                </c:if>
                <c:if test="${hasNext}">
                    <c:url var="nextPage" value="/search"><c:param name="q" value="${query}" /><c:param name="page" value="${resultPage + 1}" /></c:url>
                    <a href="<c:out value='${nextPage}' />">Next</a>
                </c:if>
            </nav>
        </c:if>
    </main>
</body>
</html>
