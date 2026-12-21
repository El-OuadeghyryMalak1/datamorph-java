package ma.fsdm.converter;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

// Test temporaire de la phase 0 : prouve que Maven compile et lance JUnit 5. Remplacé par les vrais tests en phase 3.
class ProjectSetupTest {

    @Test
    void javaVersionIs21OrMore() {
        assertTrue(Runtime.version().feature() >= 21);
    }
}
