package com.onurbcd.cli.enums;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum DocumentType implements Codeable {

    /**
     * Boleto (Brazilian bank payment slip) - payment document issued by financial institutions
     * and used to settle debts, bills or services. Contains a barcode
     * for payment at banks, lottery outlets or digital channels.
     */
    BILLET("boleto"),

    /**
     * Invoice - commercial document that details the products or services provided,
     * amounts, payment terms and due date. Serves as a
     * collection instrument and tax receipt for the commercial transaction.
     */
    INVOICE("fatura"),

    /**
     * Bill - document that represents a charge for specific services.
     * Used for cases such as cleaning, accountant, security guard or water bill,
     * where the service is provided periodically and generates a regular charge.
     */
    BILL("conta"),

    /**
     * DARF (Documento de Arrecadação da Receita Federal, Federal Revenue Collection Document) - official form
     * used to pay federal taxes such as income tax,
     * PIS, COFINS, CSLL and IPI. Issued by the Brazilian Federal Revenue Service.
     */
    DARF("darf"),

    /**
     * DAS (Documento de Arrecadação do Simples Nacional, Simples Nacional Collection Document) - single payment
     * slip for companies enrolled in the Simples Nacional regime (simplified tax regime for small businesses).
     * Unifies several federal taxes (IRPJ, CSLL, PIS, COFINS, IPI, CPP, ISS and ICMS) into
     * a single document.
     */
    DAS("das"),

    /**
     * Receipt - document that proves receipt of payment or delivery
     * of goods/services. Used for cases such as payment to the security guard,
     * serving as formal proof that the transaction was completed.
     */
    RECEIPT("recibo"),

    /**
     * Paper - physical document that does not exist in an original digital format.
     * It can be scanned or digitized later for electronic storage
     * and processing, but its origin is a material document.
     */
    PAPER("papel"),

    /**
     * IPTU (Imposto sobre a Propriedade Predial e Territorial Urbana, Urban Property and Land Tax) - municipal
     * tax charged annually on urban real estate. Funds municipal public services.
     */
    IPTU("iptu"),

    /**
     * Voucher - document that serves as proof or evidence of a
     * transaction, payment, service rendered or any other action that
     * requires official confirmation. Can be used in several contexts
     * such as proof of payment, enrollment, delivery or participation.
     */
    VOUCHER("comprovante");

    private final String code;

    @Override
    public String getCode() {
        return code;
    }
}
