<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="description" content="Recent U.S. consumer product recalls for secondhand shops.">
    <title>Product recalls · Shelfcheck</title>
    <link rel="stylesheet" href="<c:url value='/shelfcheck.css' />">
</head>
<body>
    <header class="site-header">
        <div class="container header-content">
            <a class="brand" href="<c:url value='/' />">Shelfcheck</a>
            <nav class="header-links" aria-label="Shelfcheck">
                <a href="<c:url value='/checklist' />">Weekly checklist</a>
                <a href="https://www.cpsc.gov/Recalls">CPSC recalls <span aria-hidden="true">↗</span></a>
            </nav>
        </div>
    </header>

    <main class="container">
        <section class="workspace-heading" aria-labelledby="page-title">
            <h1 id="page-title">Recent product recalls</h1>
            <c:if test="${not empty lastImportTime}">
                <p class="workspace-meta">Last successful import <time id="last-import" datetime="<c:out value='${lastImportTime}' />"><c:out value="${lastImportLabel}" /></time></p>
            </c:if>
        </section>

        <%@ include file="search-form.jspf" %>

        <div class="results-bar">
            <span><strong><c:out value="${noticeCount}" /></strong> <c:choose><c:when test="${noticeCount eq 1}">notice</c:when><c:otherwise>notices</c:otherwise></c:choose> in the last 30 days</span>
            <span>Newest first</span>
        </div>

        <c:choose>
            <c:when test="${status eq 'PREPARING' or status eq 'IMPORTING'}">
                <p class="import-status" role="status">Checking the CPSC feed&hellip;</p>
            </c:when>
            <c:when test="${status eq 'FEED_FAILED'}">
                <p class="import-status" role="status">The latest CPSC import failed. Any saved notices appear below.</p>
            </c:when>
            <c:when test="${status eq 'DATABASE_FAILED'}">
                <p class="import-status" role="status">Shelfcheck couldn&rsquo;t complete a database operation. Check the <a href="https://www.cpsc.gov/Recalls">official recall list</a> for current notices.</p>
            </c:when>
            <c:when test="${empty notices}">
                <p class="import-status">The CPSC feed returned no notices for this period.</p>
            </c:when>
        </c:choose>

        <c:if test="${not empty notices}">
        </c:if>
    </main>
</body>
</html>
