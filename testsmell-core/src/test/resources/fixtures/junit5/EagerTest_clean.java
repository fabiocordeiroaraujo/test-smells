package fixtures.junit5;

import org.junit.jupiter.api.Test;

class EagerTest_clean {

    private final EagerTest_Production sut = new EagerTest_Production();

    @Test
    void singleProductionMethod() {
        sut.create();
    }
}
