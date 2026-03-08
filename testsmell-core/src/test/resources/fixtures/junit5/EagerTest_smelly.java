package fixtures.junit5;

import org.junit.jupiter.api.Test;

class EagerTest_smelly {

    private final EagerTest_Production sut = new EagerTest_Production();

    @Test
    void oneProductionCall() {
        sut.create();
    }

    @Test
    void twoDistinctProductionCalls() {
        sut.create();
        sut.update();
    }

    @Test
    void fourDistinctProductionCalls() {
        sut.create();
        sut.update();
        sut.delete();
        sut.find();
    }

    @Test
    void repeatedSameProductionCall() {
        sut.create();
        sut.create();
        sut.create();
    }
}
