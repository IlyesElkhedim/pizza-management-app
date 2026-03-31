package tiw.is.pizza.dto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tiw.is.pizza.entities.Customer;
import tiw.is.pizza.utils.DataGenerator;

import static org.junit.jupiter.api.Assertions.*;

class CustomerDtoTest {
    Customer[] customers;

    @BeforeEach
    void setUp() {
        customers = DataGenerator.generateCustomers();
    }

    @Test
    void fromEntity() {
        for (Customer customer : customers) {
            CustomerDto dto = CustomerDto.fromEntity(customer);
            assertNotNull(dto);
            assertEquals(customer.getLogin(), dto.login());
            assertEquals(customer.getName(), dto.name());
        }
    }

    @Test
    void toEntity() {
        for (Customer customer : customers) {
            CustomerDto dto = CustomerDto.fromEntity(customer);
            Customer entity = CustomerDto.toEntity(dto);
            assertNotNull(entity);
            assertEquals(dto.login(), entity.getLogin());
            assertEquals(dto.name(), entity.getName());
        }
    }

    @Test
    void serialize() {
        for (Customer customer : customers) {
            CustomerDto dto = CustomerDto.fromEntity(customer);
            String json = CustomerDto.serialize(dto);
            assertNotNull(json);
            assertTrue(json.contains(dto.login()));
            assertTrue(json.contains(dto.name()));
        }
    }

    @Test
    void deserialize() {
        for (Customer customer : customers) {
            CustomerDto dto = CustomerDto.fromEntity(customer);
            String json = CustomerDto.serialize(dto);
            CustomerDto deserializedDto = CustomerDto.deserialize(json);
            assertNotNull(deserializedDto);
            assertEquals(dto.login(), deserializedDto.login());
            assertEquals(dto.name(), deserializedDto.name());
            assertEquals(customer, CustomerDto.toEntity(deserializedDto));
        }
    }
}