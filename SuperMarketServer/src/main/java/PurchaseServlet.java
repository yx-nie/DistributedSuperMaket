
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import io.swagger.client.model.PurchaseItem;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

@WebServlet(name = "PurchaseServlet")
public class PurchaseServlet extends HttpServlet {
    public enum HttpMethod {
        POST,
        GET,
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        super.doGet(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        super.doPost(req, resp);
    }

    private void processHttpMethod(HttpServletRequest req, HttpServletResponse res, HttpMethod method) throws IOException {
        res.setContentType("text/plain");
        String urlPath = req.getPathInfo();
        if(urlPath == null || urlPath.isEmpty()) {
            res.setStatus(HttpServletResponse.SC_NOT_FOUND);
            res.getWriter().write("Missing parameters");
            return;
        }

        String[] url = urlPath.split("/");
        try {
            readPurchaseItems(req);
        } catch (Exception e){
            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        }

        if(!isUrlValid(url)) {
            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        } else {
            if(method == HttpMethod.GET) {
                res.setStatus(HttpServletResponse.SC_OK);
            }
            if(method == HttpMethod.POST) {
                res.setStatus(HttpServletResponse.SC_CREATED);
            }
        }

        String storeId = url[1];
        String customerId = url[3];
        String date = url[5];
        String resBody = "Response Msg -> Customer:" + customerId
                + " , successfully Purchased at Store: " + storeId
                + " at " + date;
        JsonObject jsonObject = new JsonObject();
        writeJsonObject(res, resBody, jsonObject);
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

    private PurchaseItem readPurchaseItems(HttpServletRequest request) throws IOException {
        BufferedReader reader = request.getReader();
        String content = readIntoString(reader);
        JsonObject jsonObject = new JsonObject().getAsJsonObject(content);
        Gson gson = new Gson();
        return gson.fromJson(jsonObject, PurchaseItem.class);
    }

    private String readIntoString(BufferedReader reader) throws IOException {
        StringBuilder sb = new StringBuilder();
        String line;
        while((line = reader.readLine()) != null) {
            sb.append(line);
        }

        return sb.toString();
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
}
