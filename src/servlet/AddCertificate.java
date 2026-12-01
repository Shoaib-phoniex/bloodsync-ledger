//
//package servlet;
//
//import java.io.IOException;
//import java.io.ByteArrayInputStream;
//import java.io.InputStream;
//import java.sql.*;
//import java.text.SimpleDateFormat;
//import java.util.Calendar;
//
//import javax.servlet.ServletException;
//import javax.servlet.annotation.WebServlet;
//import javax.servlet.http.*;
//
//import org.json.JSONObject;
//
//import com.amazonaws.auth.AWSStaticCredentialsProvider;
//import com.amazonaws.auth.BasicAWSCredentials;
//import com.amazonaws.client.builder.AwsClientBuilder;
//import com.amazonaws.services.s3.*;
//import com.amazonaws.services.s3.model.*;
//
//import org.web3j.crypto.*;
//import org.web3j.protocol.Web3j;
//import org.web3j.protocol.http.HttpService;
//import org.web3j.utils.Numeric;
//
//import java.math.BigInteger;
//
//import dbcon.Dbcon;
//
//@WebServlet("/AddCertificate")
//public class AddCertificate extends HttpServlet {
//
//	private static final long serialVersionUID = 1L;
//
//	protected void doPost(HttpServletRequest request, HttpServletResponse response)
//			throws ServletException, IOException {
//
//		String dname = request.getParameter("dname");
//		String dmail = request.getParameter("dmail");
//		String dnumber = request.getParameter("dnumber");
//		String hname = request.getParameter("hname");
//		String hmail = request.getParameter("hmail");
//		String hnumber = request.getParameter("hnumber");
//		String date = request.getParameter("date");
//
//		final String FILEBASE_KEY = "54384B45F3E3515335CB";
//		final String FILEBASE_SECRET = "ztyB6dXcFW8BS3bKLN5s2hsfaIogWmUP5y0WMBQX";
//		final String FILEBASE_BUCKET = "blooddonation";
//		final String FILEBASE_ENDPOINT = "https://s3.filebase.com";
//
//		final String GANACHE_URL = "http://10.28.6.93:7545";
//		final String PRIVATE_KEY = "0x649bd136a82cc91cc2edd0d247a5eaa3ba7f1f6beea6ab5c934ce52f21c63b48";
//
//		try {
//
//			Connection con = Dbcon.create();
//
//			PreparedStatement ps = con.prepareStatement("INSERT INTO blood.certificate VALUES(id,?,?,?,?,?,?,?)",
//					Statement.RETURN_GENERATED_KEYS);
//
//			ps.setString(1, dname);
//			ps.setString(2, dmail);
//			ps.setString(3, dnumber);
//			ps.setString(4, hname);
//			ps.setString(5, hmail);
//			ps.setString(6, hnumber);
//			ps.setString(7, date);
//
//			int reg = ps.executeUpdate();
//			ResultSet rs = ps.getGeneratedKeys();
//			int certificateId = (rs.next()) ? rs.getInt(1) : -1;
//			rs.close();
//			ps.close();
//
//			if (reg != 1 || certificateId == -1) {
//				response.sendRedirect("error.jsp");
//				return;
//			}
//
//			PreparedStatement ps2 = con.prepareStatement("SELECT * FROM donorlist WHERE donor_email=?");
//			ps2.setString(1, dmail);
//
//			ResultSet donorRS = ps2.executeQuery();
//
//			if (!donorRS.next()) {
//				response.sendRedirect("error.jsp?msg=DonorNotFound");
//				return;
//			}
//
//			String bloodGroup = donorRS.getString(5);
//			donorRS.close();
//			ps2.close();
//
//			SimpleDateFormat dbFormat = new SimpleDateFormat("yyyy-MM-dd");
//			SimpleDateFormat outFormat = new SimpleDateFormat("dd-MM-yyyy");
//
//			java.util.Date parsedDate = dbFormat.parse(date);
//
//			Calendar cal = Calendar.getInstance();
//			cal.setTime(parsedDate);
//			cal.add(Calendar.MONTH, 3);
//
//			String afterDate = outFormat.format(cal.getTime());
//
//			PreparedStatement ps3 = con.prepareStatement(
//					"INSERT INTO blood.donatedetails VALUES(id,?,?,?,?,?,?,?,?,?,?,?,?)",
//					Statement.RETURN_GENERATED_KEYS);
//
//			ps3.setString(1, "Donated In Camp");
//			ps3.setString(2, hname);
//			ps3.setString(3, bloodGroup);
//			ps3.setString(4, "blood");
//			ps3.setString(5, dmail);
//			ps3.setString(6, dnumber);
//			ps3.setString(7, outFormat.format(parsedDate));
//			ps3.setString(8, afterDate);
//			ps3.setString(9, "donated");
//			ps3.setString(10, "");
//			ps3.setString(11, "");
//			ps3.setString(12, "");
//
//			ps3.executeUpdate();
//
//			ResultSet rs3 = ps3.getGeneratedKeys();
//			int donationId = (rs3.next()) ? rs3.getInt(1) : -1;
//			rs3.close();
//			ps3.close();
//
//			if (donationId == -1) {
//				response.sendRedirect("error.jsp?msg=DonationInsertFailed");
//				return;
//			}
//
//			JSONObject obj = new JSONObject();
//			obj.put("certificate_id", certificateId);
//			obj.put("donation_id", donationId);
//			obj.put("donor_name", dname);
//			obj.put("hospital_name", hname);
//			obj.put("blood_group", bloodGroup);
//			obj.put("date", outFormat.format(parsedDate));
//			obj.put("next_donation", afterDate);
//
//			byte[] jsonBytes = obj.toString().getBytes("UTF-8");
//
//			Ascon ascon = new Ascon();
//			byte[] key = ascon.generateKey();
//			byte[] nonce = ascon.generateNonce();
//			byte[] encryptedJson = ascon.encrypt(key, nonce, jsonBytes);
//
//			BasicAWSCredentials creds = new BasicAWSCredentials(FILEBASE_KEY, FILEBASE_SECRET);
//			AmazonS3 s3 = AmazonS3ClientBuilder.standard()
//					.withEndpointConfiguration(
//							new AwsClientBuilder.EndpointConfiguration(FILEBASE_ENDPOINT, "us-east-1"))
//					.withCredentials(new AWSStaticCredentialsProvider(creds)).withPathStyleAccessEnabled(true).build();
//
//			ObjectMetadata metadata = new ObjectMetadata();
//			metadata.setContentType("application/octet-stream");
//			metadata.setContentLength(encryptedJson.length);
//
//			String objectKey = "blood_" + donationId + ".json";
//
//			InputStream is = new ByteArrayInputStream(encryptedJson);
//			s3.putObject(new PutObjectRequest(FILEBASE_BUCKET, objectKey, is, metadata));
//
//			String cid = objectKey;
//
//			Web3j web3 = Web3j.build(new HttpService(GANACHE_URL));
//			Credentials wallet = Credentials.create(PRIVATE_KEY);
//			String senderAddress = wallet.getAddress();
//
//			BigInteger nonceEth = web3
//					.ethGetTransactionCount(senderAddress, org.web3j.protocol.core.DefaultBlockParameterName.LATEST)
//					.send().getTransactionCount();
//
//			BigInteger gasPrice = web3.ethGasPrice().send().getGasPrice();
//			BigInteger gasLimit = BigInteger.valueOf(300000);
//
//			String cidHex = Numeric.toHexString(cid.getBytes("UTF-8"));
//
//			RawTransaction tx = RawTransaction.createTransaction(nonceEth, gasPrice, gasLimit, senderAddress,
//					BigInteger.ZERO, cidHex);
//
//			byte[] signed = TransactionEncoder.signMessage(tx, wallet);
//			String txHash = web3.ethSendRawTransaction(Numeric.toHexString(signed)).send().getTransactionHash();
//
//			PreparedStatement psUpdate = con
//					.prepareStatement("UPDATE blood.donatedetails SET cid=?, txhash=?, sender_addr=? WHERE id=?");
//			psUpdate.setString(1, cid);
//			psUpdate.setString(2, txHash);
//			psUpdate.setString(3, senderAddress);
//			psUpdate.setInt(4, donationId);
//			psUpdate.executeUpdate();
//			psUpdate.close();
//
//			PreparedStatement ps4 = con
//					.prepareStatement("UPDATE blood.campdonate SET status='certificated' WHERE donormail=?");
//			ps4.setString(1, dmail);
//			ps4.executeUpdate();
//			ps4.close();
//
//			response.sendRedirect("addcertificate.jsp");
//
//		} catch (Exception e) {
//			e.printStackTrace();
//			response.sendRedirect("error.jsp?msg=Exception");
//		}
//	}
//}


