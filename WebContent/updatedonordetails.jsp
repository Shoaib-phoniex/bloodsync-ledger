<%-- <%@ page language="java" contentType="text/html; charset=ISO-8859-1"
    pageEncoding="ISO-8859-1"%>

<%@ page import="java.sql.*" %>
<%@ page import="java.io.*" %>
<%@ page import="org.json.JSONObject" %>
<%@ page import="java.math.BigInteger" %>



<%@ page import="com.amazonaws.auth.AWSStaticCredentialsProvider" %>
<%@ page import="com.amazonaws.auth.BasicAWSCredentials" %>
<%@ page import="com.amazonaws.client.builder.AwsClientBuilder" %>
<%@ page import="com.amazonaws.services.s3.AmazonS3" %>
<%@ page import="com.amazonaws.services.s3.AmazonS3ClientBuilder" %>
<%@ page import="com.amazonaws.services.s3.model.ObjectMetadata" %>
<%@ page import="com.amazonaws.services.s3.model.PutObjectRequest" %>


<%@ page import="org.web3j.protocol.Web3j" %>
<%@ page import="org.web3j.protocol.http.HttpService" %>
<%@ page import="org.web3j.crypto.Credentials" %>
<%@ page import="org.web3j.crypto.RawTransaction" %>
<%@ page import="org.web3j.crypto.TransactionEncoder" %>
<%@ page import="org.web3j.protocol.core.methods.response.EthSendTransaction" %>
<%@ page import="org.web3j.protocol.core.DefaultBlockParameterName" %>
<%@ page import="org.web3j.utils.Numeric" %>

<%@ page import="dbcon.Dbcon" %>

<%
   
    final String FILEBASE_KEY = "54384B45F3E3515335CB";
    final String FILEBASE_SECRET = "ztyB6dXcFW8BS3bKLN5s2hsfaIogWmUP5y0WMBQX";
    final String FILEBASE_S3_ENDPOINT = "https://s3.filebase.com";
    final String FILEBASE_BUCKET = "blooddonation";

    final String GANACHE_URL = "http://10.28.6.93:7545";
    final String PRIVATE_KEY = "0x649bd136a82cc91cc2edd0d247a5eaa3ba7f1f6beea6ab5c934ce52f21c63b48";


    String pname = request.getParameter("pname");
    String hname = request.getParameter("hname");
    String bg = request.getParameter("bg");
    String bp = request.getParameter("bp");
    String email = request.getParameter("email");
    String number = request.getParameter("number");
    String bdate = request.getParameter("bdate");
    String adate = request.getParameter("adate");
    String status = request.getParameter("status");

    Connection con = null;
    PreparedStatement ps = null;
    ResultSet rs = null;

    int insertedId = -1;

    try {

  
        con = Dbcon.create();
        ps = con.prepareStatement(
            "INSERT INTO blood.donatedetails VALUES(id,?,?,?,?,?,?,?,?,?,?,?,?)",
            Statement.RETURN_GENERATED_KEYS);

        ps.setString(1, pname);
        ps.setString(2, hname);
        ps.setString(3, bg);
        ps.setString(4, bp);
        ps.setString(5, email);
        ps.setString(6, number);
        ps.setString(7, bdate);
        ps.setString(8, adate);
        ps.setString(9, status);
        ps.setString(10, ""); 
        ps.setString(11, ""); 
        ps.setString(12, ""); 
      

        ps.executeUpdate();

        rs = ps.getGeneratedKeys();
        if (rs.next()) {
            insertedId = rs.getInt(1);
        }

        rs.close();
        ps.close();

        if (insertedId == -1) {
            response.sendRedirect("error.jsp?msg=InsertFailed");
            return;
        }



        JSONObject obj = new JSONObject();
        obj.put("id", insertedId);
        obj.put("patient_name", pname);
        obj.put("hospital_name", hname);
        obj.put("blood_group", bg);
        obj.put("type", bp);
        obj.put("email", email);
        obj.put("phone", number);
        obj.put("before_date", bdate);
        obj.put("after_date", adate);
        obj.put("status", status);

        String jsonString = obj.toString();


     
        BasicAWSCredentials awsCreds = new BasicAWSCredentials(FILEBASE_KEY, FILEBASE_SECRET);
        AwsClientBuilder.EndpointConfiguration endpoint =
            new AwsClientBuilder.EndpointConfiguration(FILEBASE_S3_ENDPOINT, "us-east-1");

        AmazonS3 s3 = AmazonS3ClientBuilder.standard()
                    .withEndpointConfiguration(endpoint)
                    .withCredentials(new AWSStaticCredentialsProvider(awsCreds))
                    .withPathStyleAccessEnabled(true)
                    .build();

        String objectKey = "blood_" + insertedId + ".json";
        byte[] jsonBytes = jsonString.getBytes("UTF-8");
        InputStream inputStream = new ByteArrayInputStream(jsonBytes);

        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentType("application/json");
        metadata.setContentLength(jsonBytes.length);

        s3.putObject(new PutObjectRequest(FILEBASE_BUCKET, objectKey, inputStream, metadata));

 
        String cid = null;
        try {
            ObjectMetadata meta = s3.getObjectMetadata(FILEBASE_BUCKET, objectKey);
            cid = meta.getUserMetaDataOf("ipfs-hash");
            if (cid == null) cid = meta.getUserMetaDataOf("cid");
            if (cid == null) cid = objectKey;
        } catch(Exception e) {
            cid = objectKey;
        }


       
        Web3j web3 = Web3j.build(new HttpService(GANACHE_URL));
        Credentials creds = Credentials.create(PRIVATE_KEY);
        String senderAddress = creds.getAddress();

        BigInteger nonce = web3.ethGetTransactionCount(senderAddress, DefaultBlockParameterName.PENDING)
                          .send().getTransactionCount();

        BigInteger gasPrice = web3.ethGasPrice().send().getGasPrice();
        BigInteger gasLimit = BigInteger.valueOf(300_000);

        byte[] cidBytes = cid.getBytes("UTF-8");
        String cidHex = Numeric.toHexString(cidBytes);

        RawTransaction rawTx = RawTransaction.createTransaction(
            nonce, gasPrice, gasLimit, senderAddress, BigInteger.ZERO, cidHex);

        byte[] signedMsg = TransactionEncoder.signMessage(rawTx, creds);
        String hexVal = Numeric.toHexString(signedMsg);

        EthSendTransaction txResponse = web3.ethSendRawTransaction(hexVal).send();

        String txHash = txResponse.getTransactionHash();


       
        ps = con.prepareStatement("UPDATE blood.donatedetails SET cid=?, txhash=?, sender_addr=? WHERE id=?");
        ps.setString(1, cid);
        ps.setString(2, txHash);
        ps.setString(3, senderAddress);
        ps.setInt(4, insertedId);
        ps.executeUpdate();
        ps.close();


    
        Statement st = con.createStatement();
        st.executeUpdate("UPDATE blood.patient SET status='" + status + "', email='" + email + "' WHERE status='allocate' ");
        st.executeUpdate("UPDATE blood.donorlist SET status='" + status + "' WHERE donor_email='" + email + "' ");

        response.sendRedirect("donorhome.jsp");

    } catch (Exception e) {
        e.printStackTrace();
        response.sendRedirect("error.jsp?msg=Exception");
    }
