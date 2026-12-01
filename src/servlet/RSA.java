//package servlet;
//
//import java.io.IOException;
//import java.io.PrintWriter;
//import java.security.KeyPair;
//import java.security.KeyPairGenerator;
//import java.security.PrivateKey;
//import java.security.PublicKey;
//
//import javax.crypto.Cipher;
//import javax.servlet.ServletException;
//import javax.servlet.annotation.WebServlet;
//import javax.servlet.http.HttpServlet;
//import javax.servlet.http.HttpServletRequest;
//import javax.servlet.http.HttpServletResponse;
//
//@WebServlet("/RSAServlet")
//public class RSA extends HttpServlet {
//	private static final long serialVersionUID = 1L;
//
//	private static final String ALGORITHM = "RSA";
//
//	protected void doGet(HttpServletRequest request, HttpServletResponse response)
//			throws ServletException, IOException {
//
//		response.setContentType("text/html");
//		PrintWriter out = response.getWriter();
//
//		try {
//
//			KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance(ALGORITHM);
//			keyPairGenerator.initialize(2048);
//			KeyPair keyPair = keyPairGenerator.generateKeyPair();
//
//			PublicKey publicKey = keyPair.getPublic();
//			PrivateKey privateKey = keyPair.getPrivate();
//
//			String originalMessage = "Hello RSA Encryption";
//
//			Cipher cipher = Cipher.getInstance(ALGORITHM);
//			cipher.init(Cipher.ENCRYPT_MODE, publicKey);
//			byte[] encryptedBytes = cipher.doFinal(originalMessage.getBytes());
//
//			cipher.init(Cipher.DECRYPT_MODE, privateKey);
//			byte[] decryptedBytes = cipher.doFinal(encryptedBytes);
//
//			String decryptedMessage = new String(decryptedBytes);
//
//			out.println("<h2>RSA Encryption Example</h2>");
//			out.println("<p><b>Original Message:</b> " + originalMessage + "</p>");
//			out.println("<p><b>Encrypted (Base64):</b> " + java.util.Base64.getEncoder().encodeToString(encryptedBytes)
//					+ "</p>");
//			out.println("<p><b>Decrypted Message:</b> " + decryptedMessage + "</p>");
//
//		} catch (Exception e) {
//			e.printStackTrace(out);
//		}
//	}
//}


package servlet;

import java.io.IOException;
import java.io.PrintWriter;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/RSAServlet")
public class RSA extends HttpServlet {
    private static final long serialVersionUID = 1L;

    private static final String ALGORITHM = "RSA";

    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("text/html");
        PrintWriter out = response.getWriter();

        try {
           
            KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance(ALGORITHM);
            keyPairGenerator.initialize(2048);
            KeyPair keyPair = keyPairGenerator.generateKeyPair();

            PublicKey publicKey = keyPair.getPublic();
            PrivateKey privateKey = keyPair.getPrivate();

            String originalMessage = "Hello RSA Encryption";

            
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, publicKey);
            byte[] encryptedBytes = cipher.doFinal(originalMessage.getBytes());

         
            cipher.init(Cipher.DECRYPT_MODE, privateKey);
            byte[] decryptedBytes = cipher.doFinal(encryptedBytes);

            String decryptedMessage = new String(decryptedBytes);

        
            out.println("<h2>RSA Encryption Example</h2>");
            out.println("<p><b>Original Message:</b> " + originalMessage + "</p>");
            out.println("<p><b>Encrypted (Base64):</b> " + java.util.Base64.getEncoder().encodeToString(encryptedBytes) + "</p>");
            out.println("<p><b>Decrypted Message:</b> " + decryptedMessage + "</p>");

        } catch (Exception e) {
            e.printStackTrace(out);
        }
    }
    
    
    public String encryptKey(byte[] key) throws Exception {

        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
        keyGen.initialize(2048);

        KeyPair pair = keyGen.generateKeyPair();

        PublicKey pub = pair.getPublic();

        Cipher cipher = Cipher.getInstance("RSA");

        cipher.init(Cipher.ENCRYPT_MODE, pub);

        byte[] encrypted = cipher.doFinal(key);

        return Base64.getEncoder().encodeToString(encrypted);
    }

}




