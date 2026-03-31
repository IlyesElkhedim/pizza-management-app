package tiw.is.pizza.repositories;

import tiw.is.pizza.model.Invoice;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Mock d'un DAO qui enregistrerait des factures.
 */
public class InvoiceRepositoryImpl implements InvoiceRepository {
    private final Map<Long, Invoice> storage = new HashMap<>();

    public void saveInvoice(Invoice invoice) {
        storage.put(invoice.getId(), invoice);
    }

    public Invoice findById(Long id) {
        return storage.get(id);
    }

    public List<Invoice> findAll() {
        return Arrays.asList(storage.values().toArray(new Invoice[0]));
    }
}
