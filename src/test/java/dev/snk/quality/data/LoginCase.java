package dev.snk.quality.data;

public record LoginCase(
        String id,
        String description,
        String username,
        String password,
        String expectedTitle,
        String expectedError) {

    public boolean valid() {
        return expectedError == null || expectedError.isBlank();
    }

    @Override
    public String toString() {
        return id + " - " + description;
    }
}
