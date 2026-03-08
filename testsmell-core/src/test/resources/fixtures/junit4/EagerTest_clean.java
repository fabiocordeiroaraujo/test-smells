package fixtures.junit4;

import org.junit.Test;

public class EagerTest_clean {

    private final EagerTest_Production sut = new EagerTest_Production();

    @Test
    public void singleProductionMethod() {
        sut.create();
    }
}