%>

 --%>
 
 
 <%@ page language="java" contentType="text/html; charset=ISO-8859-1"
pageEncoding="ISO-8859-1"%>

<%@ page import="java.sql.*" %>
<%@ page import="java.io.*" %>
<%@ page import="org.json.JSONObject" %>
<%@ page import="java.math.BigInteger" %>
<%@ page import="java.util.Base64" %>

<%@ page import="com.amazonaws.auth.*" %>
<%@ page import="com.amazonaws.client.builder.AwsClientBuilder" %>
<%@ page import="com.amazonaws.services.s3.*" %>
<%@ page import="com.amazonaws.services.s3.model.*" %>

<%@ page import="org.web3j.protocol.Web3j" %>
<%@ page import="org.web3j.protocol.http.HttpService" %>
<%@ page import="org.web3j.crypto.*" %>
<%@ page import="org.web3j.protocol.core.methods.response.*" %>
<%@ page import="org.web3j.protocol.core.DefaultBlockParameterName" %>
<%@ page import="org.web3j.utils.Numeric" %>

<%@ page import="dbcon.Dbcon" %>
<%@ page import="servlet.Ascon" %>
<%@ page import="servlet.paillier" %>

<%
final String FILEBASE_KEY = "54384B45F3E3515335CB";
final String FILEBASE_SECRET = "ztyB6dXcFW8BS3bKLN5s2hsfaIogWmUP5y0WMBQX";
final String FILEBASE_S3_ENDPOINT = "https://s3.filebase.com";
final String FILEBASE_BUCKET = "blooddonation";

final String GANACHE_URL = "http://10.195.81.93:7545";
final String PRIVATE_KEY = "0xd526d2b55b71aa2afae2af8012aa655fb812e6abc5a1c762d07c5301ff8ca5c0";


String pname=request.getParameter("pname");
String hname=request.getParameter("hname");
String bg=request.getParameter("bg");
String bp=request.getParameter("bp");
String email=request.getParameter("email");
String number=request.getParameter("number");
String bdate=request.getParameter("bdate");
String adate=request.getParameter("adate");
String status=request.getParameter("status");

Connection con=null;
PreparedStatement ps=null;
ResultSet rs=null;

int insertedId=-1;

