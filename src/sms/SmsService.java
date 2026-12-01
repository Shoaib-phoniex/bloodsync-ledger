package sms;
 

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;

public class SmsService {

    public static final String ACCOUNT_SID = "**********************";
    public static final String AUTH_TOKEN = "***********************";
    public static final String FROM_NUMBER = "+********";

    public static void sendSMS(String toPhone) {

        Twilio.init(ACCOUNT_SID, AUTH_TOKEN);

        Message.creator(
                new PhoneNumber(toPhone),
                new PhoneNumber(FROM_NUMBER),
                "Urgent blood required, please check the application"
        ).create();

        System.out.println("SMS Sent Successfully!");
    }
}
