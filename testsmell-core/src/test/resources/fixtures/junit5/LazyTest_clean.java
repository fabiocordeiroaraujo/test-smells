import org.junit.jupiter.api.Test;

class LazyTestClean {

    private final LazyTestProduction production = new LazyTestProduction();

    @Test
    void firstTestCallsFirstProductionMethod() {
        org.junit.jupiter.api.Assertions.assertEquals(1, production.firstPath());
    }

    @Test
    void secondTestCallsSecondProductionMethod() {
        org.junit.jupiter.api.Assertions.assertEquals(2, production.secondPath());
    }
}
