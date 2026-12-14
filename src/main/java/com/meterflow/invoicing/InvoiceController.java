package com.meterflow.invoicing;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private final InvoiceRepository invoiceRepository;

    public InvoiceController(InvoiceRepository invoiceRepository) {
        this.invoiceRepository = invoiceRepository;
    }

    @GetMapping
    public List<Invoice> listAll() {
        return invoiceRepository.findAll();
    }

    @PostMapping
    public Invoice createDraft(@RequestBody Invoice invoice) {
        return invoiceRepository.save(invoice);
    }

    @PostMapping("/{id}/issue")
    public ResponseEntity<Invoice> issue(@PathVariable Long id) {
        return invoiceRepository.findById(id)
                .map(inv -> {
                    inv.issue();
                    return ResponseEntity.ok(invoiceRepository.save(inv));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<Invoice> pay(@PathVariable Long id) {
        return invoiceRepository.findById(id)
                .map(inv -> {
                    inv.markPaid();
                    return ResponseEntity.ok(invoiceRepository.save(inv));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/void")
    public ResponseEntity<Invoice> voidInvoice(@PathVariable Long id) {
        return invoiceRepository.findById(id)
                .map(inv -> {
                    inv.voidInvoice();
                    return ResponseEntity.ok(invoiceRepository.save(inv));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}