import java.util.Collection;
import java.util.HashSet;

/** Small dependency-free checks for the collection comparison fixes. */
public final class CollectionBenchTest {
    private CollectionBenchTest() {
    }

    public static void main(String[] args) {
        testCustomTypeSetBehavior();
        testNanosecondStatistics();
        System.out.println("All project checks passed.");
    }

    private static void testCustomTypeSetBehavior() {
        CollectionBench project = new CollectionBench();

        CollectionBench.Person firstPerson = project.new Person("Alex", 2000);
        CollectionBench.Person secondPerson = project.new Person("Blake", 2000);
        CollectionBench.MyColor firstColor = project.new MyColor(10, 20, 30);
        CollectionBench.MyColor secondColor = project.new MyColor(20, 10, 30);
        CollectionBench.Book firstBook = project.new Book("Title", 100);
        CollectionBench.Book secondBook = project.new Book("Title", 200);
        CollectionBench.Point firstPoint = project.new Point(1.0, 2.0);
        CollectionBench.Point secondPoint = project.new Point(1.0, 3.0);

        assertSameDistinctCount(project, CollectionBench.DataType.PERSON,
                firstPerson, secondPerson, project.new Person("Alex", 2000));
        assertSameDistinctCount(project, CollectionBench.DataType.MYCOLOR,
                firstColor, secondColor, project.new MyColor(10, 20, 30));
        assertSameDistinctCount(project, CollectionBench.DataType.BOOK,
                firstBook, secondBook, project.new Book("Title", 100));
        assertSameDistinctCount(project, CollectionBench.DataType.POINT,
                firstPoint, secondPoint, project.new Point(1.0, 2.0));
    }

    @SuppressWarnings("unchecked")
    private static void assertSameDistinctCount(CollectionBench project,
                                               CollectionBench.DataType dataType,
                                               Object... values) {
        Collection<Object> hashSet = new HashSet<>();
        Collection<Object> treeSet = (Collection<Object>) CollectionBench.CollectionType.TREE_SET.create(dataType);
        for (Object value : values) {
            hashSet.add(value);
            treeSet.add(value);
        }
        check(hashSet.size() == treeSet.size(), "TreeSet and HashSet should keep the same distinct values");
    }

    private static void testNanosecondStatistics() {
        CollectionBench project = new CollectionBench();
        CollectionBench.TestResult result = project.new TestResult("timing test");
        result.addRun(100);
        result.addRun(200);
        result.addRun(900);
        check(result.getAverageNanos() == 400.0, "Mean should retain nanosecond precision");
        check(result.getMedianNanos() == 200.0, "Median should use the middle sorted sample");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
