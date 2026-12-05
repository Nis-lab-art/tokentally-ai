package tokentally.cli.commands;

import java.util.ArrayList;

import tokentally.cli.Menu;
import tokentally.model.ModelPrice;
import tokentally.validation.InputValidator;

/**
 * Menu option for the Compare feature: the standard prices of several models side by side.
 *
 * @author Aakriti Mainali
 */
public class CompareCommand {

    private final Menu menu;

    public CompareCommand(Menu menu) {
        this.menu = menu;
    }

    public void compare() {
        String[] names = menu.ask("model ids separated by commas").split(",");
        for (String n : names) {
            if (!InputValidator.modelName(n)) {
                throw new IllegalArgumentException("\"" + n.trim() + "\" is not a model id");
            }
        }
        ArrayList<ModelPrice> list = menu.engine().compare(names);
        if (list.isEmpty()) {
            System.out.println("none of these models were found, try option 2 to complete a name");
            return;
        }
        Menu.printPrices(list);
    }
}
