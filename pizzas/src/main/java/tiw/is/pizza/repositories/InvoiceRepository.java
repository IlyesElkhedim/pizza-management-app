package tiw.is.pizza.repositories;

import tiw.is.pizza.model.Invoice;

import java.util.List;

public interface InvoiceRepository {
    void saveInvoice(Invoice invoice);

    Invoice findById(Long id);

    List<Invoice> findAll();
}
