package tokentally.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * What the page gets when a request fails. {@code field} is left out when the problem is not
 * tied to one form field.
 *
 * @author Abhinav Pandey
 * @author Nishan Giri
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorMessage(String error, String field) {

    public ErrorMessage(String error) {
        this(error, null);
    }
}
