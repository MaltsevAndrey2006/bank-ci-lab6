<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<html>
<head>
    <meta charset="UTF-8">
    <title>Банк — счета клиентов</title>
    <style>
        body { font-family: Arial, sans-serif; margin: 24px; color: #222; }
        table { border-collapse: collapse; margin: 12px 0; }
        th, td { border: 1px solid #999; padding: 6px 12px; text-align: left; }
        th { background: #e8eef7; }
        .cards { display: flex; gap: 12px; margin: 12px 0; }
        .card { border: 1px solid #99a; border-radius: 6px; padding: 8px 16px; background: #f7f9fc; }
        .card b { display: block; font-size: 20px; }
    </style>
</head>
<body>
    <h1>Банк — счета клиентов</h1>

    <!-- Форма поиска, фильтрации и сортировки -->
    <form method="get" action="accounts">
        Поиск (клиент / номер счёта):
        <input type="text" name="search" value="${search}">
        Тип:
        <select name="type">
            <option value="" ${type == '' ? 'selected' : ''}>Все</option>
            <option value="DEBIT" ${type == 'DEBIT' ? 'selected' : ''}>Дебетовый</option>
            <option value="SAVING" ${type == 'SAVING' ? 'selected' : ''}>Сберегательный</option>
        </select>
        Сортировка:
        <select name="sort">
            <option value="" ${sort == '' ? 'selected' : ''}>По умолчанию</option>
            <option value="balance" ${sort == 'balance' ? 'selected' : ''}>По балансу</option>
            <option value="owner" ${sort == 'owner' ? 'selected' : ''}>По фамилии</option>
        </select>
        <input type="submit" value="Применить">
        <a href="accounts">Сбросить</a>
    </form>

    <!-- Таблица счетов -->
    <table>
        <tr>
            <th>ID</th><th>Номер счёта</th><th>Клиент</th><th>Тип</th>
            <th>Баланс</th><th>Ставка, %</th>
        </tr>
        <c:forEach var="a" items="${accounts}">
            <tr>
                <td>${a.id}</td>
                <td>${a.number}</td>
                <td><c:out value="${a.owner.fullName}"/></td>
                <td>${a.type.title}</td>
                <td>${a.balance}</td>
                <td>${a.type == 'SAVING' ? a.interestRate : '—'}</td>
            </tr>
        </c:forEach>
        <c:if test="${count == 0}">
            <tr><td colspan="6">Ничего не найдено</td></tr>
        </c:if>
    </table>

    <!-- Статистика -->
    <h2>Статистика</h2>
    <div class="cards">
        <div class="card">Счетов<b>${count}</b></div>
        <div class="card">Клиентов в банке<b>${customersCount}</b></div>
        <div class="card">Общий баланс<b>${totalBalance}</b></div>
        <div class="card">Средний баланс<b><fmt:formatNumber value="${averageBalance}" maxFractionDigits="2"/></b></div>
        <div class="card">Максимальный баланс<b>${maxBalance}</b></div>
        <div class="card">Ожидаемые проценты<b>${expectedInterest}</b></div>
    </div>

    <!-- Отчёт по типам счетов -->
    <h2>Отчёт по типам счетов</h2>
    <table>
        <tr><th>Тип счёта</th><th>Количество</th><th>Суммарный баланс</th></tr>
        <c:forEach var="entry" items="${typeReport}">
            <tr>
                <td>${entry.key.title}</td>
                <td>${entry.value[0]}</td>
                <td>${entry.value[1]}</td>
            </tr>
        </c:forEach>
    </table>
</body>
</html>
