package com.onurbcd.cli.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Constant {

    /*
     * MISCELLANEOUS
     */
    public static final String BOGUS_NAME = "bogus";
    public static final String TREE_EMPTY = "No categories found for the given filters.";
    public static final String TREE_BRANCH = "├── ";
    public static final String TREE_LAST = "└── ";
    public static final String TREE_PIPE = "│   ";
    public static final String TREE_BLANK = "    ";
    public static final String TREE_INACTIVE = " (inactive)";
    public static final String PAGE_INFO = "%nNumber Of Elements: %d%nCurrent Page: %d%nTotal Elements: %d%nTotal Pages: %d";
    public static final String ANSI_RED = "\u001B[31m";
    public static final String ANSI_GREEN = "\u001B[32m";
    public static final String ANSI_YELLOW = "\u001B[33m";
    public static final String ANSI_RESET = "\u001B[0m";

    /*
     * COMMANDS
     */
    public static final String BALANCE = "Balance";
    public static final String BILL_TYPE = "Bill Type";
    public static final String BUDGET = "Budget";
    public static final String CATEGORY = "Category";
    public static final String DAY = "Day";
    public static final String INCOME_SOURCE = "Income Source";
    public static final String SECRET = "Secret";
    public static final String SOURCE = "Source";
    public static final String BILL = "Bill";

    /*
     * HEADERS KEYS
     */
    public static final String ID_KEY = "id";
    public static final String NAME_KEY = "name";
    public static final String ACTIVE_KEY = "active";
    public static final String DESCRIPTION_KEY = "description";
    public static final String LINK_KEY = "link";
    public static final String USERNAME_KEY = "username";
    public static final String CALENDAR_YEAR_KEY = "calendarYear";
    public static final String CALENDAR_MONTH_KEY = "calendarMonth";
    public static final String PARENT_ID_KEY = "parentId";
    public static final String PARENT_NAME_KEY = "parentName";
    public static final String LEVEL_KEY = "level";
    public static final String LAST_BRANCH_KEY = "lastBranch";
    public static final String PATH_KEY = "path";
    public static final String CATEGORY_ID_KEY = "categoryId";
    public static final String CATEGORY_NAME_KEY = "categoryName";
    public static final String INCOME_SOURCE_ID_KEY = "incomeSourceId";
    public static final String INCOME_SOURCE_NAME_KEY = "incomeSourceName";
    public static final String SOURCE_TYPE_KEY = "sourceType";
    public static final String CURRENCY_TYPE_KEY = "currencyType";
    public static final String BALANCE_KEY = "balance";
    public static final String PARTIAL_KEY = "partial";
    public static final String TOTAL_KEY = "total";
    public static final String SEQUENCE_KEY = "sequence";
    public static final String REF_YEAR_KEY = "refYear";
    public static final String REF_MONTH_KEY = "refMonth";
    public static final String BILL_TYPE_ID_KEY = "billTypeId";
    public static final String BILL_TYPE_NAME_KEY = "billTypeName";
    public static final String AMOUNT_KEY = "amount";
    public static final String PAID_KEY = "paid";
    public static final String TYPE_KEY = "type";
    public static final String VALUE_KEY = "value";
    public static final String DAY_CALENDAR_DATE_KEY = "dayCalendarDate";
    public static final String SOURCE_NAME_KEY = "sourceName";
    public static final String CODE_KEY = "code";
    public static final String BALANCE_TYPE_KEY = "balanceType";
    public static final String PAYMENT_TYPE_KEY = "paymentType";

    /*
     * HEADERS VALUES
     */
    public static final String ID_VALUE = "Id";
    public static final String NAME_VALUE = "Name";
    public static final String ACTIVE_VALUE = "Active";
    public static final String DESCRIPTION_VALUE = "Description";
    public static final String LINK_VALUE = "Link";
    public static final String USERNAME_VALUE = "Username";
    public static final String CALENDAR_YEAR_VALUE = "Calendar Year";
    public static final String CALENDAR_MONTH_VALUE = "Calendar Month";
    public static final String PARENT_ID_VALUE = "Parent Id";
    public static final String PARENT_NAME_VALUE = "Parent Name";
    public static final String LEVEL_VALUE = "Level";
    public static final String LAST_BRANCH_VALUE = "Last Branch";
    public static final String PATH_VALUE = "Path";
    public static final String CATEGORY_ID_VALUE = "Category Id";
    public static final String CATEGORY_NAME_VALUE = "Category Name";
    public static final String INCOME_SOURCE_ID_VALUE = "Income Source Id";
    public static final String INCOME_SOURCE_NAME_VALUE = "Income Source Name";
    public static final String SOURCE_TYPE_VALUE = "Source Type";
    public static final String CURRENCY_TYPE_VALUE = "Currency Type";
    public static final String BALANCE_VALUE = "Balance";
    public static final String PARTIAL_VALUE = "Partial";
    public static final String TOTAL_VALUE = "Total";
    public static final String SEQUENCE_VALUE = "Sequence";
    public static final String REF_YEAR_VALUE = "Ref Year";
    public static final String REF_MONTH_VALUE = "Ref Month";
    public static final String BILL_TYPE_ID_VALUE = "Bill Type Id";
    public static final String BILL_TYPE_NAME_VALUE = "Bill Type Name";
    public static final String AMOUNT_VALUE = "Amount";
    public static final String PAID_VALUE = "Paid";
    public static final String TYPE_VALUE = "Type";
    public static final String VALUE_VALUE = "Value";
    public static final String DATE_VALUE = "Date";
    public static final String SOURCE_VALUE = "Source";
    public static final String CATEGORY_VALUE = "Category";
    public static final String CODE_VALUE = "Code";
    public static final String PAYMENT_TYPE_VALUE = "Payment Type";

    /*
     * MESSAGES
     */
    public static final String BILL_CLOSE_CODE = "created by bill close";
    public static final String OPERATION_CANCELLED = "Operation cancelled";
    public static final String SAVE_SUCCESS = "%s with id %s saved with success.";
    public static final String DELETE_SUCCESS = "%s with id %s deleted with success.";
    public static final String UPDATE_SUCCESS = "%s with id %s updated with success.";
    public static final String DAY_CREATE_SUCCESS = "Month %02d/%d created with success.";

    /*
     * PATHS
     */
    public static final String BALANCE_DOCUMENT_PATH = "balance/";
    public static final String BILL_DOCUMENT_PATH = "bill/";

    /*
     * DATE PATTERNS
     */
    public static final String BALANCE_DOCUMENT_PATH_PATTERN = "yyyy/MM/dd";
    public static final String YEAR_PATTERN = "yyyy";
    public static final String MONTH_YEAR_PATTERN = "MM/yyyy";
    public static final String LOCAL_DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    /*
     * VALIDATION
     */
    public static final String POSITIVE_AMOUNT_MIN = "0.0001";
    public static final String AMOUNT_MIN = "-999999999999999";
    public static final String AMOUNT_MAX = "999999999999999";

    /*
     * REGEX
     */
    public static final String REGEXP_URL = "^(https?|ftp|file)://[-a-zA-Z0-9+&@#/%?=~_|!:,.;]*[-a-zA-Z0-9+&@#/%=~_|]";
    public static final String REGEXP_PATH = "^[a-zA-Z0-9-]+(/[a-zA-Z0-9-]+)*$";

    /*
     * FLOW FIELDS
     */
    public static final String NAME_ID = "name";
    public static final String PARENT_ID_ID = "parentId";
    public static final String DESCRIPTION_ID = "description";
    public static final String PATH_ID = "path";
    public static final String CATEGORY_ID_ID = "categoryId";
    public static final String DOCUMENTS_ID = "documents";
    public static final String DOCUMENTS_IDS_ID = "documentsIds";
    public static final String INCOME_SOURCE_ID_ID = "incomeSourceId";
    public static final String SOURCE_TYPE_ID = "sourceType";
    public static final String CURRENCY_TYPE_ID = "currencyType";
    public static final String BALANCE_ID = "balance";
    public static final String DAY_ID = "day";
    public static final String SOURCE_ID = "source";
    public static final String CATEGORY_ID = "category";
    public static final String AMOUNT_ID = "amount";
    public static final String CODE_ID = "code";
    public static final String BALANCE_TYPE_ID = "balanceType";
    public static final String LINK_ID = "link";
    public static final String USERNAME_ID = "username";
    public static final String PASSWORD_ID = "password";
    public static final String REF_YEAR_ID = "refYear";
    public static final String REF_MONTH_ID = "refMonth";
    public static final String BILL_TYPE_ID_ID = "billTypeId";
    public static final String PAID_ID = "paid";
    public static final String PAYMENT_TYPE_ID = "paymentType";
    public static final String REFERENCE_DAY_ID = "referenceDay";
    public static final String DOCUMENT_DATE_ID = "documentDate";
    public static final String DUE_DATE_ID = "dueDate";
    public static final String OBSERVATION_ID = "observation";
    public static final String INSTALLMENT_ID = "installment";
    public static final String DOCUMENT_TYPE_ID = "documentType";
    public static final String BUDGET_ID = "budget";
    public static final String REFERENCE_TYPE_ID = "referenceType";
    public static final String DOCUMENT_ID = "document";
    public static final String PAYMENT_DATE_ID = "paymentDate";
    public static final String SOURCE_ID_ID = "sourceId";
    public static final String RECEIPT_ID = "receipt";
    public static final String BILL_ID_ID = "billId";
    public static final String LINKED_DOCUMENT_ID = "documentId";
    public static final String LINKED_RECEIPT_ID = "receiptId";

    /*
     * FLOW LABELS
     */
    public static final String NAME_LABEL = "* Name:";
    public static final String PARENT_ID_LABEL = "* Parent:";
    public static final String DESCRIPTION_LABEL = "Description:";
    public static final String PATH_LABEL = "* Path:";
    public static final String CATEGORY_ID_LABEL = "* Category:";
    public static final String DOCUMENTS_LABEL = "Documents:";
    public static final String DOCUMENTS_IDS_LABEL = "Linked Documents:";
    public static final String INCOME_SOURCE_ID_LABEL = "* Income Source:";
    public static final String SOURCE_TYPE_LABEL = "* Source Type:";
    public static final String CURRENCY_TYPE_LABEL = "* Currency Type:";
    public static final String BALANCE_LABEL = "* Balance:";
    public static final String DAY_LABEL = "* Day (yyyy-MM-dd):";
    public static final String SOURCE_LABEL = "* Source:";
    public static final String CATEGORY_LABEL = "* Category:";
    public static final String AMOUNT_LABEL = "* Amount:";
    public static final String CODE_LABEL = "* Code:";
    public static final String BALANCE_TYPE_LABEL = "* Balance Type:";
    public static final String LINK_LABEL = "Link:";
    public static final String USERNAME_LABEL = "* Username:";
    public static final String PASSWORD_LABEL = "* Password:";
    public static final String REF_YEAR_LABEL = "* Reference Year:";
    public static final String REF_MONTH_LABEL = "* Reference Month:";
    public static final String BILL_TYPE_ID_LABEL = "* Bill Type:";
    public static final String PAID_LABEL = "* Paid:";
    public static final String PAYMENT_TYPE_LABEL = "* Payment Type:";
    public static final String REFERENCE_DAY_LABEL = "* Reference Day (yyyy-MM-dd):";
    public static final String DOCUMENT_DATE_LABEL = "Document Date (yyyy-MM-dd):";
    public static final String DUE_DATE_LABEL = "* Due Date (yyyy-MM-dd):";
    public static final String OBSERVATION_LABEL = "Observation:";
    public static final String INSTALLMENT_LABEL = "Installment:";
    public static final String DOCUMENT_TYPE_LABEL = "* Document Type:";
    public static final String BUDGET_LABEL = "* Budget:";
    public static final String REFERENCE_TYPE_LABEL = "* Reference Type:";
    public static final String DOCUMENT_LABEL = "Document:";
    public static final String PAYMENT_DATE_LABEL = "* Payment Date (yyyy-MM-dd):";
    public static final String SOURCE_ID_LABEL = "* Source:";
    public static final String RECEIPT_LABEL = "Receipt:";
    public static final String BILL_ID_LABEL = "* Bill:";
    public static final String LINKED_DOCUMENT_LABEL = "Linked Document:";
    public static final String LINKED_RECEIPT_LABEL = "Linked Receipt:";

    /*
     * DATABASE
     */
    public static final String BALANCE_TABLE = "balance";
    public static final String BALANCE_DOCUMENT_TABLE = "balance_document";
    public static final String BILL_TABLE = "bill";
    public static final String BILL_TYPE_TABLE = "bill_type";
    public static final String BUDGET_TABLE = "budget";
    public static final String CATEGORY_TABLE = "category";
    public static final String DAY_TABLE = "day";
    public static final String DOCUMENT_TABLE = "document";
    public static final String INCOME_SOURCE_TABLE = "income_source";
    public static final String SECRET_TABLE = "secret";
    public static final String SOURCE_TABLE = "source";

    public static final String ID_COLUMN = "id";
    public static final String NAME_COLUMN = "name";
    public static final String DOCUMENT_ID_COLUMN = "document_id";
    public static final String BUDGET_ID_COLUMN = "budget_id";
    public static final String CATEGORY_ID_COLUMN = "category_id";
    public static final String BILL_TYPE_ID_COLUMN = "bill_type_id";
    public static final String BALANCE_ID_COLUMN = "balance_id";

    public static final String BALANCE_ENTITY = "balance";
    public static final String BALANCE_DOCUMENT_ENTITY = "balance document";
    public static final String BILL_ENTITY = "bill";
    public static final String BILL_TYPE_ENTITY = "bill type";
    public static final String BUDGET_ENTITY = "budget";
    public static final String CATEGORY_ENTITY = "category";
    public static final String DAY_ENTITY = "day";
    public static final String DOCUMENT_ENTITY = "document";
    public static final String INCOME_SOURCE_ENTITY = "income source";
    public static final String SECRET_ENTITY = "secret";
    public static final String SOURCE_ENTITY = "source";

    public static final String BALANCE_ID_DOCUMENT_ID_COLUMNS = "balance_id, document_id";
    public static final String NAME_REF_YEAR_REF_MONTH_COLUMNS = "name, ref_year, ref_month";
    public static final String SEQUENCE_REF_YEAR_REF_MONTH_COLUMNS = "sequence, ref_year, ref_month";
    public static final String CALENDAR_DATE_COLUMN = "calendar_date";
    public static final String SEQUENCE_DAY_ID_BALANCE_TYPE_COLUMNS = "sequence, day_id, balance_type";
    public static final String REF_MONTH_COLUMN = "ref_month";
    public static final String SEQUENCE_COLUMN = "sequence";
    public static final String PARENT_ID_COLUMN = "parent_id";
    public static final String INCOME_SOURCE_ID_COLUMN = "income_source_id";
    public static final String DAY_ID_COLUMN = "day_id";
    public static final String SOURCE_ID_COLUMN = "source_id";
    public static final String DOCUMENT_DATE_ID_COLUMN = "document_date_id";
    public static final String DUE_DATE_ID_COLUMN = "due_date_id";
    public static final String PAYMENT_DATE_ID_COLUMN = "payment_date_id";
    public static final String REFERENCE_DAY_ID_COLUMN = "reference_day_id";
    public static final String BILL_DOCUMENT_ID_COLUMN = "bill_document_id";
    public static final String RECEIPT_ID_COLUMN = "receipt_id";
    public static final String PARENT_ID_ID_COLUMNS = "parent_id, id";
    public static final String LEVEL_COLUMN = "level";
    public static final String VALUE_COLUMN = "value";
    public static final String AMOUNT_COLUMN = "amount";
    public static final String INSTALLMENT_COLUMN = "installment";
    public static final String SIZE_COLUMN = "size";
    public static final String CALENDAR_RANGES_COLUMNS = "calendar_quarter, calendar_month, calendar_week_in_year, calendar_week_in_month, calendar_day_in_year, calendar_day_in_week, calendar_day_in_month";
    public static final String BALANCE_TYPE_COLUMN = "balance_type";
    public static final String PAYMENT_TYPE_COLUMN = "payment_type";
    public static final String SOURCE_TYPE_COLUMN = "source_type";
    public static final String CURRENCY_TYPE_COLUMN = "currency_type";
    public static final String DOCUMENT_TYPE_COLUMN = "document_type";
    public static final String REFERENCE_TYPE_COLUMN = "reference_type";

    public static final String SECRET_PKEY_CONSTRAINT = "secret_pkey";
    public static final String PK_CATEGORY_CONSTRAINT = "pk_category";
    public static final String BILL_TYPE_PKEY_CONSTRAINT = "bill_type_pkey";
    public static final String BUDGET_PKEY_CONSTRAINT = "budget_pkey";
    public static final String PK_DAY_CONSTRAINT = "pk_day";
    public static final String PK_INCOME_SOURCE_CONSTRAINT = "pk_income_source";
    public static final String PK_SOURCE_CONSTRAINT = "pk_source";
    public static final String PK_DOCUMENT_CONSTRAINT = "pk_document";
    public static final String PK_BALANCE_CONSTRAINT = "pk_balance";
    public static final String PK_BALANCE_DOCUMENT_CONSTRAINT = "pk_balance_document";
    public static final String PK_BILL_CONSTRAINT = "pk_bill";
    public static final String UK_SECRET_NAME_CONSTRAINT = "uk_secret_name";
    public static final String UC_CATEGORY_NAME_CONSTRAINT = "uc_category_name";
    public static final String UK_BILL_TYPE_NAME_CONSTRAINT = "uk_bill_type_name";
    public static final String UK_BUDGET_NAME_REF_YEAR_REF_MONTH_CONSTRAINT = "uk_budget_name_ref_year_ref_month";
    public static final String UK_BUDGET_SEQUENCE_REF_YEAR_REF_MONTH_CONSTRAINT = "uk_budget_sequence_ref_year_ref_month";
    public static final String UC_DAY_CALENDAR_DATE_CONSTRAINT = "uc_day_calendar_date";
    public static final String UC_INCOME_SOURCE_NAME_CONSTRAINT = "uc_income_source_name";
    public static final String UC_SOURCE_NAME_CONSTRAINT = "uc_source_name";
    public static final String UC_BALANCE_SEQUENCE_DAY_ID_BALANCE_TYPE_CONSTRAINT = "uc_balance_sequence_day_id_balance_type";
    public static final String UC_BALANCE_DOCUMENT_ID_CONSTRAINT = "uc_balance_document_id";
    public static final String UC_BILL_BUDGET_ID_CONSTRAINT = "uc_bill_budget_id";
    public static final String UC_BILL_BILL_DOCUMENT_ID_CONSTRAINT = "uc_bill_bill_document_id";
    public static final String UC_BILL_RECEIPT_ID_CONSTRAINT = "uc_bill_receipt_id";
    public static final String UC_BILL_BALANCE_ID_CONSTRAINT = "uc_bill_balance_id";
    public static final String BUDGET_REF_MONTH_CHECK_CONSTRAINT = "budget_ref_month_check";
    public static final String BUDGET_SEQUENCE_CHECK_CONSTRAINT = "budget_sequence_check";
    public static final String CK_CATEGORY_LEVEL_CONSTRAINT = "ck_category_level";
    public static final String CK_CATEGORY_PARENT_NOT_SELF_CONSTRAINT = "ck_category_parent_not_self";
    public static final String CK_BALANCE_SEQUENCE_CONSTRAINT = "ck_balance_sequence";
    public static final String CK_BUDGET_AMOUNT_CONSTRAINT = "ck_budget_amount";
    public static final String CK_BILL_VALUE_CONSTRAINT = "ck_bill_value";
    public static final String CK_BILL_INSTALLMENT_CONSTRAINT = "ck_bill_installment";
    public static final String CK_DOCUMENT_SIZE_CONSTRAINT = "ck_document_size";
    public static final String CK_DAY_CALENDAR_RANGES_CONSTRAINT = "ck_day_calendar_ranges";
    public static final String CK_BALANCE_BALANCE_TYPE_CONSTRAINT = "ck_balance_balance_type";
    public static final String CK_BALANCE_PAYMENT_TYPE_CONSTRAINT = "ck_balance_payment_type";
    public static final String CK_SOURCE_SOURCE_TYPE_CONSTRAINT = "ck_source_source_type";
    public static final String CK_SOURCE_CURRENCY_TYPE_CONSTRAINT = "ck_source_currency_type";
    public static final String CK_BILL_DOCUMENT_TYPE_CONSTRAINT = "ck_bill_document_type";
    public static final String CK_BILL_REFERENCE_TYPE_CONSTRAINT = "ck_bill_reference_type";
    public static final String FK_CATEGORY_CATEGORY_PARENT_ID_CONSTRAINT = "fk_category_category_parent_id";
    public static final String FK_BILL_TYPE_CATEGORY_ID_CONSTRAINT = "fk_bill_type_category_id";
    public static final String FK_BUDGET_BILL_TYPE_ID_CONSTRAINT = "fk_budget_bill_type_id";
    public static final String FK_SOURCE_INCOME_SOURCE_ID_CONSTRAINT = "fk_source_income_source_id";
    public static final String FK_BALANCE_CATEGORY_ID_CONSTRAINT = "fk_balance_category_id";
    public static final String FK_BALANCE_DAY_ID_CONSTRAINT = "fk_balance_day_id";
    public static final String FK_BALANCE_SOURCE_ID_CONSTRAINT = "fk_balance_source_id";
    public static final String FK_BALANCE_DOCUMENT_BALANCE_ID_CONSTRAINT = "fk_balance_document_balance_id";
    public static final String FK_BALANCE_DOCUMENT_DOCUMENT_ID_CONSTRAINT = "fk_balance_document_document_id";
    public static final String FK_BILL_BALANCE_ID_CONSTRAINT = "fk_bill_balance_id";
    public static final String FK_BILL_BILL_TYPE_ID_CONSTRAINT = "fk_bill_bill_type_id";
    public static final String FK_BILL_BUDGET_ID_CONSTRAINT = "fk_bill_budget_id";
    public static final String FK_BILL_DAY_ID_1_CONSTRAINT = "fk_bill_day_id_1";
    public static final String FK_BILL_DAY_ID_2_CONSTRAINT = "fk_bill_day_id_2";
    public static final String FK_BILL_DAY_ID_3_CONSTRAINT = "fk_bill_day_id_3";
    public static final String FK_BILL_DAY_ID_4_CONSTRAINT = "fk_bill_day_id_4";
    public static final String FK_BILL_DOCUMENT_ID_1_CONSTRAINT = "fk_bill_document_id_1";
    public static final String FK_BILL_DOCUMENT_ID_2_CONSTRAINT = "fk_bill_document_id_2";

    public static final String FK_CATEGORY_CATEGORY_PARENT_ID_ROLE = "parent category";
    public static final String FK_BILL_DAY_ID_1_ROLE = "document date";
    public static final String FK_BILL_DAY_ID_2_ROLE = "due date";
    public static final String FK_BILL_DAY_ID_3_ROLE = "payment date";
    public static final String FK_BILL_DAY_ID_4_ROLE = "reference day";
    public static final String FK_BILL_DOCUMENT_ID_1_ROLE = "bill document";
    public static final String FK_BILL_DOCUMENT_ID_2_ROLE = "receipt";

    public static final String SECRET_PKEY_DESCRIPTION = "a secret with this id already exists";
    public static final String PK_CATEGORY_DESCRIPTION = "a category with this id already exists";
    public static final String BILL_TYPE_PKEY_DESCRIPTION = "a bill type with this id already exists";
    public static final String BUDGET_PKEY_DESCRIPTION = "a budget with this id already exists";
    public static final String PK_DAY_DESCRIPTION = "a day with this id already exists";
    public static final String PK_INCOME_SOURCE_DESCRIPTION = "an income source with this id already exists";
    public static final String PK_SOURCE_DESCRIPTION = "a source with this id already exists";
    public static final String PK_DOCUMENT_DESCRIPTION = "a document with this id already exists";
    public static final String PK_BALANCE_DESCRIPTION = "a balance with this id already exists";
    public static final String PK_BALANCE_DOCUMENT_DESCRIPTION = "this document is already attached to this balance";
    public static final String PK_BILL_DESCRIPTION = "a bill with this id already exists";
    public static final String UK_SECRET_NAME_DESCRIPTION = "a secret with this name already exists";
    public static final String UC_CATEGORY_NAME_DESCRIPTION = "a category with this name already exists";
    public static final String UK_BILL_TYPE_NAME_DESCRIPTION = "a bill type with this name already exists";
    public static final String UK_BUDGET_NAME_REF_YEAR_REF_MONTH_DESCRIPTION = "a budget with this name already exists for this reference month";
    public static final String UK_BUDGET_SEQUENCE_REF_YEAR_REF_MONTH_DESCRIPTION = "another budget already occupies this position in the reference month";
    public static final String UC_DAY_CALENDAR_DATE_DESCRIPTION = "this day already exists";
    public static final String UC_INCOME_SOURCE_NAME_DESCRIPTION = "an income source with this name already exists";
    public static final String UC_SOURCE_NAME_DESCRIPTION = "a source with this name already exists";
    public static final String UC_BALANCE_SEQUENCE_DAY_ID_BALANCE_TYPE_DESCRIPTION = "another balance of the same type already occupies this position on this day";
    public static final String UC_BALANCE_DOCUMENT_ID_DESCRIPTION = "this document is already attached to a balance";
    public static final String UC_BILL_BUDGET_ID_DESCRIPTION = "a bill is already opened for this budget";
    public static final String UC_BILL_BILL_DOCUMENT_ID_DESCRIPTION = "this document is already the bill document of another bill";
    public static final String UC_BILL_RECEIPT_ID_DESCRIPTION = "this document is already the receipt of another bill";
    public static final String UC_BILL_BALANCE_ID_DESCRIPTION = "this balance is already linked to another bill";
    public static final String BUDGET_REF_MONTH_CHECK_DESCRIPTION = "the reference month must be between 1 and 12";
    public static final String BUDGET_SEQUENCE_CHECK_DESCRIPTION = "the sequence must be 1 or greater";
    public static final String CK_CATEGORY_LEVEL_DESCRIPTION = "the level must be 1 or greater";
    public static final String CK_CATEGORY_PARENT_NOT_SELF_DESCRIPTION = "a category cannot be its own parent";
    public static final String CK_BALANCE_SEQUENCE_DESCRIPTION = "the sequence must be 1 or greater";
    public static final String CK_BUDGET_AMOUNT_DESCRIPTION = "the amount must be greater than zero";
    public static final String CK_BILL_VALUE_DESCRIPTION = "the value must be greater than zero";
    public static final String CK_BILL_INSTALLMENT_DESCRIPTION = "the installment must be 1 or greater";
    public static final String CK_DOCUMENT_SIZE_DESCRIPTION = "the size cannot be negative";
    public static final String CK_DAY_CALENDAR_RANGES_DESCRIPTION = "a calendar field is outside its valid range";
    public static final String CK_BALANCE_BALANCE_TYPE_DESCRIPTION = "the balance type is not valid";
    public static final String CK_BALANCE_PAYMENT_TYPE_DESCRIPTION = "the payment type is not valid";
    public static final String CK_SOURCE_SOURCE_TYPE_DESCRIPTION = "the source type is not valid";
    public static final String CK_SOURCE_CURRENCY_TYPE_DESCRIPTION = "the currency type is not valid";
    public static final String CK_BILL_DOCUMENT_TYPE_DESCRIPTION = "the document type is not valid";
    public static final String CK_BILL_REFERENCE_TYPE_DESCRIPTION = "the reference type is not valid";
}
