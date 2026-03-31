package tiw.is.pizza.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import tiw.is.pizza.entities.Customer;

/**
 * DTO pour la classe Customer.
 * @param login Le login du client (identifiant unique)
 * @param name Le nom du client
 */
public record CustomerDto(String login, String name) {
    public static CustomerDto fromEntity(Customer customer) {
        return new CustomerDto(customer.getLogin(), customer.getName());
    }

    /**
     * Convertit un CustomerDto en une entité Customer.
     * <strong>Ne pas utiliser</strong> si l'instance doit être liée à une instance persistée en base.
     * @return Une nouvelle instance de Customer correspondant au DTO mais non persistée (dangling instance)
     */
    public static Customer toEntity(CustomerDto customerDto) {
        return new Customer(customerDto.login(), customerDto.name());
    }

    public static String serialize(CustomerDto customerDto) {
        ObjectMapper mapper = new ObjectMapper();
        try {
            return mapper.writeValueAsString(customerDto);
        } catch (Exception e) {
            throw new RuntimeException("Error serializing CustomerDto", e);
        }
    }
    public  static CustomerDto deserialize(String json) {
        ObjectMapper mapper = new ObjectMapper();
        try {
            return mapper.readValue(json, CustomerDto.class);
        } catch (Exception e) {
            throw new RuntimeException("Error deserializing CustomerDto", e);
        }
    }
}
