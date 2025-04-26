package part1;

import io.swagger.client.ApiException;
import io.swagger.client.ApiResponse;
import io.swagger.client.api.PurchaseApi;
import io.swagger.client.model.Purchase;
import io.swagger.client.model.PurchaseItem;
import lombok.extern.java.Log;
import model.LogStderr;
import org.threeten.bp.LocalDate;


import java.util.Random;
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

    public SingleThread(Integer storeID, String IPAddress, Integer numberOfCustomerPerStore, Integer maxItemId, Integer numPurchase, Integer numItemsPerPurchase, String date, AtomicInteger successPurchaseCnt, AtomicInteger failPurchaseCnt, CountDownLatch phaseTwo, CountDownLatch phaseThree) {
        this.totalPurchaseCall = Client1.RUNNING_HOURS * numPurchase;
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
    }

    @Override
    public void run() {
        Integer storeSuccessPurchase = 0;
        String url = "https://" + this.IPAddress + ":8080/SuperMarketServer_1_0_SNAPSHOT_war";
        PurchaseApi apiInstance = new PurchaseApi();
        apiInstance.getApiClient().setBasePath(url);

        Integer storeID = this.storeID;
        String date = this.date;

        for(int i=0; i<totalPurchaseCall; i++) {
            try {
                Integer custID = this.rand.ints(this.storeID*1000,
                        this.storeID*1000 + numberOfCustomerPerStore).findFirst().getAsInt();
                Purchase body = createPurchaseCall();
                ApiResponse res = apiInstance.createPurchaseWithHttpInfo(body, storeID, custID, LocalDate.parse(date));
                if( res.getStatusCode() == HTTP_Created || res.getStatusCode() == HTTP_OK) {
                    storeSuccessPurchase++;
                    successPurchaseCnt.getAndIncrement();
                    if(storeSuccessPurchase == numPurchase * PHASE_TWO_HOURS) {
                        System.out.println("Phase 2 start at: " + successPurchaseCnt.get());
                        phaseTwo.countDown();
                    }

                    if(storeSuccessPurchase == numPurchase * PHASE_THREE_HOURS) {
                        System.out.println("Phase 3 start at: " + successPurchaseCnt.get());
                        phaseThree.countDown();
                    }
                }else {
                    failPurchaseCnt.getAndIncrement();
                }
            } catch (ApiException exception) {
                failPurchaseCnt.getAndIncrement();
                LogStderr.setErrToFile();
                System.err.println(">>> Begin of current error log");
                System.err.println(">>> Exception when calling PurchaseApi");
                System.err.println("HTTP error code: " + exception.getCode());
                System.err.println("HTTP Error Header: " + exception.getResponseHeaders());
                System.err.println("HTTP Error Body: " + exception.getResponseBody());
                System.err.println(">>> End of current error log");
                LogStderr.endErrorLogToFile();
                exception.printStackTrace();

            }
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
