-- Aligns the schema with the entities and closes integrity gaps left by V1-V11.
-- Statements that tighten existing data (SET NOT NULL, CHECK, UNIQUE) fail the migration, and roll it back, if a row
-- already violates the rule; nothing is silently rewritten except the missing audit dates.

-- 1. Audit dates: always filled by the auditing listener, so make the columns NOT NULL like in secret/bill_type/budget.
UPDATE public.category SET created_date = now() WHERE created_date IS NULL;
UPDATE public.category SET last_modified_date = created_date WHERE last_modified_date IS NULL;
UPDATE public.income_source SET created_date = now() WHERE created_date IS NULL;
UPDATE public.income_source SET last_modified_date = created_date WHERE last_modified_date IS NULL;
UPDATE public.source SET created_date = now() WHERE created_date IS NULL;
UPDATE public.source SET last_modified_date = created_date WHERE last_modified_date IS NULL;
UPDATE public.balance SET created_date = now() WHERE created_date IS NULL;
UPDATE public.balance SET last_modified_date = created_date WHERE last_modified_date IS NULL;
UPDATE public.bill SET created_date = now() WHERE created_date IS NULL;
UPDATE public.bill SET last_modified_date = created_date WHERE last_modified_date IS NULL;

ALTER TABLE public.category
    ALTER COLUMN created_date SET NOT NULL,
    ALTER COLUMN last_modified_date SET NOT NULL;
ALTER TABLE public.income_source
    ALTER COLUMN created_date SET NOT NULL,
    ALTER COLUMN last_modified_date SET NOT NULL;
ALTER TABLE public.source
    ALTER COLUMN created_date SET NOT NULL,
    ALTER COLUMN last_modified_date SET NOT NULL;
ALTER TABLE public.balance
    ALTER COLUMN created_date SET NOT NULL,
    ALTER COLUMN last_modified_date SET NOT NULL;
ALTER TABLE public.bill
    ALTER COLUMN created_date SET NOT NULL,
    ALTER COLUMN last_modified_date SET NOT NULL;

-- 2. Balance.paymentType is @NotNull in the entity.
ALTER TABLE public.balance ALTER COLUMN payment_type SET NOT NULL;

-- 3. Column sizes: the hash is an MD5 hex digest (entity max 32).
ALTER TABLE public.document ALTER COLUMN hash TYPE VARCHAR(32);

-- 4. Domain rules that so far only existed as Bean Validation.
ALTER TABLE public.category
    ADD CONSTRAINT ck_category_level CHECK (level >= 1),
    ADD CONSTRAINT ck_category_parent_not_self CHECK (parent_id IS NULL OR parent_id <> id);
ALTER TABLE public.balance
    ADD CONSTRAINT ck_balance_sequence CHECK (sequence >= 1);
ALTER TABLE public.budget
    ADD CONSTRAINT ck_budget_amount CHECK (amount >= 0.0001);
ALTER TABLE public.bill
    ADD CONSTRAINT ck_bill_value CHECK (value >= 0.0001),
    ADD CONSTRAINT ck_bill_installment CHECK (installment IS NULL OR installment >= 1);
ALTER TABLE public.document
    ADD CONSTRAINT ck_document_size CHECK (size >= 0);
ALTER TABLE public.day
    ADD CONSTRAINT ck_day_calendar_ranges CHECK (
        calendar_quarter BETWEEN 1 AND 4
        AND calendar_month BETWEEN 1 AND 12
        AND calendar_week_in_year BETWEEN 0 AND 54
        AND calendar_week_in_month BETWEEN 0 AND 6
        AND calendar_day_in_year BETWEEN 1 AND 366
        AND calendar_day_in_week BETWEEN 1 AND 7
        AND calendar_day_in_month BETWEEN 1 AND 31);

-- 5. Enumerations are stored as strings: only the values of the Java enums are accepted.
ALTER TABLE public.balance
    ADD CONSTRAINT ck_balance_balance_type CHECK (balance_type IN ('INCOME', 'OUTCOME')),
    ADD CONSTRAINT ck_balance_payment_type CHECK (payment_type IN (
        'CREDIT_CARD', 'DEBIT_CARD', 'CASH', 'CHECK', 'PIX', 'AUTOMATIC_DEBIT', 'BAR_CODE', 'PAYMENT_LINK', 'QR_CODE',
        'DIGITAL_WALLET', 'CORPORATE_INVOICE', 'INVOICE_PAYMENT', 'ACCOUNT_CREDIT', 'GIFT_CARD', 'BANK_DEPOSIT',
        'PAYMENT_ORDER', 'TED', 'DOC', 'CRYPTO_CURRENCY', 'INSTALLMENT_PLAN', 'PAYMENT_BY_APPROACH',
        'RECURRING_PAYMENT', 'STORE_FINANCING', 'WHATSAPP_PAY', 'TRANSPARENT_CHECKOUT', 'BUY_NOW_PAY_LATER'));
ALTER TABLE public.source
    ADD CONSTRAINT ck_source_source_type CHECK (source_type IN ('USABLE', 'UNUSABLE')),
    ADD CONSTRAINT ck_source_currency_type CHECK (currency_type IN ('MONEY', 'DIGITAL'));
ALTER TABLE public.bill
    ADD CONSTRAINT ck_bill_document_type CHECK (document_type IN (
        'BILLET', 'INVOICE', 'BILL', 'DARF', 'DAS', 'RECEIPT', 'PAPER', 'IPTU', 'VOUCHER')),
    ADD CONSTRAINT ck_bill_reference_type CHECK (reference_type IN ('YEAR', 'MONTH', 'DAY'));

-- 6. One-to-one associations of bill: a document or a balance can belong to at most one bill.
ALTER TABLE public.bill
    ADD CONSTRAINT uc_bill_bill_document_id UNIQUE (bill_document_id),
    ADD CONSTRAINT uc_bill_receipt_id UNIQUE (receipt_id),
    ADD CONSTRAINT uc_bill_balance_id UNIQUE (balance_id);

-- 7. PostgreSQL does not index foreign keys: index the ones not already covered by a unique constraint, so joins and
-- the checks performed on delete do not scan the whole table.
CREATE INDEX IF NOT EXISTS idx_category_parent_id ON public.category (parent_id);
CREATE INDEX IF NOT EXISTS idx_bill_type_category_id ON public.bill_type (category_id);
CREATE INDEX IF NOT EXISTS idx_budget_bill_type_id ON public.budget (bill_type_id);
CREATE INDEX IF NOT EXISTS idx_source_income_source_id ON public.source (income_source_id);
CREATE INDEX IF NOT EXISTS idx_balance_day_id ON public.balance (day_id);
CREATE INDEX IF NOT EXISTS idx_balance_source_id ON public.balance (source_id);
CREATE INDEX IF NOT EXISTS idx_balance_category_id ON public.balance (category_id);
CREATE INDEX IF NOT EXISTS idx_bill_bill_type_id ON public.bill (bill_type_id);
CREATE INDEX IF NOT EXISTS idx_bill_reference_day_id ON public.bill (reference_day_id);
CREATE INDEX IF NOT EXISTS idx_bill_document_date_id ON public.bill (document_date_id);
CREATE INDEX IF NOT EXISTS idx_bill_due_date_id ON public.bill (due_date_id);
CREATE INDEX IF NOT EXISTS idx_bill_payment_date_id ON public.bill (payment_date_id);
