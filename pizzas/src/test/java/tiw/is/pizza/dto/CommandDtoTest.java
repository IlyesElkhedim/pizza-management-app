package tiw.is.pizza.dto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tiw.is.pizza.entities.Command;
import tiw.is.pizza.entities.Pizza;
import tiw.is.pizza.utils.DataGenerator;

import static org.junit.jupiter.api.Assertions.*;

class CommandDtoTest {
    Command[] commands;

    @BeforeEach
    void setUp() {
        commands = DataGenerator.generateCommands();
    }

    @Test
    void fromEntity() {
        for (Command command : commands) {
            CommandDto dto = CommandDto.fromEntity(command);
            assertNotNull(dto);
            assertEquals(command.getId(), dto.id());
            assertEquals(command.getCreationTime().format(CommandDto.CREATION_TIME_FORMATTER), dto.creation());
            assertEquals(command.getCustomer().getLogin(), dto.customer().login());
            assertEquals(command.getPizzas().size(), dto.pizzas().size());
            for(Pizza pizza : command.getPizzas()) {
                assertTrue(dto.pizzas().stream().anyMatch(p -> PizzaDto.toEntity(p).getName().equals(pizza.getName())) );
            }
            assertEquals(command.isReady(), dto.ready());
        }
    }

    @Test
    void toEntity() {
        for (Command command : commands) {
            CommandDto dto = CommandDto.fromEntity(command);
            Command entity = CommandDto.toEntity(dto);
            assertNotNull(entity);
            assertEquals(dto.customer().login(), entity.getCustomer().getLogin());
            assertEquals(dto.pizzas().size(), entity.getPizzas().size());
            for(Pizza pizza : entity.getPizzas()) {
                assertTrue(dto.pizzas().stream().anyMatch(p -> PizzaDto.toEntity(p).getName().equals(pizza.getName())));
            }
            assertEquals(dto.ready(), entity.isReady());
        }
    }

    @Test
    void serialize() {
        for (Command command : commands) {
            CommandDto dto = CommandDto.fromEntity(command);
            String json = CommandDto.serialize(dto);
            assertNotNull(json);
            assertTrue(json.contains("\"id\":" + dto.id()));
            assertTrue(json.contains("\"creation\":\"" + dto.creation() + "\""));
            assertTrue(json.contains("\"customer\":"));
            assertTrue(json.contains("\"login\":\"" + dto.customer().login() + "\""));
            assertTrue(json.contains("\"name\":\"" + dto.customer().name() + "\""));
            assertTrue(json.contains("\"pizzas\":["));
            for (var pizza : dto.pizzas()) {
                assertTrue(json.contains("\"id\":" + pizza.id()));
                assertTrue(json.contains("\"name\":\"" + pizza.name() + "\""));
                assertTrue(json.contains("\"base\":\"" + pizza.base() + "\""));
                assertTrue(json.contains("\"ready\":" + pizza.ready()));
                for (var ingredient : pizza.ingredients()) {
                    assertTrue(json.contains("\"name\":\"" + ingredient.name() + "\""));
                    assertTrue(json.contains("\"price\":" + ingredient.price()));
                }
            }
            assertTrue(json.contains("\"ready\":" + dto.ready()));
        }
    }

    @Test
    void deserialize() {
        for (Command command : commands) {
            CommandDto dto = CommandDto.fromEntity(command);
            String json = CommandDto.serialize(dto);
            CommandDto dto2 = CommandDto.deserialize(json);
            assertNotNull(dto2);
            assertEquals(dto.id(), dto2.id());
            assertEquals(dto.creation(), dto2.creation());
            assertEquals(dto.customer().login(), dto2.customer().login());
            assertEquals(dto.customer().name(), dto2.customer().name());
            assertEquals(dto.pizzas().size(), dto2.pizzas().size());
            for (int i = 0; i < dto.pizzas().size(); i++) {
                assertEquals(dto.pizzas().get(i).id(), dto2.pizzas().get(i).id());
                assertEquals(dto.pizzas().get(i).name(), dto2.pizzas().get(i).name());
                assertEquals(dto.pizzas().get(i).base(), dto2.pizzas().get(i).base());
                assertEquals(dto.pizzas().get(i).ready(), dto2.pizzas().get(i).ready());
                assertEquals(dto.pizzas().get(i).ingredients().size(), dto2.pizzas().get(i).ingredients().size());
                for (int j = 0; j < dto.pizzas().get(i).ingredients().size(); j++) {
                    assertEquals(dto.pizzas().get(i).ingredients().get(j).name(), dto2.pizzas().get(i).ingredients().get(j).name());
                    assertEquals(dto.pizzas().get(i).ingredients().get(j).price(), dto2.pizzas().get(i).ingredients().get(j).price());
                }
            }
            assertEquals(dto.ready(), dto2.ready());
        }
    }
}
