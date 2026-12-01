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

@WebServlet("/Doctorlog")
public class Doctorlog extends HttpServlet {
    private static final long serialVersionUID = 1L;

    public Doctorlog() {
        super();
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Connection con;
        String doctoremail = request.getParameter("email");
        String ps = request.getParameter("password");

        try {
            con = Dbcon.create();
            Statement st = con.createStatement();

            ResultSet rs = st.executeQuery(
                "SELECT * FROM blood.hospitaldetails WHERE email='" + doctoremail + "' AND password='" + ps + "'"
            );

            // ✅ FIX: use IF (not while)
            if (rs.next()) {

                // ✅ CREATE SESSION ONLY AFTER SUCCESS
                HttpSession session = request.getSession();

                session.setAttribute("doctoremail", doctoremail); // hospital login
                session.setAttribute("role", "hospital");         // optional (best practice)

                session.setAttribute("h_name", rs.getString(2));
                session.setAttribute("d_number", rs.getString(5));
                session.setAttribute("d_addres", rs.getString(7));

                response.sendRedirect("doctorhome.jsp");

            } else {
                request.setAttribute("errorMsg", "Email or Password does not match");
                request.getRequestDispatcher("doctorlogin.jsp").forward(request, response);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}