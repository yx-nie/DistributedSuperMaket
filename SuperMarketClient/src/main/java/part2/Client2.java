package part2;

import model.HttpMethod;
import model.LogStderr;
import model.Record;
import org.apache.commons.cli.*;
import org.checkerframework.checker.units.qual.A;
import org.checkerframework.checker.units.qual.C;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

public class Client2 {
    protected static final Integer RUNNING_HOURS = 1;
    protected static String IPAddress;
    protected static Integer maxStores;
    protected static Integer numOfCustomerPerStore = 1000;
    protected static Integer maxItemId = 100000;
    protected static Integer numPurchases = 60;
    protected static Integer numItemsPerPurchase = 5;
    protected static String date = "2025-05-03";
    protected static String pathToCsv = "records";
    private static final String csvSuffix = ".csv";

    public static void main(String[] args) throws InterruptedException {
        parseCMD(args);
        CountDownLatch phaseTwo = new CountDownLatch(1);
        CountDownLatch phaseThree = new CountDownLatch(1);
        AtomicInteger totalSuccessPurchase = new AtomicInteger(0);
        AtomicInteger totalFailPurchase = new AtomicInteger(0);
        BlockingQueue<Record> queue = new LinkedBlockingQueue<>();
        Thread[] allThreads = new Thread[maxStores];
        int threadIndex = 0;

        String csv = pathToCsv + csvSuffix;
        RecordWriter recordWriter = new RecordWriter(queue, csv);
        Thread consumer = new Thread(recordWriter);
        consumer.start();

        long startTime = System.currentTimeMillis();
        for(int storeID = 1; storeID <= maxStores; storeID++) {
            SingleThread currentStore = new SingleThread(storeID, IPAddress, numOfCustomerPerStore,
                    maxItemId, numPurchases, numItemsPerPurchase, date, totalSuccessPurchase,
                    totalFailPurchase, phaseTwo, phaseThree, queue);
            Thread t = new Thread(currentStore);
            allThreads[threadIndex++] = t;
            t.start();

            if (storeID >= maxStores/4 + 1) {
                phaseTwo.await();
            }
            if (storeID >= maxStores/2 + 1) {
                phaseThree.await();
            }
        }
        try {
            for(Thread t: allThreads) {
                t.join();
            }
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        long endTime = System.currentTimeMillis();
        queue.put(new Record(-1, -1, HttpMethod.POST, -1));
        consumer.join();

        try {
            LogStderr.close();
        } catch (IOException e) {
            e.printStackTrace();
        }

        ReportGenerator.generateResult(startTime, endTime, csv, totalSuccessPurchase, totalFailPurchase);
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

        Option csvOpt = new Option("o", "csv", true, "setting up the csv output path");
        csvOpt.setRequired(true);
        options.addOption(csvOpt);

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
        String cliCSV = cmd.getOptionValue("csv");
        if (cliCSV != null && !cliCSV.isEmpty()) {
            pathToCsv = cliCSV;
        }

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
