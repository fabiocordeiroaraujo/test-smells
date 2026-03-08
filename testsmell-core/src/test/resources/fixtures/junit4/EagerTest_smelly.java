package fixtures.junit4;

import org.junit.Test;

public class EagerTest_smelly {

    private final EagerTest_Production sut = new EagerTest_Production();

    @Test
    public void oneProductionCall() {
        sut.create();
    }

    @Test
    public void twoDistinctProductionCalls() {
        sut.create();
        sut.update();
    }

    @Test
    public void fourDistinctProductionCalls() {
        sut.create();
        sut.update();
        sut.delete();
        sut.find();
    }

    @Test
    public void repeatedSameProductionCall() {
        sut.create();
        sut.create();
        sut.create();
    }
}
