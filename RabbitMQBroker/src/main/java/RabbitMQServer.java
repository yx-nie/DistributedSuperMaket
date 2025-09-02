import com.google.gson.Gson;
import com.rabbitmq.client.*;
import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import io.swagger.client.model.TopItems;
import io.swagger.client.model.TopItemsStores;
import io.swagger.client.model.TopStores;
import io.swagger.client.model.TopStoresStores;
import io.swagger.models.auth.In;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.Tuple;

import java.util.Set;

public class RabbitMQServer {
    private static final String RPC_QUEUE_NAME = "rpc_queue";
    private static Gson gson = new Gson();
    private static final Integer ITEM_START_INDEX = 5;
    private static final Integer STORE_START_INDEX = 6;
    private static final Integer API_START_INDEX = 7;

    public static void main(String[] args) throws Exception {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost("localhost");

        try(Connection connection = factory.newConnection();
            Channel channel = connection.createChannel();) {
            channel.queueDeclare(RPC_QUEUE_NAME, false, false, false, null);
            channel.queuePurge(RPC_QUEUE_NAME);

            channel.basicQos(1);
            System.out.println("[x] Awaiting RPC requests");

            Object monitor = new Object();
            DeliverCallback deliverCallBack = (consumerTag, delivery) -> {
                AMQP.BasicProperties replyProps = new AMQP.BasicProperties.Builder()
                        .correlationId(delivery.getProperties().getCorrelationId())
                        .build();
                String response = "";
                try {
                    String message = new String(delivery.getBody(), "UTF-8");
                    System.out.println(" [.] msg(" + message + " )");
                    Jedis jedis = new Jedis("localhost");
                    if(message.contains("/top10/")) {
                        String itemID = "item: " + message.substring(API_START_INDEX);
                        TopStores topStores = getTop10Stores(jedis, itemID);
                        response += gson.toJson(topStores) + "\n";
                    } else if (message.contains("/store/")) {
                        String storeID = "store: " + message.substring(API_START_INDEX);
                        TopItems topItems = getTop10Items(jedis, storeID);
                        response += gson.toJson(topItems) + "\n";
                    }
                } catch (RuntimeException e) {
                    System.out.println(" [.] " + e.toString());
                } finally {
                    channel.basicPublish("", delivery.getProperties().getReplyTo(), replyProps, response.getBytes("UTF-8"));
                    channel.basicAck(delivery.getEnvelope().getDeliveryTag(), false);
                    synchronized (monitor) {
                        monitor.notify();
                    }
                }
            };

            channel.basicConsume(RPC_QUEUE_NAME, false, deliverCallBack, (consumerTag -> {}));
            while(true) {
                synchronized (monitor) {
                    try {
                        monitor.wait();
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }


        }
    }

    private static TopStores getTop10Stores(Jedis jedis, String itemID) {
        TopStores topStores = new TopStores();
        Set<Tuple> elements = jedis.zrevrangeWithScores(itemID, 0, 9);
        for(Tuple tuple: elements) {
            String storeID = tuple.getElement().substring(STORE_START_INDEX);
            Integer qty = (int) tuple.getScore();
            TopStoresStores oneStore = new TopStoresStores();
            oneStore.setStoreID(Integer.parseInt(storeID));
            oneStore.setNumberOfItems(qty);
            topStores.addStoresItem(oneStore);
        }
        return topStores;
    }

    private static TopItems getTop10Items(Jedis jedis, String storeID) {
        TopItems topItems = new TopItems();
        Set<Tuple> elements = jedis.zrevrangeWithScores(storeID, 0, 9);
        for(Tuple tuple: elements){
            String itemID = tuple.getElement().substring(ITEM_START_INDEX);
            Integer qty = (int)tuple.getScore();
            TopItemsStores oneItem = new TopItemsStores();
            oneItem.setItemID(Integer.parseInt(itemID));
            oneItem.setNumberOfItems(qty);
            topItems.addStoresItem(oneItem);
        }
        return topItems;
    }

}
