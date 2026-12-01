package servlet;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

import dbcon.Dbcon;

@WebServlet("/Donorlog")
public class Donorlog extends HttpServlet {
    private static final long serialVersionUID = 1L;

    public Donorlog() {
        super();
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Connection con;
        String email = request.getParameter("email");
        String ps = request.getParameter("password");

        int z = 0;

        try {
            con = Dbcon.create();
            Statement st = con.createStatement();

            ResultSet rs = st.executeQuery(
                "SELECT * FROM blood.donorlist WHERE donor_email='" + email + "' AND donor_password='" + ps + "'"
            );

            if (rs.next()) {
                z = 1;

                // ✅ CREATE SESSION ONLY AFTER SUCCESS
                HttpSession session = request.getSession();

                session.setAttribute("email", email);        // keep (if system needs it)
                session.setAttribute("donoremail", email);   // MUST keep (important)
                session.setAttribute("donornumber", rs.getString(11)); // ADD THIS   // donor-specific

                session.setAttribute("mobile", rs.getString(11));
                session.setAttribute("bgp", rs.getString(5));
            }

            if (z == 0) {
                request.setAttribute("errorMsg", "Email or Password does not match");
                request.getRequestDispatcher("donorlogin.jsp").forward(request, response);
            } else {
                response.sendRedirect("donorhome.jsp");
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}