package servlet;

import java.io.*;
import java.math.BigInteger;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.Date;

import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

import org.json.JSONObject;
import org.web3j.crypto.*;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.http.HttpService;
import org.web3j.utils.Numeric;

import com.amazonaws.auth.*;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.services.s3.*;
import com.amazonaws.services.s3.model.*;

import dbcon.Dbcon;

@WebServlet("/AddCertificate")
public class AddCertificate extends HttpServlet {

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String dname = request.getParameter("dname");
        String dmail = request.getParameter("dmail");
        String dnumber = request.getParameter("dnumber");
        String hname = request.getParameter("hname");
        String hmail = request.getParameter("hmail");
        String hnumber = request.getParameter("hnumber");
        String date = request.getParameter("date");

        final String FILEBASE_KEY = "54384B45F3E3515335CB";
        final String FILEBASE_SECRET = "ztyB6dXcFW8BS3bKLN5s2hsfaIogWmUP5y0WMBQX";
        final String FILEBASE_BUCKET = "blooddonation";
        final String FILEBASE_ENDPOINT = "https://s3.filebase.com";

        final String GANACHE_URL = "http://10.195.81.93:7545";
        final String PRIVATE_KEY = "0xd526d2b55b71aa2afae2af8012aa655fb812e6abc5a1c762d07c5301ff8ca5c0";

