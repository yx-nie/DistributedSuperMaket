package com.server;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.model.PurchaseRecord;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.MessageProperties;
import io.swagger.client.model.Purchase;
import io.swagger.client.model.PurchaseItem;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import utils.ChannelPool;
import utils.RabbitMQClient;

import javax.sql.DataSource;
import java.io.BufferedReader;
import java.io.IOException;
import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;



@WebServlet(name = "PurchaseServlet")
public class PurchaseServlet extends HttpServlet {
    private static final ChannelPool channelPool = new ChannelPool();
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private static final Integer PURCHASE_URL_LENGTH = 6;
    private static final Integer ITEMS_URL_LENGTH = 3;


    public enum HttpMethod {
        POST,
        GET,
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        processHttpGet(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        processHttpPost(req, resp);
    }

    private void processHttpGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        res.setContentType("text/plain");
        System.out.println("test Get");
        String urlPath = req.getPathInfo();
        if(urlPath == null || urlPath.isEmpty()) {
            System.out.println("url: " + urlPath);
            res.setStatus(HttpServletResponse.SC_NOT_FOUND);
            res.getWriter().write("Missing parameters");
            return;
        }

        String[] url = urlPath.split("/");
        if (!isUrlValid(url, HttpMethod.GET)) {
            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            res.getWriter().write("incorrect url format\n");
            return;
        }
        String message = "";
        try (RabbitMQClient client = new RabbitMQClient()) {
            message = client.call(urlPath);
        } catch (Exception e) {
            e.printStackTrace();
        }
        res.setStatus(HttpServletResponse.SC_OK);
        JsonObject jsonObject = new JsonObject();
        writeJsonObject(res, message, jsonObject);

    }



    private void processHttpPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        System.out.println("test");
        res.setContentType("text/plain");
        String urlPath = req.getPathInfo();
        System.out.println("test " + urlPath);
        if(urlPath == null || urlPath.isEmpty()) {
            System.out.println("url: " + urlPath);
            res.setStatus(HttpServletResponse.SC_NOT_FOUND);
            res.getWriter().write("Missing parameters");
            return;
        }

        String[] url = urlPath.split("/");
        if (!isUrlValid(url, HttpMethod.POST)) {
            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            res.getWriter().write("incorrect url format\n");
            return;
        }
        boolean hasConent;
        StringBuilder sb = new StringBuilder();
        String line;
        try {
            BufferedReader reader = req.getReader();
            while((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();
            hasConent = true;
        } catch (Exception e) {
            hasConent = false;
            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            res.getWriter().write("not purchase body");
            return;
        }


        if (hasConent) {
            System.out.println("test ######");
            String storeId = url[1];
            System.out.println("test " + storeId);
            String customerId = url[3];
            System.out.println("test " + customerId);
            String date = url[5];
            System.out.println("test " + date);
            long curTime = System.currentTimeMillis();
            Timestamp time = new Timestamp(curTime);

            Purchase purchaseBody = gson.fromJson(sb.toString(), Purchase.class);
            PurchaseRecord purchaseRecord = new PurchaseRecord(UUID.randomUUID().toString(),
                    Integer.valueOf(storeId), Integer.valueOf(customerId), date, time,
                    purchaseBody);

            boolean isSuccess = produce(purchaseRecord);
            String resBody = "Response Msg -> Customer: " + customerId
                    + ", successfully Purchased at Store:" + storeId
                    + " @ " + date
                    + "inserted at" + time.toString()
                    + "Success? >> " + isSuccess;
            res.setStatus(HttpServletResponse.SC_CREATED);

        }

    }

    private void writeJsonObject(HttpServletResponse res, String body, JsonObject jsonObject) throws IOException {
        try {
            jsonObject.addProperty("message", body);
            res.setContentType("application/json");
            res.getWriter().println(jsonObject.toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

//    private PurchaseItem readPurchaseItems(HttpServletRequest request) throws IOException {
//        BufferedReader reader = request.getReader();
//        String content = readIntoString(reader);
//        JsonObject jsonObject = new JsonObject().getAsJsonObject(content);
//        Gson gson = new Gson();
//        return gson.fromJson(jsonObject, PurchaseItem.class);
//    }

//    private String readIntoString(BufferedReader reader) throws IOException {
//        StringBuilder sb = new StringBuilder();
//        String line;
//        while((line = reader.readLine()) != null) {
//            sb.append(line);
//        }
//
//        return sb.toString();
//    }

    public boolean isUrlValid(String[] url, HttpMethod method) {
        if (method == HttpMethod.POST) {
            if(url.length != PURCHASE_URL_LENGTH) {
                return false;
            }
            if (!url[2].equals("customer") || !url[4].equals("date")) {
                return false;
            }

            String storeId = url[1];
            String customerId = url[3];
            String date = url[5];
            if(!isValidNumber(storeId) || !isValidNumber(customerId)) {
                return false;
            }
            if (!isValidDate(date)) {
                return false;
            }
        } else if (method == HttpMethod.GET) {
            if (url.length != ITEMS_URL_LENGTH) {
                return false;
            }
            String query = url[1];
            String ids = url[2];
            if (!query.equals("top10") && !query.equals("store")) {
                return false;
            }
            if (!isValidNumber(ids)) {
                return false;
            }
        }
        return true;
    }

    private boolean isUrlValid(String[] urlParts) {
        if(!urlParts[2].equals("customer")
                || !urlParts[4].equals("date")) {
            return false;
        }

        String storeId = urlParts[1];
        String customerId = urlParts[3];
        String date = urlParts[5];
        if(!isValidNumber(storeId) || !isValidNumber(customerId)) {
            return false;
        }
        if (!isValidDate(date)) {

            return false;
        }
        return true;

    }

    private boolean isValidDate(String date) {
         if (date == null || date.isEmpty()) {
             return false;
         }

         try {
             SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
             Date cur = sdf.parse(date);
             if(!date.equals(sdf.format(cur))) {
                 return false;
             }
         } catch (ParseException e) {
             e.printStackTrace();
             return false;
         }

         return true;
    }

    private boolean isValidNumber(String ids) {
        if (ids == null || ids.isEmpty()) {
            return false;
        }
        try {
            int digits = Integer.parseInt(ids);
        } catch (NumberFormatException e) {
            e.printStackTrace();
            return false;
        }

        return true;
    }

    private Purchase getPurChaseBody (HttpServletRequest req) {
        return null;
    }

    private boolean produce(PurchaseRecord purchaseRecord) {
        final String EXCHANGE_NAME = "logs";
        System.out.println("test produce```````");
        try {
            String purchaseInJson = gson.toJson(purchaseRecord);
            Channel channel = channelPool.getChannel();
            channel.exchangeDeclare(EXCHANGE_NAME, "fanout");
            channel.basicPublish(EXCHANGE_NAME, "", MessageProperties.PERSISTENT_TEXT_PLAIN,
                    purchaseInJson.getBytes("UTF-8"));
            channelPool.returnChannel(channel);
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
        return true;
    }
}
