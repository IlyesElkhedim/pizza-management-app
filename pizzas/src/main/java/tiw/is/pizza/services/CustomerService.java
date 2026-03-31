package tiw.is.pizza.services;

import tiw.is.annotations.MustBeInTransaction;
import tiw.is.context.Context;
import tiw.is.pizza.dto.CustomerDto;
import tiw.is.annotations.service;
import tiw.is.pizza.entities.Customer;
import tiw.is.pizza.repositories.CustomerRepository;

import javax.naming.InvalidNameException;
import javax.naming.NameAlreadyBoundException;
import javax.naming.NameNotFoundException;
import java.util.List;

/**
 * Réalise les opérations des cas d'utilisation liés au client, et appelés par le client (sauf getAllCustomers).
 * Le client peut s'enregistrer, modifier son nom (pas son login) et s'authentifier.
 * Lorsqu'il est enregistré, il est persisté en base. Pas de mécanisme prévu pour le supprimer.
 * Docs des méthodes : voir docs des contrôleurs.
 */
@service(name = "CustomerService", category = "service-components", componentConfig = "class-name")
public class CustomerService {
    protected CustomerRepository customerRepository;

    public CustomerService() {}

    public CustomerService(Context context) {
        this.customerRepository = (CustomerRepository) context.lookup("/application/beans/CustomerRepository");
    }

    @MustBeInTransaction
    public void registerCustomer(String login, String name) throws NameAlreadyBoundException {
        if(customerRepository.findById(login) != null) {
            throw new NameAlreadyBoundException("Customer with login " + login + " already exists");
        }
        Customer customer = new Customer(login, name);
        customerRepository.save(customer);
    }

    @MustBeInTransaction
    public void updateCustomer(CustomerDto customerDto) throws NameNotFoundException {
        Customer customer = customerRepository.findById(customerDto.login());
        if(customer == null) {
            throw new NameNotFoundException("Customer with login " + customerDto.login() + " does not exist");
        }
        customer.setName(customerDto.name());
        customerRepository.save(customer);
    }

    public CustomerDto authenticateCustomer(String login, String name) throws InvalidNameException {
        Customer customer = customerRepository.findById(login);
        if (customer == null || !customer.getName().equals(name)) {
            throw new InvalidNameException("Pas de client enregistré avec ce login et ce nom.");
        }
        return CustomerDto.fromEntity(customer);
    }

    /**
     * Pour les administrateurs : liste de tous les clients enregistrés.
     * @return La liste de tous les clients enregistrés en base
     */
    public List<CustomerDto> getAllCustomers() {
        return customerRepository.findAll().stream().map(CustomerDto::fromEntity).toList();
    }

    /**
     * Recharge un CustomerDto à partir de la base de données.
     * Utile pour s'assurer que les données sont à jour après une modification.
     * Permet d'éviter de manipuler des repositories dans les clients du service (tests, contrôleurs).
     * @param customerDto Le CustomerDto à recharger (seul le login est utilisé)
     * @return Un nouveau CustomerDto avec les données à jour
     */
    public CustomerDto reloadCustomerDto(CustomerDto customerDto) {
        Customer customer = customerRepository.findById(customerDto.login());
        return CustomerDto.fromEntity(customer);
    }
}
