package andrey.dev.bank.web;

import andrey.dev.bank.logic.Account;
import andrey.dev.bank.logic.BankService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

@WebServlet("/accounts")
public class AccountServlet extends HttpServlet {

    private BankService service;

    @Override
    public void init() {
        service = new BankService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");

        String search = request.getParameter("search");
        String type = request.getParameter("type");
        String sort = request.getParameter("sort");

        List<Account> accounts = service.search(search, type, sort);

        request.setAttribute("accounts", accounts);
        request.setAttribute("count", accounts.size());
        request.setAttribute("totalBalance", service.getTotalBalance(accounts));
        request.setAttribute("averageBalance", service.getAverageBalance(accounts));
        request.setAttribute("maxBalance", service.getMaxBalance(accounts));
        request.setAttribute("expectedInterest", service.getTotalExpectedInterest(accounts));
        request.setAttribute("typeReport", service.getTypeReport(accounts));
        request.setAttribute("customersCount", service.getCustomers().size());

        request.setAttribute("search", search == null ? "" : search);
        request.setAttribute("type", type == null ? "" : type);
        request.setAttribute("sort", sort == null ? "" : sort);

        request.getRequestDispatcher("/WEB-INF/accounts.jsp").forward(request, response);
    }
}
