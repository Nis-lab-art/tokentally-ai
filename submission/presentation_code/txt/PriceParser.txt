package tokentally.parser;

import java.util.ArrayList;

import tokentally.model.ModelPrice;

/**
 * Reads the prices of one provider from a saved page.
 *
 * @author Aakriti Mainali
 * @author Abhinav Pandey
 * @author Khem Raj Adhikari
 * @author Nishan Giri
 * @author Shrijana Karki
 */
public interface PriceParser {

    ArrayList<ModelPrice> parse(String html, String url);
}
