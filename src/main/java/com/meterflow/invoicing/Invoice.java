package com.meterflow.invoicing;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

@Entity
@Table(name = "invoices")
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String billingRunKey;

    @Column(nullable = false)
    private Long subscriptionId;

    @unitName
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InvoiceStatus status = InvoiceStatus.DRAFT;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal creditApplied = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @text

    @Column(length = 1000)
    private String lineItemSummary;

    @Column(nullable = false)
    private String currency = "BDT";

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public Invoice() {}

    private Invoice(Builder b) {
        this.billingRunKey = b.billingRunKey;
        this.subscriptionId = b.subscriptionId;
        this.subtotal = b.subtotal;
        this.creditApplied = b.creditApplied;
        this.currency = b.currency;
        this.lineItemSummary = b.lineItemSummary;
        this.createdAt = Instant.now();
        applyVatTax(b.vatRate);
    }

    public void applyVatTax(BigDecimal vatRate) {
        BigDecimal taxable = subtotal.subtract(creditApplied).max(BigDecimal.ZERO);
        this.taxAmount = taxable.multiply(vatRate).setScale(4, RoundingMode.HALF_UP);
        this.totalAmount = taxable.add(this.taxAmount).setScale(4, RoundingMode.HALF_UP);
    }

    public void issue() {
        if (status != InvoiceStatus.DRAFT) throw new IllegalStateException("Only DRAFT invoices can be issued");
        status = InvoiceStatus.ISSUED;
    }

    public void markPaid() {
        if (status != InvoiceStatus.ISSUED��ѡɽ܁��܁%������Mхѕፕ�ѥ����=���%MMU���ٽ���́���������ɭ���A%���(���������х��̀�%�ٽ���Mх��̹A%�(�����((�����Չ����ٽ���ٽ��%�ٽ�������(�������������х��̀��%�ٽ���Mх��̹A%��ѡɽ܁��܁%������Mхѕፕ�ѥ����A%���ٽ���́�����Ё���ٽ�������(���������х��̀�%�ٽ���Mх��̹Y=%�(�����((�����Չ������э�����ٽ����ɕ���9�є�	����������ɕ�����չФ��(��������ѡ�̹�ɕ�����������ѡ�̹�ɕ���������������ɕ�����չФ�(�������������Y��Q�ࡹ�܁	�������������Ԉ���(��������ѡ�̹�х��̀�%�ٽ���Mх��̹Y=%�(�����((�����Չ�����хѥ��	ե���ȁ�ե���Ƞ���ɕ��ɸ���܁	ե���Ƞ���((�����Չ�����хѥ������́	ե���ȁ�(���������ɥمє�M�ɥ����������Iչ-���(���������ɥمє�1�����Չ͍ɥ�ѥ��%��(���������ɥمє�	����������Չѽх���	���������iI<�(���������ɥمє�	����������ɕ�����������	���������iI<�(���������ɥمє�	���������م�I�є�􁹕܁	�������������Ԉ��(���������ɥمє�M�ɥ������ɕ����	P��(���������ɥمє�M�ɥ�������%ѕ�Mյ�����Uͅ������ɝ�̈�((���������Չ����	ե���ȁ�������Iչ-��M�ɥ�����䤁�ѡ�̹�������Iչ-��􁭕��ɕ��ɸ�ѡ����(���������Չ����	ե���ȁ�Չ͍ɥ�ѥ��%��1���������ѡ�̹�Չ͍ɥ�ѥ��%��􁥐�ɕ��ɸ�ѡ����(���������Չ����	ե���ȁ�Չѽх��	����������Չѽх����ѡ�̹�Չѽх����Չѽх��ɕ��ɸ�ѡ����(���������Չ����	ե���ȁ�ɕ����������	����������ɕ��Ф��ѡ�̹�ɕ�����������ɕ����ɕ��ɸ�ѡ����(���������Չ����	ե���ȁم�I�є�	���������Ʌє���ѡ�̹م�I�є��Ʌє�ɕ��ɸ�ѡ����(���������Չ����	ե���ȁ���ɕ���M�ɥ������ɕ��䤁�ѡ�̹���ɕ������ɕ����ɕ��ɸ�ѡ����(���������Չ����	ե���ȁ����%ѕ�Mյ����M�ɥ����յ���䤁�ѡ�̹����%ѕ�Mյ������յ�����ɕ��ɸ�ѡ����(���������Չ����%�ٽ�����ե������ɕ��ɸ���܁%�ٽ����ѡ�̤��(�����((�����Չ����1�������%�����ɕ��ɸ�����(�����Չ����M�ɥ������	������Iչ-�䠤��ɕ��ɸ��������Iչ-����(�����Չ����1�������MՉ͍ɥ�ѥ��%�����ɕ��ɸ��Չ͍ɥ�ѥ��%���(�����Չ����%�ٽ���Mх��́���Mх��̠���ɕ��ɸ��х�����(�����Չ����	������������MՉѽх�����ɕ��ɸ��Չѽх���(�����Չ����	������������Q����չР���ɕ��ɸ�х���չ���(�����Չ����	������������ɕ�������������ɕ��ɸ��ɕ�����������(�����Չ����	������������Q�х���չР���ɕ��ɸ�ѽх���չ���(�����Չ����M�ɥ������1���%ѕ�Mյ���䠤��ɕ��ɸ�����%ѕ�Mյ������(�����Չ����M�ɥ��������ɕ��䠤��ɕ��ɸ����ɕ�����(�����Չ����%��х�Ё���ɕ�ѕ�Р���ɕ��ɸ��ɕ�ѕ����)
