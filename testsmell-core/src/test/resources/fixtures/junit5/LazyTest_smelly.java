import org.junit.jupiter.api.Test;

class LazyTestSmelly {

    private final LazyTestProduction production = new LazyTestProduction();

    @Test
    void firstTestCallsSameProductionMethod() {
        org.junit.jupiter.api.Assertions.assertEquals(42, production.samePath());
    }

    @Test
    void secondTestCallsSameProductionMethod() {
        org.junit.jupiter.api.Assertions.assertEquals(42, production.samePath());
    }
}