try{

con=Dbcon.create();

ps=con.prepareStatement(
"INSERT INTO blood.donatedetails VALUES(id,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
Statement.RETURN_GENERATED_KEYS);

ps.setString(1,pname);
ps.setString(2,hname);
ps.setString(3,bg);
ps.setString(4,bp);
ps.setString(5,email);
ps.setString(6,number);
ps.setString(7,bdate);
ps.setString(8,adate);
ps.setString(9,status);
ps.setString(10,"");
ps.setString(11,"");
ps.setString(12,"");
ps.setString(13,"");
ps.setString(14,"");
ps.setString(15,"");

ps.executeUpdate();

rs=ps.getGeneratedKeys();

if(rs.next()){
insertedId=rs.getInt(1);
}

if(insertedId==-1){
response.sendRedirect("error.jsp");
return;
}



JSONObject obj=new JSONObject();

obj.put("id",insertedId);
obj.put("patient_name",pname);
obj.put("hospital_name",hname);
obj.put("blood_group",bg);
obj.put("type",bp);
obj.put("email",email);
obj.put("phone",number);
obj.put("before_date",bdate);
obj.put("after_date",adate);
obj.put("status",status);

byte[] jsonBytes=obj.toString().getBytes("UTF-8");



Ascon ascon=new Ascon();

byte[] key=ascon.generateKey();
byte[] asconNonce=ascon.generateNonce();

byte[] encryptedJson=ascon.encrypt(key,asconNonce,jsonBytes);

String asconCipher=Base64.getEncoder().encodeToString(encryptedJson);



java.security.KeyPairGenerator kpg=
java.security.KeyPairGenerator.getInstance("RSA");

kpg.initialize(2048);

java.security.KeyPair kp=kpg.generateKeyPair();

javax.crypto.Cipher cipher=
javax.crypto.Cipher.getInstance("RSA");

cipher.init(javax.crypto.Cipher.ENCRYPT_MODE,kp.getPublic());

byte[] rsaEncrypted=cipher.doFinal(key);

String rsaKey=Base64.getEncoder().encodeToString(rsaEncrypted);



paillier.KeyPair pk=paillier.generateKeyPair(2048);

paillier.PublicKey pub=pk.getPublicKey();

BigInteger m=BigInteger.valueOf(insertedId);

BigInteger paillierCipher=paillier.encrypt(m,pub);

/* FILEBASE STORAGE */

BasicAWSCredentials creds=
new BasicAWSCredentials(FILEBASE_KEY,FILEBASE_SECRET);

AmazonS3 s3=AmazonS3ClientBuilder.standard()
.withEndpointConfiguration(
new AwsClientBuilder.EndpointConfiguration(FILEBASE_S3_ENDPOINT,"us-east-1"))
.withCredentials(new AWSStaticCredentialsProvider(creds))
.withPathStyleAccessEnabled(true)
.build();

String objectKey="blood_"+insertedId+".enc";

InputStream is=new ByteArrayInputStream(encryptedJson);

ObjectMetadata metadata=new ObjectMetadata();
metadata.setContentLength(encryptedJson.length);

s3.putObject(new PutObjectRequest(FILEBASE_BUCKET,objectKey,is,metadata));

String cid=objectKey;



Web3j web3=Web3j.build(new HttpService(GANACHE_URL));

Credentials wallet=Credentials.create(PRIVATE_KEY);

String senderAddress=wallet.getAddress();

BigInteger txNonce=web3.ethGetTransactionCount(
senderAddress,
DefaultBlockParameterName.PENDING)
.send().getTransactionCount();

BigInteger gasPrice=web3.ethGasPrice().send().getGasPrice();

BigInteger gasLimit=BigInteger.valueOf(300000);

String cidHex=Numeric.toHexString(cid.getBytes());

RawTransaction rawTx=RawTransaction.createTransaction(
txNonce,
gasPrice,
gasLimit,
senderAddress,
BigInteger.ZERO,
cidHex);

byte[] signed=TransactionEncoder.signMessage(rawTx,wallet);

EthSendTransaction txResponse=
web3.ethSendRawTransaction(Numeric.toHexString(signed)).send();

String txHash=txResponse.getTransactionHash();



ps=con.prepareStatement(
"UPDATE blood.donatedetails SET cid=?,txhash=?,sender_addr=?,ascon_cipher=?,rsa_key=?,paillier_cipher=? WHERE id=?");

ps.setString(1,cid);
ps.setString(2,txHash);
ps.setString(3,senderAddress);
ps.setString(4,asconCipher);
ps.setString(5,rsaKey);
ps.setString(6,paillierCipher.toString());
ps.setInt(7,insertedId);

ps.executeUpdate();



Statement st=con.createStatement();

st.executeUpdate("UPDATE blood.patient SET status='"+status+"' WHERE status='allocate'");

st.executeUpdate("UPDATE blood.donorlist SET status='"+status+"' WHERE donor_email='"+email+"'");

response.sendRedirect("donorhome.jsp");

}
catch(Exception e){

e.printStackTrace();

response.sendRedirect("error.jsp");

}
%>
 