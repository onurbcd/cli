package com.onurbcd.cli.persistency.entity;

import com.onurbcd.cli.enums.DocumentType;
import com.onurbcd.cli.enums.ReferenceType;
import com.onurbcd.cli.util.Constant;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@SuperBuilder
@AttributeOverride(name = "name", column = @Column(insertable = false, updatable = false))
@Table(name = "bill", uniqueConstraints = @UniqueConstraint(name = "uc_bill_budget_id", columnNames = "budget_id"))
public class Bill extends Prime {

    /**
     * Reference year: always present.
     * <br/><br/>
     * Reference month: when there is none, as with the IPTU (urban property tax) bill, the month in which the bill
     * was generated must be used.
     * <br/><br/>
     * Reference day: always set to day 1, except for the cleaner or dog trainer, where the day on which the
     * service happened is used.
     */
    @NotNull
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "reference_day_id", nullable = false)
    private Day referenceDay;

    /**
     * Document receipt date.
     * <br/>
     * Nullable, since some bills have no document, such as the accountant, cleaner, dog trainer, security guard (in
     * which case the receipt can be scanned later).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_date_id")
    private Day documentDate;

    /**
     * Due date.
     */
    @NotNull
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "due_date_id", nullable = false)
    private Day dueDate;

    /**
     * Amount, always greater than zero.
     */
    @NotNull
    @Column(name = "value", nullable = false, precision = 19, scale = 4)
    @DecimalMin(Constant.POSITIVE_AMOUNT_MIN)
    @DecimalMax(Constant.AMOUNT_MAX)
    private BigDecimal value;

    /**
     * Payment date: nullable because it is only filled in once the bill is paid.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_date_id")
    private Day paymentDate;

    /**
     * Document with the amount to pay: nullable, since some bills have no document, such as the accountant,
     * cleaner, dog trainer, security guard (in which case the receipt can be scanned later).
     */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bill_document_id")
    private Document billDocument;

    /**
     * Receipt: nullable because it is only filled in once the bill is paid.
     */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "receipt_id")
    private Document receipt;

    @Size(max = 250)
    @Column(name = "observation", length = 250)
    private String observation;

    /**
     * Installment: for cases such as the health plan or car financing.
     */
    @Min(1)
    @Column(name = "installment")
    private Short installment;

    @NotNull
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "bill_type_id", nullable = false)
    private BillType billType;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false, length = 7)
    private DocumentType documentType;

    @NotNull
    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "budget_id", nullable = false, unique = true)
    private Budget budget;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "reference_type", length = 5, nullable = false)
    private ReferenceType referenceType;

    @NotNull
    @Column(name = "closed", nullable = false)
    private Boolean closed;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "balance_id")
    private Balance balance;

    @Override
    public boolean equals(Object o) {
        return super.equals(o);
    }

    @Override
    public int hashCode() {
        return super.hashCode();
    }
}
