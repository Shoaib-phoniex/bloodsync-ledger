package servlet;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.Date;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import javax.servlet.http.Part;

import dbcon.Dbcon;
import mail.mail1;
import sms.SmsService;

@WebServlet("/Askblood")
@MultipartConfig(fileSizeThreshold = 1024 * 1024, maxFileSize = 5 * 1024 * 1024, maxRequestSize = 10 * 1024 * 1024)
public class Askblood extends HttpServlet {
    private static final long serialVersionUID = 1L;

    public Askblood() {
        super();
    }

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String name = request.getParameter("name");
        String email = request.getParameter("email");
        String number = request.getParameter("number");
        String address = request.getParameter("address");

        String age = request.getParameter("age");
        String hospital = request.getParameter("hospital");
        String bp = request.getParameter("bp");
        String gmail = request.getParameter("gmail");
        String bloodgroup = request.getParameter("bloodgroup");
        System.out.println("BloodGroup: " + bloodgroup);
        String location = request.getParameter("location");
        String gender = request.getParameter("gender");
        String blood = request.getParameter("bp");
        String id = request.getParameter("id");

        HttpSession session = request.getSession();
        session.setAttribute("email", email);

        Part filePart = request.getPart("file");
        InputStream fileContent = null;
        long fileSize = 0;

        if (filePart != null) {
            fileContent = filePart.getInputStream();
            fileSize = filePart.getSize();
        }

        try {
            Connection con = Dbcon.create();
            Connection con1 = Dbcon.create();

            String sql = "INSERT INTO blood.patient VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

         PreparedStatement ps = con.prepareStatement(sql);

         // IMPORTANT: Correct order (id first)
         ps.setString(1, id);
         ps.setString(2, name);
         ps.setString(3, email);
         ps.setString(4, number);
         ps.setString(5, address);
         ps.setString(6, gender);
         ps.setString(7, age);
         ps.setString(8, hospital);
         ps.setString(9, blood);          // from form (required component)
         ps.setString(10, bloodgroup);
         ps.setString(11, "requested");

         // donor fields (empty initially)
         ps.setString(12, "");
         ps.setString(13, "");

         // location + date
         ps.setString(14, location);

         java.sql.Date currentDate = new java.sql.Date(System.currentTimeMillis());
         ps.setDate(15, currentDate);

         // ✅ FIXED FILE UPLOAD (NO SIZE ERROR)
         if (filePart != null && filePart.getSize() > 0) {
        	 ps.setBinaryStream(16, filePart.getInputStream(), (int) filePart.getSize());
         } else {
             ps.setNull(16, java.sql.Types.BLOB);
         }

         // remaining fields
         ps.setString(17, "");
         ps.setString(18, "");
         ps.setString(19, "");
         ps.setString(20, "");
            int n = ps.executeUpdate();

            String time = new SimpleDateFormat("dd-MM-yyyy").format(new Date());

            if (n == 1) {

                if ("allusers".equals(gmail)) {

                    PreparedStatement ps1 = con1.prepareStatement("SELECT * FROM blood.donorlist");
                    ResultSet rs = ps1.executeQuery();

                    while (rs.next()) {

                        String donorEmail = rs.getString(3);
                        String phone = rs.getString(11);

                        mail1.main(donorEmail, "Blood needed for a patient with blood group " + bloodgroup + ", please check your application.");

                        if (phone != null && !phone.isEmpty()) {
                            System.out.println("Sending SMS to " + phone);
                            SmsService.sendSMS("+91" + phone);
                        } else {
                            System.out.println("Phone number missing");
                        }
                    }

                } else if ("donors".equals(gmail)) {

                    PreparedStatement ps2 = con1.prepareStatement("SELECT * FROM blood.donorlist WHERE donor_bgp='" + bloodgroup + "'");
                    ResultSet rs2 = ps2.executeQuery();

                    while (rs2.next()) {

                        String donorEmail = rs2.getString(3);
                        String phone = rs2.getString(11);

                        mail1.main(donorEmail, "Blood needed for a patient with blood group " + bloodgroup + ", please check your application.");

                        if (phone != null && !phone.isEmpty()) {
                            System.out.println("Sending SMS to " + phone);
                            SmsService.sendSMS("+91" + phone);
                        } else {
                            System.out.println("Phone number missing");
                        }
                    }
                }

                response.sendRedirect("doctorhome.jsp?success");
            } else {
                response.sendRedirect("error.jsp");
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}