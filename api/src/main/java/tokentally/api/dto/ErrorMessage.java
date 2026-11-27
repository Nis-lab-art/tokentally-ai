package tokentally.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

// owner: Abhinav Pandey, Nishan Giri
// what the page gets when a request fails. field is left out when the problem is not tied to one form field
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorMessage(String error, String field) {

    public ErrorMessage(String error) {
        this(error, null);
    }
}
