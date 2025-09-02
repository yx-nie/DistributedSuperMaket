package part2;

import io.swagger.client.ApiClient;
import io.swagger.client.ApiException;
import io.swagger.client.ApiResponse;
import io.swagger.client.api.PurchaseApi;
import io.swagger.client.model.Purchase;
import io.swagger.client.model.PurchaseItem;
import lombok.extern.java.Log;
import model.HttpMethod;
import model.LogStderr;
import model.Record;
import org.checkerframework.checker.units.qual.A;
import org.threeten.bp.LocalDate;


import java.util.Random;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;



public class SingleThread implements Runnable{
    private static final Integer HTTP_OK = 200;
    private static final Integer HTTP_Created = 201;
    private static final Integer PHASE_TWO_HOURS = 3;
    private static final Integer PHASE_THREE_HOURS = 5;
    private Integer totalPurchaseCall;
    private Integer storeID;
    private String IPAddress;
    private Integer numberOfCustomerPerStore;
    private Integer maxItemId;
    private Integer numPurchase;
    private Integer numItemsPerPurchase;
    private String date;
    AtomicInteger successPurchaseCnt;
    AtomicInteger failPurchaseCnt;
    CountDownLatch phaseTwo;
    CountDownLatch phaseThree;
    private Random rand = new Random();
    private static Integer storeSuccessPurchase = 0;
    private static Integer storeFailPurchase = 0;
    BlockingQueue<Record> queue;
    private static Integer TIME_OUT = 45000;

    public SingleThread(Integer storeID, String IPAddress, Integer numberOfCustomerPerStore, Integer maxItemId, Integer numPurchase, Integer numItemsPerPurchase, String date, AtomicInteger successPurchaseCnt, AtomicInteger failPurchaseCnt, CountDownLatch phaseTwo, CountDownLatch phaseThree, BlockingQueue<Record> queue) {
        this.totalPurchaseCall = Client2.RUNNING_HOURS * numPurchase;
        this.storeID = storeID;
        this.IPAddress = IPAddress;
        this.numberOfCustomerPerStore = numberOfCustomerPerStore;
        this.maxItemId = maxItemId;
        this.numPurchase = numPurchase;
        this.numItemsPerPurchase = numItemsPerPurchase;
        this.date = date;
        this.successPurchaseCnt = successPurchaseCnt;
        this.failPurchaseCnt = failPurchaseCnt;
        this.phaseTwo = phaseTwo;
        this.phaseThree = phaseThree;
        this.queue = queue;
    }

    @Override
    public void run() {
        Integer storeSuccessPurchase = 0;
        String url = "http://" + this.IPAddress + ":8080/SuperMarketServer_1_0_SNAPSHOT_war";
//        PurchaseApi apiInstance = new PurchaseApi();
        ApiClient client = new ApiClient();
        client.setBasePath(url).setConnectTimeout(TIME_OUT);
        client.setReadTimeout(TIME_OUT);
        PurchaseApi apiInstance = new PurchaseApi(client);


        Integer storeID = this.storeID;
        String date = this.date;

        for(int i=0; i<totalPurchaseCall; i++) {

            Integer custID = this.rand.ints(this.storeID*1000,
                        this.storeID*1000 + numberOfCustomerPerStore).findFirst().getAsInt();
            Purchase body = createPurchaseCall();
            boolean isSuccess = sendRequest(apiInstance, body, storeID, custID, date);
            int retry = 3;
            while(!isSuccess) {
                if(retry <= 0) {
                    break;
                }
                retry--;
                isSuccess = sendRequest(apiInstance, body, storeID, custID, date);
            }
        }
        this.successPurchaseCnt.addAndGet(this.storeSuccessPurchase);
        this.failPurchaseCnt.addAndGet(this.storeFailPurchase);

    }

    private boolean sendRequest(PurchaseApi apiInstance, Purchase body, Integer storeID, Integer custID, String date) {
        try {
            long startTime = System.currentTimeMillis();
            ApiResponse res = apiInstance.createPurchaseWithHttpInfo(body, storeID, custID, LocalDate.parse(date));
            long endTime = System.currentTimeMillis();
            int resCode = res.getStatusCode();

            if( res.getStatusCode() == HTTP_Created || res.getStatusCode() == HTTP_OK) {
                this.storeSuccessPurchase++;
                successPurchaseCnt.getAndIncrement();
                if(storeSuccessPurchase == numPurchase * PHASE_TWO_HOURS) {
                    System.out.println("Phase 2 start at: " + successPurchaseCnt.get());
                    phaseTwo.countDown();
                }

                if(storeSuccessPurchase == numPurchase * PHASE_THREE_HOURS) {
                    System.out.println("Phase 3 start at: " + successPurchaseCnt.get());
                    phaseThree.countDown();
                }
                Record record = new Record(startTime, endTime, HttpMethod.POST, resCode);
                queue.put(record);
                return true;
            }else {
                this.storeFailPurchase++;
                return false;
            }
        } catch (InterruptedException e) {
            this.storeFailPurchase++;
            e.printStackTrace();
            return false;
        } catch (ApiException exception) {
            this.storeFailPurchase++;
            LogStderr.setErrToFile();
            System.err.println(">>> Begin of current error log");
            System.err.println(">>> Exception when calling PurchaseApi");
            System.err.println("HTTP error code: " + exception.getCode());
            System.err.println("HTTP Error Header: " + exception.getResponseHeaders());
            System.err.println("HTTP Error Body: " + exception.getResponseBody());
            System.err.println(">>> End of current error log");
            LogStderr.endErrorLogToFile();
            exception.printStackTrace();
            return false;
        }
    }

    private Purchase createPurchaseCall() {
        Purchase purchase = new Purchase();
        for(int i=0; i<numItemsPerPurchase; i++) {
            int itemID = rand.ints(0, maxItemId).findFirst().getAsInt();
            int qty = 1;
            PurchaseItem item = new PurchaseItem();
            item.setItemID(itemID);
            item.setQuantity(qty);
            purchase.addItemsItem(item);

        }

        return purchase;
    }
}

