<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Weekly checklist · Shelfcheck</title>
    <link rel="stylesheet" href="<c:url value='/shelfcheck.css' />">
</head>
<body>
    <header class="site-header">
        <div class="container header-content">
            <a class="brand" href="<c:url value='/' />">Shelfcheck</a>
            <nav class="header-links" aria-label="Shelfcheck">
                <a href="<c:url value='/' />">Recent recalls</a>
                <a href="https://www.cpsc.gov/Recalls">CPSC recalls <span aria-hidden="true">↗</span></a>
            </nav>
        </div>
    </header>
    <main class="container checklist-page">
        <section class="workspace-heading checklist-heading" aria-labelledby="page-title">
            <div>
                <h1 id="page-title">Weekly recall checklist</h1>
                <p class="workspace-meta"><c:out value="${fromDate}" /> &ndash; <c:out value="${throughDate}" /></p>
            </div>
            <c:if test="${not empty groups}">
                <button class="action-button print-button" type="button" onclick="window.print()">Print checklist</button>
            </c:if>
        </section>
        <c:choose>
            <c:when test="${unavailable}">
                <p class="import-status" role="status">The checklist is temporarily unavailable. Check the <a href="https://www.cpsc.gov/Recalls">official recall list</a> for current notices.</p>
            </c:when>
            <c:otherwise>
                <div class="results-bar">
                    <span><strong><c:out value="${noticeCount}" /></strong> <c:choose><c:when test="${noticeCount eq 1}">notice</c:when><c:otherwise>notices</c:otherwise></c:choose></span>
                    <span>U.S. Consumer Product Safety Commission</span>
                </div>
                <c:if test="${empty groups}"><p class="import-status">No recall notices are available for these dates.</p></c:if>
                <c:forEach var="group" items="${groups}">
                    <section class="checklist-group">
                        <h2><c:out value="${group.key}" /></h2>
                        <ul>
                            <c:forEach var="item" items="${group.value}">
                                <li data-recall-id="<c:out value='${item.id()}' />">
                                    <span class="checklist-box" aria-hidden="true"></span>
                                    <span class="checklist-product"><c:out value="${empty item.products() ? item.title() : item.products()}" /></span>
                                    <c:if test="${not empty item.sourceUrl()}">
                                        <a href="<c:out value='${item.sourceUrl()}' />" aria-label="Official notice for <c:out value='${item.title()}' />">Official notice <span aria-hidden="true">↗</span></a>
                                    </c:if>
                                </li>
                            </c:forEach>
                        </ul>
                    </section>
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </main>
</body>
</html>
