package tool;

import com.google.gson.Gson;
import com.rabbitmq.client.*;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import dal.DBCPDataSource;
import dal.PurchaseDao;
import model.PurchaseRecord;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.Collections;

public class DBConsumer {
    private static final String EXCHANGE_NAME = "logs";
    private static final Gson gson = new Gson();
    private static DataSource pool = DBCPDataSource.createPool();

    public static void main(String[] args) throws Exception {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost("localhost");
        Connection connection = factory.newConnection();
        Channel channel = connection.createChannel();

        channel.exchangeDeclare(EXCHANGE_NAME, "fanout");
        String queueName = "PurchaseInDataBase";
        channel.queueDeclare(queueName, true, false, true, null);
        channel.queueBind(queueName, EXCHANGE_NAME, "");

        System.out.println(" [*] waiting for messages. To exit press CTRL+C");

        DeliverCallback deliverCallBack = (consumerTag, delivery) -> {
            String message = new String(delivery.getBody(), "UTF-8");
            PurchaseRecord pr = gson.fromJson(message, PurchaseRecord.class);

            PurchaseDao purchaseDao = new PurchaseDao(pool);
            boolean isSuccess = purchaseDao.insertIntoPurchases(pr.getUuid(),
                    pr.getStoreID(), pr.getCustomerID(), pr.getDate(), pr.getCreateTime().toString(),
                    pr.getPurchaseBody().toString());
            purchaseDao.closeConnection();
        };
        channel.basicConsume(queueName, true, deliverCallBack, consumerTag->{});
    }
}
