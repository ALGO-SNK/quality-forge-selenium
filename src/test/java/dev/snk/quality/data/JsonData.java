package dev.snk.quality.data;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

public final class JsonData {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonData() {
    }

    public static <T> List<T> read(String resource, Class<T[]> arrayType) {
        try (InputStream stream = JsonData.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IllegalArgumentException("Test data resource does not exist: " + resource);
            }
            return Arrays.asList(MAPPER.readValue(stream, arrayType));
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read test data: " + resource, exception);
        }
    }

    public static <T> Object[][] dataProvider(List<T> data, Predicate<T> filter) {
        return data.stream().filter(filter).map(item -> new Object[]{item}).toArray(Object[][]::new);
    }
}
