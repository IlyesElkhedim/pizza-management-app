package tiw.is.pizza.dto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tiw.is.pizza.entities.Pizza;
import tiw.is.pizza.utils.DataGenerator;

import static org.junit.jupiter.api.Assertions.*;

class PizzaDtoTest {
    private Pizza[] pizzas;

    @BeforeEach
    void setUp() {
        pizzas = DataGenerator.generatePizzas();
    }

    @Test
    void serialize() {
        PizzaDto dto = PizzaDto.fromEntity(pizzas[0]);
        assertDoesNotThrow(() -> {
            String json = PizzaDto.serialize(dto);
            assertNotNull(json);
            assertFalse(json.isEmpty());
            assertTrue(json.contains("\"id\":" + dto.id()));
            assertTrue(json.contains("\"name\":\"" + dto.name() + "\""));
            assertTrue(json.contains("\"base\":\"" + dto.base() + "\""));
            assertTrue(json.contains("\"ready\":" + dto.ready()));
            for (var ingredient : dto.ingredients()) {
                assertTrue(json.contains("\"name\":\"" + ingredient.name() + "\""));
                assertTrue(json.contains("\"price\":" + ingredient.price()));
            }
        });
    }

    @Test
    void deserialize() {
        PizzaDto dto = PizzaDto.fromEntity(pizzas[0]);
        assertDoesNotThrow(() -> {
            String json = PizzaDto.serialize(dto);
            PizzaDto dto2 = PizzaDto.deserialize(json);
            assertEquals(dto.id(), dto2.id());
            assertEquals(dto.name(), dto2.name());
            assertEquals(dto.base(), dto2.base());
            assertEquals(dto.ready(), dto2.ready());
            assertEquals(dto.ingredients().size(), dto2.ingredients().size());
            for (int i = 0; i < dto.ingredients().size(); i++) {
                assertEquals(dto.ingredients().get(i).name(), dto2.ingredients().get(i).name());
                assertEquals(dto.ingredients().get(i).price(), dto2.ingredients().get(i).price());
            }
        });
    }

    @Test
    void fromEntity() {
        PizzaDto dto = PizzaDto.fromEntity(pizzas[0]);
        assertEquals(pizzas[0].getId(), dto.id());
        assertEquals(pizzas[0].getName(), dto.name());
        assertEquals(pizzas[0].getBase(), dto.base());
        assertEquals(pizzas[0].isReady(), dto.ready());
        assertEquals(pizzas[0].getIngredients().size(), dto.ingredients().size());
        for (int i = 0; i < pizzas[0].getIngredients().size(); i++) {
            assertEquals(pizzas[0].getIngredients().get(i).getName(), dto.ingredients().get(i).name());
            assertEquals(pizzas[0].getIngredients().get(i).getPrice(), dto.ingredients().get(i).price());
        }
    }

    @Test
    void toEntity() {
        PizzaDto dto = PizzaDto.fromEntity(pizzas[0]);
        Pizza pizza = PizzaDto.toEntity(dto);
        assertEquals(dto.name(), pizza.getName());
        assertEquals(dto.base(), pizza.getBase());
        assertEquals(dto.ready(), pizza.isReady());
        assertEquals(dto.ingredients().size(), pizza.getIngredients().size());
        for (int i = 0; i < dto.ingredients().size(); i++) {
            assertEquals(dto.ingredients().get(i).name(), pizza.getIngredients().get(i).getName());
            assertEquals(dto.ingredients().get(i).price(), pizza.getIngredients().get(i).getPrice());
        }
        assertEquals(pizzas[0], pizza); // Compare all fields except id
    }
}