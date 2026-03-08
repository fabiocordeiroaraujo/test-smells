package io.testsmell.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AnalysisResultJsonTest {

    @Test
    void shouldSerializeAndDeserializeAnalysisResult() throws Exception {
        ObjectMapper mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        SmellDetail methodDetail = SmellDetail.detected(2, List.of(new Location(42, 9, "assertEquals")));
        MethodSmellResult method = new MethodSmellResult(
                "org.example.StringUtilsTest",
                "testIsBlank",
                "/tmp/StringUtilsTest.java",
                40,
                48,
                Map.of("AssertionRoulette", methodDetail)
        );
        ClassSmellResult clazz = new ClassSmellResult(
                "org.example.StringUtilsTest",
                "/tmp/StringUtilsTest.java",
                List.of(method),
                Map.of("ConstructorInitialization", SmellDetail.none())
        );
        AnalysisMetadata metadata = new AnalysisMetadata(1234, 1, 0, 1, 1, List.of());
        AnalysisResult result = new AnalysisResult(
                "commons-lang",
                Instant.parse("2026-03-04T15:30:00Z"),
                "default",
                List.of(clazz),
                metadata
        );

        String json = mapper.writeValueAsString(result);
        AnalysisResult restored = mapper.readValue(json, AnalysisResult.class);

        assertThat(restored).isEqualTo(result);
    }
}
