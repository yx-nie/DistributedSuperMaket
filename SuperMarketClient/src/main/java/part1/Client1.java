package part1;

//import io.swagger.models.auth.In;
import model.LogStderr;
import org.apache.commons.cli.*;
//import org.checkerframework.checker.units.qual.A;

import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

public class Client1 {
    protected static final Integer RUNNING_HOURS = 1;
    protected static String IPAddress;
    protected static Integer maxStores;
    protected static Integer numOfCustomerPerStore = 1000;
    protected static Integer maxItemId = 100000;
    protected static Integer numPurchases = 60;
    protected static Integer numItemsPerPurchase = 5;
    protected static String date = "2025-05-01";

    public static void main(String[] args) throws InterruptedException {
        parseCMD(args);
        CountDownLatch phaseTwo = new CountDownLatch(1);
        CountDownLatch phaseThree = new CountDownLatch(1);
        AtomicInteger totalSuccessPurchase = new AtomicInteger(0);
        AtomicInteger totalFailedPurchase = new AtomicInteger(0);

        Thread[] threads = new Thread[maxStores];
        int threadIndex = 0;
        long startTime = System.currentTimeMillis();
        for(int storeID = 1; storeID <= maxStores; storeID++) {
            //Integer totalPurchaseCall, Integer storeID,
            // //String IPAddress, Integer numberOfCustomerPerStore,
            // //Integer maxItemId, Integer numPurchase,
            // //Integer numItemsPerPurchase, String date,
            // //AtomicInteger successPurchaseCnt, AtomicInteger failPurchaseCnt,
            // //CountDownLatch phaseTwo, CountDownLatch phaseThree
            SingleThread currentStore = new SingleThread(
                    storeID, IPAddress, numOfCustomerPerStore,
                    maxItemId, numPurchases, numItemsPerPurchase, date,
                    totalSuccessPurchase, totalFailedPurchase,
                    phaseTwo, phaseThree);
            Thread t = new Thread(currentStore);
            threads[threadIndex++] = t;
            t.start();

            if(storeID >= maxStores/4 + 1) phaseTwo.await();
            if(storeID >= maxStores/2 + 1) phaseThree.await();
        }

        try {
            for(Thread t: threads) {
                t.join();
            }
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        long endTiem = System.currentTimeMillis();
        try {
            LogStderr.close();
        } catch (IOException e) {
            e.printStackTrace();
        }

        generateResult(startTime, endTiem, totalSuccessPurchase, totalFailedPurchase);

    }

    private static void generateResult(long start, long end, AtomicInteger totalSuccessPurchase, AtomicInteger totalFailedPurchase) {
        System.out.println("Generate Output Result For Part1.Client1 Based On Following Parameters:");
        System.out.println("IP Address: " + IPAddress + ", Max Store: " + maxStores
                + ", numOfCustomersPerStore: " + numOfCustomerPerStore + ", maxItemId: " + maxItemId);
        System.out.println("numPurchasesPerHour: " + numPurchases + ", numItemsPerPurchase: " + numItemsPerPurchase
                + ", @ Date: " + date);
        System.out.println("=======================================================================================");
        System.out.println("1. Total number of successful requests sent: "
                + totalSuccessPurchase.get());
        System.out.println("2. Total number of unsuccessful requests: "
                + totalFailedPurchase.get());
        Double runtime = (end - start) / 1000.0;
        System.out.println("3. The total run time (wall time) for all phases to complete: "
                + runtime + " second");
        Double throughput = (numPurchases * RUNNING_HOURS * maxStores) / runtime;
        System.out.printf("4. Throughput: %.3f requests/second %n", throughput);
    }

    private static void parseCMD(String[] args) {
        Options options = new Options();
        Option ipOpt = new Option("ip", "ipAddress", true, "ip and port address of the server");
        ipOpt.setRequired(true);
        options.addOption(ipOpt);

        Option maxStoreOpt = new Option("store", "maxStore", true, "setting up max stores");
        maxStoreOpt.setRequired(true);
        options.addOption(maxStoreOpt);

        Option customerPerStoreOpt = new Option("customerCnt", "numberOfCustomerPerStore", true, "setting up customer number of per store");
        customerPerStoreOpt.setRequired(true);
        options.addOption(customerPerStoreOpt);

        Option maxItemOpt = new Option("item", "maxItem", true, "setting up the max item id");
        maxItemOpt.setRequired(true);
        options.addOption(maxItemOpt);

        Option numPurchasesOpt = new Option("p", "numPurchasePurHour", true, "setting up number of purchases per hour");
        numPurchasesOpt.setRequired(true);
        options.addOption(numPurchasesOpt);

        Option itPerPurchaseOpt = new Option("n", "numItemPerPurchase", true, "setting up the number of items per purchase");
        itPerPurchaseOpt.setRequired(true);
        options.addOption(itPerPurchaseOpt);

        Option date = new Option("d", "date", true, "setting up start date");
        date.setRequired(true);
        options.addOption(date);

        CommandLineParser parser = new DefaultParser();
        HelpFormatter formatter = new HelpFormatter();
        CommandLine cmd = null;
        try {
            cmd = parser.parse(options, args);
        } catch (org.apache.commons.cli.ParseException e) {
            e.printStackTrace();
            formatter.printHelp("utility-name", options);
            System.exit(1);
        }

        if (!isValidCli(cmd)) {
            System.out.println("Invalid Input Parameters, Please Start Again!");
            System.exit(1);
        }


    }

    private static boolean isValidCli(CommandLine cmd) {
        String cliIp = cmd.getOptionValue("ipAddress");
        if(cliIp == null || cliIp.isEmpty()) {
            return false;
        }
        IPAddress = cliIp;

        String cliMaxStore = cmd.getOptionValue("maxStore");
        if(cliMaxStore == null || cliMaxStore.isEmpty()) {
            System.out.println("maxStore is null");
            return false;
        }
        if(!validateNumbers(cliMaxStore, 0)) return false;
        maxStores = Integer.parseInt(cliMaxStore);

        String cliCustomer = cmd.getOptionValue("numberOfCustomerPerStore");
        if(cliCustomer == null || cliCustomer.isEmpty()) return false;
        if(!validateNumbers(cliCustomer, 0)) return false;
        numOfCustomerPerStore = Integer.parseInt(cliCustomer);

        String cliItem = cmd.getOptionValue("maxItem");
        if(cliItem == null || cliItem.isEmpty()) return false;
        if(!validateNumbers(cliItem, 0)) return false;
        maxItemId = Integer.parseInt(cliItem);

        String cliPurchase = cmd.getOptionValue("numPurchasePurHour");
        if(cliPurchase == null || cliPurchase.isEmpty()) return false;
        if(!validateNumbers(cliPurchase, 0)) return false;
        numPurchases = Integer.parseInt(cliPurchase);

        String cliItemPurchase = cmd.getOptionValue("numItemPerPurchase");
        if(cliItemPurchase == null || cliItemPurchase.isEmpty()) return false;
        if(!validateNumbers(cliItemPurchase, 0, 20)) return false;
        numItemsPerPurchase = Integer.parseInt(cliItemPurchase);

        String cliDate = cmd.getOptionValue("date");
        try {
            if(cliDate != null && !cliDate.isEmpty()) {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                Date check = sdf.parse(cliDate);
                if (cliDate.equals(sdf.format(check))) {
                    date = cliDate;
                }
            }
        } catch (Exception e) {
            System.out.println("Date format not correct");
            return false;
        }

        return true;

    }

    private static boolean validateNumbers(String cliInput, int min, int max) {
        try {
            int num = Integer.parseInt(cliInput);
            if ( num <= min || num > max) {
                System.out.println("input numbers out of range");
                return false;
            }
        } catch (Exception e) {
            System.out.println("invalid input arguments");
            return false;
        }

        return true;
    }

    private static boolean validateNumbers(String cliInput, int min) {
        try {
            int num = Integer.parseInt(cliInput);
            if(num <= min) {
                System.out.println("Input number is too small");
                return false;
            }
        } catch (Exception e) {
            System.out.println("Invalid input arguments, enter valid numbers");
            return false;
        }

        return true;
    }
}
