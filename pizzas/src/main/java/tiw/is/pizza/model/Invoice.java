package tiw.is.pizza.model;

import com.github.mustachejava.DefaultMustacheFactory;
import com.github.mustachejava.Mustache;
import com.github.mustachejava.MustacheFactory;
import tiw.is.pizza.entities.Command;

import java.io.StringWriter;

public class Invoice {
    private final Long id;
    private final Mustache mustache;
    private Command command;

    public Invoice(Long id) {
        this.id = id;
        MustacheFactory mf = new DefaultMustacheFactory();
        this.mustache = mf.compile("invoice.mustache");
    }

    public Long getId() {
        return id;
    }

    public void setCommand(Command command) {
        this.command = command;
    }

    public Command getCommand() {
        return command;
    }

    public String print() {
        StringWriter result = new StringWriter();
        mustache.execute(result, this);
        return result.toString();
    }
}