        try {

            Connection con = Dbcon.create();

            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO blood.certificate VALUES(id,?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS);

            ps.setString(1, dname);
            ps.setString(2, dmail);
            ps.setString(3, dnumber);
            ps.setString(4, hname);
            ps.setString(5, hmail);
            ps.setString(6, hnumber);
            ps.setString(7, date);

            ps.executeUpdate();

            ResultSet rs = ps.getGeneratedKeys();
            rs.next();
            int certificateId = rs.getInt(1);

            PreparedStatement donorPS = con.prepareStatement(
                    "SELECT * FROM donorlist WHERE donor_email=?");
            donorPS.setString(1, dmail);

            ResultSet donorRS = donorPS.executeQuery();
            donorRS.next();

            String bloodGroup = donorRS.getString(5);

            SimpleDateFormat dbFormat = new SimpleDateFormat("yyyy-MM-dd");
            SimpleDateFormat outFormat = new SimpleDateFormat("dd-MM-yyyy");

            Date parsedDate = dbFormat.parse(date);

            Calendar cal = Calendar.getInstance();
            cal.setTime(parsedDate);
            cal.add(Calendar.MONTH, 3);

            String afterDate = outFormat.format(cal.getTime());

            PreparedStatement ps3 = con.prepareStatement(
                    "INSERT INTO blood.donatedetails VALUES(id,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS);

            ps3.setString(1, "Donated In Camp");
            ps3.setString(2, hname);
            ps3.setString(3, bloodGroup);
            ps3.setString(4, "blood");
            ps3.setString(5, dmail);
            ps3.setString(6, dnumber);
            ps3.setString(7, outFormat.format(parsedDate));
            ps3.setString(8, afterDate);
            ps3.setString(9, "donated");
            ps3.setString(10, "");
            ps3.setString(11, "");
            ps3.setString(12, "");
            ps3.setString(13, "");
            ps3.setString(14, "");
            ps3.setString(15, "");

            ps3.executeUpdate();

            ResultSet rs3 = ps3.getGeneratedKeys();
            rs3.next();
            int donationId = rs3.getInt(1);

        

            JSONObject obj = new JSONObject();

            obj.put("certificate_id", certificateId);
            obj.put("donation_id", donationId);
            obj.put("donor_name", dname);
            obj.put("hospital", hname);
            obj.put("blood_group", bloodGroup);
            obj.put("date", outFormat.format(parsedDate));
            obj.put("next_donation", afterDate);

            byte[] jsonBytes = obj.toString().getBytes("UTF-8");

      

            Ascon ascon = new Ascon();

            byte[] asconKey = ascon.generateKey();
            byte[] nonce = ascon.generateNonce();

            byte[] encryptedJson = ascon.encrypt(asconKey, nonce, jsonBytes);

            String asconCipher = Base64.getEncoder().encodeToString(encryptedJson);

           

            RSA rsa = new RSA();

            String rsaEncryptedKey = rsa.encryptKey(asconKey);

       

            paillier.KeyPair kp = paillier.generateKeyPair(2048);

            paillier.PublicKey pub = kp.getPublicKey();
            paillier.PrivateKey prv = kp.getPrivateKey();

            BigInteger m = BigInteger.valueOf(donationId);

            BigInteger paillierCipher = paillier.encrypt(m, pub);

        
            BasicAWSCredentials creds =
                    new BasicAWSCredentials(FILEBASE_KEY, FILEBASE_SECRET);

            AmazonS3 s3 = AmazonS3ClientBuilder.standard()
                    .withEndpointConfiguration(
                            new AwsClientBuilder.EndpointConfiguration(FILEBASE_ENDPOINT, "us-east-1"))
                    .withCredentials(new AWSStaticCredentialsProvider(creds))
                    .withPathStyleAccessEnabled(true)
                    .build();

            String objectKey = "blood_" + donationId + ".enc";

            InputStream is = new ByteArrayInputStream(encryptedJson);

            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(encryptedJson.length);

            s3.putObject(new PutObjectRequest(FILEBASE_BUCKET, objectKey, is, metadata));

            String cid = objectKey;

          

            Web3j web3 = Web3j.build(new HttpService(GANACHE_URL));

            Credentials wallet = Credentials.create(PRIVATE_KEY);

            String senderAddress = wallet.getAddress();

            BigInteger nonceEth = web3.ethGetTransactionCount(
                    senderAddress,
                    org.web3j.protocol.core.DefaultBlockParameterName.LATEST)
                    .send().getTransactionCount();

            BigInteger gasPrice = web3.ethGasPrice().send().getGasPrice();
            BigInteger gasLimit = BigInteger.valueOf(300000);

            String cidHex = Numeric.toHexString(cid.getBytes());

            RawTransaction tx = RawTransaction.createTransaction(
                    nonceEth, gasPrice, gasLimit, senderAddress, BigInteger.ZERO, cidHex);

            byte[] signed = TransactionEncoder.signMessage(tx, wallet);

            String txHash = web3.ethSendRawTransaction(
                    Numeric.toHexString(signed)).send().getTransactionHash();

         

            PreparedStatement psUpdate = con.prepareStatement(
                    "UPDATE blood.donatedetails SET cid=?, txhash=?, sender_addr=?, ascon_cipher=?, rsa_encrypted_key=?, paillier_cipher=? WHERE id=?");

            psUpdate.setString(1, cid);
            psUpdate.setString(2, txHash);
            psUpdate.setString(3, senderAddress);
            psUpdate.setString(4, asconCipher);
            psUpdate.setString(5, rsaEncryptedKey);
            psUpdate.setString(6, paillierCipher.toString());
            psUpdate.setInt(7, donationId);

            psUpdate.executeUpdate();

            response.sendRedirect("addcertificate.jsp");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}