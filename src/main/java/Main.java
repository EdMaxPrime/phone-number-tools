import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.Phonenumber;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class Main {

    public static void testMine() {
        PhoneNumberUtil phoneUtil = PhoneNumberUtil.getInstance();
        String[] tests = new String[] {"9177446878", "(917) 744 6878", "917-744-6878", "91 77 44 68  78", "7446878", "911", "(917744687--8)", "917 oops 744 6 8 7 8"};
        HashMap<String, String> results = new HashMap<>();
        for(String s : tests) {
            try {
                results.put(s, phoneUtil.isValidNumber(phoneUtil.parse(s, "US"))? "valid" : "invalid");
            } catch (NumberParseException e) {
                results.put(s, "can't parse");
            }
            System.out.println(s + ": " + results.get(s));
        }
    }


    /**
     * Sorts the customers into buckets and prints stats
     * @param customers  must have validationResult set. Can't be empty
     */
    public static void printStats(List<Customer> customers) {
        long numValid = customers.stream().filter(customer -> customer.validationResult == ValidationResult.VALID).count();
        long numInvalid = customers.stream().filter(customer -> customer.validationResult == ValidationResult.INVALID).count();
        long numParseError = customers.stream().filter(customer -> customer.validationResult == ValidationResult.PARSE_ERROR).count();
        long international = customers.stream().filter(customer -> customer.isInternational).count();

        System.out.printf("Valid %d (%.2f%%);  Can't Parse %d;  Invalid %d;  International %d (%.2f%%);  Total %d%n", numValid, 100.0 * numValid / customers.size(), numParseError, numInvalid, international, 100.0 * international / customers.size(), customers.size());
    }

    public static void printBulkUpdate(String path, List<Customer> customers) {
        // prepare file for writing
        File file = new File(path);
        if(!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
                return;
            }
        }
        try (CSVPrinter printer = new CSVPrinter(new FileWriter(path), CSVFormat.EXCEL)) {
            printer.printRecord("CustomerId", "Mailing Address", "Mailing City", "Mailing State", "Mailing Zip", "Utility Id", "Promo Code", "Credit Status", "Commercial Customer", "LMI", "LMI Qualification", "Phone Number");
            for(Customer c : customers) {
                printer.printRecord(c.id, "", "", "", "", "", "", "", "", "", "", c.phoneStandardized);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Writes a CSV file of all Customer properties
     * @param path  the path and name of the file to create
     * @param customers
     */
    public static void printCustomers(String path, List<Customer> customers) {
        // prepare file for writing
        File file = new File(path);
        if(!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
                return;
            }
        }
        try (CSVPrinter printer = new CSVPrinter(new FileWriter(path), CSVFormat.EXCEL)) {
            printer.printRecord("CustomerId", "username", "clientId", "phone1", "phone2", "phoneStandardized", "validationResult", "isInternational");
            for(Customer c : customers) {
                printer.printRecord(c.id, c.username, c.clientId, c.phone1, c.phone2, c.phoneStandardized, c.validationResult, c.isInternational);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Converts a CSV file into a list of Customer objects with phone number
     * validation result. The input file must have at least the "phone1" column
     * and can also have id, username, phone2. Other columns ignored
     * @param path  path to existing CSV file
     * @return  one customer object per record in the input file
     */
    public static List<Customer> validateCustomers(String path) {
        List<Customer> customers = new ArrayList<>();

        PhoneNumberUtil phoneUtil = PhoneNumberUtil.getInstance();

        try (
                Reader reader = new FileReader(path);
                CSVParser inputCustomers = CSVFormat.EXCEL.builder()
                        .setHeader()
                        .setSkipHeaderRecord(true)
                        .build()
                        .parse(reader);
        ) {

            for (CSVRecord r : inputCustomers) {
                Customer customer = new Customer();
                if(r.isSet("id"))
                    customer.id = Integer.valueOf(r.get("id"));
                if(r.isSet("username"))
                    customer.username = r.get("username");
                if(r.isSet("phone1"))
                    customer.phone1 = r.get("phone1");
                if(r.isSet("phone2"))
                    customer.phone2 = r.get("phone2");
                if(r.isSet("clientId"))
                    customer.clientId = Integer.valueOf(r.get("clientId"));

                try {
                    Phonenumber.PhoneNumber phoneNumber = phoneUtil.parse(r.get("phone1").replaceAll("\\D", ""), "US");

                    if (phoneUtil.isValidNumber(phoneNumber)) {
                        customer.validationResult = ValidationResult.VALID;
                        customer.phoneStandardized = phoneUtil.format(phoneNumber, PhoneNumberUtil.PhoneNumberFormat.E164);
                    } else {
                        customer.validationResult = ValidationResult.INVALID;
                    }
                    customer.isInternational = !phoneUtil.isValidNumberForRegion(phoneNumber, "US");
                } catch (NumberParseException e) {
                    customer.validationResult = ValidationResult.PARSE_ERROR;
                }

                customers.add(customer);
            }
        } catch (FileNotFoundException e) {
            System.out.println("Could not open input file");
        } catch (IOException e) {
            System.out.println("Could not open input file as CSV");
        }

        return customers;
    }

    /**
     * Parse command line arguments and orchestrate validation / output.
     * @param args
     */
    public static void main(String[] args) {
        if (args.length < 3) {
            System.out.println("""
                    INCORRECT USAGE. Please specify three arguments: 
                     (1) the Export Customers CSV 
                     (2) the path to generate the corrected customer Bulk Update 
                     (3) the path to generate the list of customers with invalid numbers
                    """);
            System.exit(1);
        }

        var result = validateCustomers(args[0]);
        printStats(result);
        printBulkUpdate(args[1], result.stream().filter(c -> c.validationResult == ValidationResult.VALID).toList());
        printCustomers(args[2], result);

    }
}
