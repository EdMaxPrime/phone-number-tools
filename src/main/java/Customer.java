/**
 * This class is a simple data record. It represents the result of validation.
 * Should be printed.
 */
public class Customer {
    public int id;
    public int clientId;
    public String username;
    public String phone1;
    public String phone2;
    public String phoneStandardized;
    public ValidationResult validationResult;
    public boolean isInternational = false;
}
