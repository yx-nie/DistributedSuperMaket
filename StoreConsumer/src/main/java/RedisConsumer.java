import com.google.gson.Gson;
import com.rabbitmq.client.*;
import io.swagger.client.model.PurchaseItem;
import org.checkerframework.checker.units.qual.C;
import redis.clients.jedis.Jedis;

public class RedisConsumer {
    private static final String EXCHANGE_NAME = "logs";
    private static final Gson gson = new Gson();

    public static void main(String[] args) throws Exception {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost("localhost");
        Connection connection = factory.newConnection();
        Channel channel = connection.createChannel();

        channel.exchangeDeclare(EXCHANGE_NAME, "fanout");
        String queueName = "StoreCache";
        channel.queueDeclare(queueName, true, false, true, null);
        channel.queueBind(queueName, EXCHANGE_NAME, "");

        System.out.println(" [*] waiting for messages. To exit, press CTRL + C");

        DeliverCallback deliverCallback = (consumerTag, delivery) -> {
            String message = new String(delivery.getBody(), "UTF-8");
            PurchaseRecord pr = gson.fromJson(message, PurchaseRecord.class);
            Jedis jedis = new Jedis("localhost");
            addPurchaseRecordToCache(jedis, pr);
        };

        channel.basicConsume(queueName, true, deliverCallback, consumerTag-> {});
    }


    private static void addPurchaseRecordToCache(Jedis jedis, PurchaseRecord pr) {
        String storeID = "store: " + String.valueOf(pr.getStoreID());
        for(PurchaseItem item: pr.getPurchaseBody().getItems()) {
            String itemID = "item: " + item.getItemID();
            Double cnt = (double) item.getQuantity();
            addOneItemToCache(jedis, itemID, itemID, cnt);
            addOneItemToCache(jedis, storeID, itemID, cnt);
        }
    }

    private static void addOneItemToCache(Jedis jedis, String key, String scoreMember, Double score) {
        if(jedis.zscore(key, scoreMember) == null) {
            jedis.zadd(key, score, scoreMember);
        } else {
            jedis.zincrby(key, score, scoreMember);
        }
    }
}
