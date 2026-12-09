import java.io.FileWriter;
import java.io.IOException;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class CollectionBench {
    public static void main(String[] args) {
        new CollectionBench().method01();
    }

    public void method01() {
        new Runner().run();
    }

    public void method02() {
        System.out.println("Method02 is not implemented. Use method01.");
    }

    class Runner {
        public void run() {
            Scanner scanner = new Scanner(System.in);

            try {
                DataType dataType = promptEnum(scanner, "Select data type:", DataType.values());
                int size = promptInt(scanner, "Enter the number of elements (100, 500, 1000, 10000 or custom):", 1, Integer.MAX_VALUE);
                CollectionType collectionType = promptEnum(scanner, "Select collection type:", CollectionType.values());
                TestType testType = promptEnum(scanner, "Select test type:", TestType.values());
                OutputType outputType = promptEnum(scanner, "Select output format:", OutputType.values());

                List<?> dataList = dataType.getGenerator().generate(size);
                @SuppressWarnings("unchecked")
                Collection<Object> collection = (Collection<Object>) collectionType.create(dataType);

                TestExecutor tester = testType.getExecutor();
                int repetitions = 10;
                TestResult result = tester.execute(collection, dataList, repetitions);


                outputType.output(result);
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
            }
        }

        private int promptInt(Scanner scanner, String prompt, int min, int max) {
            int value;
            while (true) {
                System.out.println(prompt);
                if (scanner.hasNextInt()) {
                    value = scanner.nextInt();
                    if (value >= min && value <= max) break;
                } else {
                    scanner.next();
                }
                System.out.println("Invalid input, please try again.");
            }
            return value;
        }

        private <T extends Enum<T>> T promptEnum(Scanner scanner, String prompt, T[] values) {
            while (true) {
                System.out.println(prompt);
                for (int i = 0; i < values.length; i++) {
                    System.out.printf("%d - %s\n", i + 1, values[i].name());
                }
                if (scanner.hasNextInt()) {
                    int index = scanner.nextInt() - 1;
                    if (index >= 0 && index < values.length) {
                        return values[index];
                    }
                } else {
                    scanner.next();
                }
                System.out.println("Invalid selection, please try again.");
            }
        }
    }

    interface DataGenerator<T> {
        List<T> generate(int size);
    }

    interface TestExecutor {
        TestResult execute(Collection<Object> collection, List<?> data, int repetitions);
    }

    enum OutputType {
        CONSOLE {
            public void output(TestResult result) {
                result.print();
            }
        },
        CSV {
            public void output(TestResult result) {
                try (FileWriter writer = new FileWriter("result.csv")) {
                    writer.write("Description,MeanMillis,MedianMillis\n");
                    writer.write(String.format(Locale.ROOT, "%s,%.3f,%.3f%n",
                            result.getDescription(), result.getAverageNanos() / 1_000_000.0,
                            result.getMedianNanos() / 1_000_000.0));
                    System.out.println("Result saved to result.csv");
                } catch (IOException e) {
                    System.err.println("Error writing to CSV: " + e.getMessage());
                }
            }
        };

        public abstract void output(TestResult result);
    }

    enum DataType {
        INTEGER(() -> new CollectionBench().new IntegerGenerator()),
        DOUBLE(() -> new CollectionBench().new DoubleGenerator()),
        PERSON(() -> new CollectionBench().new PersonGenerator()),
        MYCOLOR(() -> new CollectionBench().new MyColorGenerator()),
        BOOK(() -> new CollectionBench().new BookGenerator()),
        POINT(() -> new CollectionBench().new PointGenerator());

        private final Supplier<DataGenerator<?>> supplier;

        DataType(Supplier<DataGenerator<?>> supplier) {
            this.supplier = supplier;
        }

        public DataGenerator<?> getGenerator() {
            return supplier.get();
        }
    }

    enum CollectionType {
        ARRAY_LIST {
            public Collection<?> create(DataType type) {
                return new ArrayList<>();
            }
        },
        LINKED_LIST {
            public Collection<?> create(DataType type) {
                return new LinkedList<>();
            }
        },
        HASH_SET {
            public Collection<?> create(DataType type) {
                return new HashSet<>();
            }
        },
        TREE_SET {
            public Collection<?> create(DataType type) {
                switch (type) {
                    case PERSON:
                        return new TreeSet<Person>(Comparator.comparingInt((Person p) -> p.year)
                                .thenComparing(p -> p.name));
                    case MYCOLOR:
                        return new TreeSet<MyColor>(Comparator.comparingInt((MyColor c) -> c.sum)
                                .thenComparingInt(c -> c.r)
                                .thenComparingInt(c -> c.g)
                                .thenComparingInt(c -> c.b));
                    case BOOK:
                        return new TreeSet<Book>(Comparator.comparing((Book b) -> b.title)
                                .thenComparingInt(b -> b.pages));
                    case POINT:
                        return new TreeSet<Point>(Comparator.comparingDouble((Point p) -> p.x)
                                .thenComparingDouble(p -> p.y));
                    case INTEGER:
                    case DOUBLE:
                        return new TreeSet<>();
                    default:
                        throw new IllegalArgumentException("TreeSet does not support this type");
                }
            }
        };

        public abstract Collection<?> create(DataType type);
    }

    enum TestType {
        ADD(new CollectionBench().new AddTestExecutor()),
        SEARCH(new CollectionBench().new SearchTestExecutor()),
        REMOVE(new CollectionBench().new RemoveTestExecutor()),
        INDEX_ACCESS(new CollectionBench().new IndexAccessExecutor());

        private final TestExecutor executor;

        TestType(TestExecutor executor) {
            this.executor = executor;
        }

        public TestExecutor getExecutor() {
            return executor;
        }
    }

    class TestResult {
        List<Long> durationsNanos = new ArrayList<>();
        String description;

        public TestResult(String desc) {
            this.description = desc;
        }

        public void addRun(long nanos) {
            durationsNanos.add(nanos);
        }

        public double getAverageNanos() {
            return durationsNanos.stream().mapToLong(Long::longValue).average().orElse(0.0);
        }

        public double getMedianNanos() {
            List<Long> sorted = new ArrayList<>(durationsNanos);
            Collections.sort(sorted);
            if (sorted.isEmpty()) return 0.0;
            int middle = sorted.size() / 2;
            if (sorted.size() % 2 == 1) return sorted.get(middle);
            return (sorted.get(middle - 1) + sorted.get(middle)) / 2.0;
        }

        public void print() {
            System.out.printf(Locale.ROOT,
                    "%s: mean = %.3f ms, median = %.3f ms (%d runs)%n",
                    description, getAverageNanos() / 1_000_000.0,
                    getMedianNanos() / 1_000_000.0, durationsNanos.size());
        }

        public String getDescription() {
            return description;
        }
    }

    class IntegerGenerator implements DataGenerator<Integer> {
        public List<Integer> generate(int size) {
            return Stream.generate(() -> new Random().nextInt(10_000)).limit(size).collect(Collectors.toList());
        }
    }

    class DoubleGenerator implements DataGenerator<Double> {
        public List<Double> generate(int size) {
            return Stream.generate(() -> new Random().nextDouble()).limit(size).collect(Collectors.toList());
        }
    }

    class PersonGenerator implements DataGenerator<Person> {
        public List<Person> generate(int size) {
            return Stream.generate(() -> new Person("Name" + new Random().nextInt(1000), 1950 + new Random().nextInt(70)))
                    .limit(size).collect(Collectors.toList());
        }
    }

    class MyColorGenerator implements DataGenerator<MyColor> {
        public List<MyColor> generate(int size) {
            return Stream.generate(() -> new MyColor(new Random().nextInt(256), new Random().nextInt(256), new Random().nextInt(256)))
                    .limit(size).collect(Collectors.toList());
        }
    }

    class BookGenerator implements DataGenerator<Book> {
        public List<Book> generate(int size) {
            return Stream.generate(() -> new Book("Book" + new Random().nextInt(1000), new Random().nextInt(1000)))
                    .limit(size).collect(Collectors.toList());
        }
    }

    class PointGenerator implements DataGenerator<Point> {
        public List<Point> generate(int size) {
            return Stream.generate(() -> new Point(Math.random() * 100, Math.random() * 100))
                    .limit(size).collect(Collectors.toList());
        }
    }

    class AddTestExecutor implements TestExecutor {
        public TestResult execute(Collection<Object> collection, List<?> data, int repetitions) {
            TestResult result = new TestResult("Adding elements");

            for (int i = 0; i < repetitions; i++) {
                collection.clear();
                long start = System.nanoTime();
                for (Object obj : data) collection.add(obj);
                long end = System.nanoTime();
                result.addRun(end - start);
            }

            return result;
        }
    }

    class SearchTestExecutor implements TestExecutor {
        public TestResult execute(Collection<Object> collection, List<?> data, int repetitions) {
            TestResult result = new TestResult("Element search");

            for (int i = 0; i < repetitions; i++) {
                collection.clear();
                collection.addAll(data);
                Object target = data.get(data.size() / 2);
                long start = System.nanoTime();
                boolean found = collection.contains(target);
                long end = System.nanoTime();
                result.addRun(end - start);
            }

            return result;
        }
    }

    class RemoveTestExecutor implements TestExecutor {
        public TestResult execute(Collection<Object> collection, List<?> data, int repetitions) {
            TestResult result = new TestResult("Removing elements");

            for (int i = 0; i < repetitions; i++) {
                collection.clear();
                collection.addAll(data);
                long start = System.nanoTime();
                for (Object obj : data) collection.remove(obj);
                long end = System.nanoTime();
                result.addRun(end - start);
            }

            return result;
        }
    }

    class IndexAccessExecutor implements TestExecutor {
        public TestResult execute(Collection<Object> collection, List<?> data, int repetitions) {
            if (!(collection instanceof List)) {
                return new TestResult("Index access not supported by this collection");
            }

            TestResult result = new TestResult("Index access");
            List<Object> list = (List<Object>) collection;

            for (int i = 0; i < repetitions; i++) {
                list.clear();
                list.addAll(data);
                long start = System.nanoTime();
                for (int j = 0; j < list.size(); j++) {
                    Object o = list.get(j);
                }
                long end = System.nanoTime();
                result.addRun(end - start);
            }

            return result;
        }
    }

    class Person {
        String name;
        int year;
        public Person(String name, int year) {
            this.name = name;
            this.year = year;
        }
        public String toString() {
            return name + " (" + year + ")";
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof CollectionBench.Person)) return false;
            Person person = (Person) other;
            return year == person.year && Objects.equals(name, person.name);
        }

        @Override
        public int hashCode() {
            return Objects.hash(name, year);
        }
    }

    class MyColor {
        int r, g, b, sum;
        public MyColor(int r, int g, int b) {
            this.r = r;
            this.g = g;
            this.b = b;
            this.sum = r + g + b;
        }
        public String toString() {
            return "RGB(" + r + "," + g + "," + b + ")";
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof CollectionBench.MyColor)) return false;
            MyColor color = (MyColor) other;
            return r == color.r && g == color.g && b == color.b;
        }

        @Override
        public int hashCode() {
            return Objects.hash(r, g, b);
        }
    }

    class Book {
        String title;
        int pages;
        public Book(String title, int pages) {
            this.title = title;
            this.pages = pages;
        }
        public String toString() {
            return title + " (" + pages + " стр.)";
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof CollectionBench.Book)) return false;
            Book book = (Book) other;
            return pages == book.pages && Objects.equals(title, book.title);
        }

        @Override
        public int hashCode() {
            return Objects.hash(title, pages);
        }
    }

    class Point {
        double x, y;
        public Point(double x, double y) {
            this.x = x;
            this.y = y;
        }
        public String toString() {
            return "Point(" + x + ", " + y + ")";
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof CollectionBench.Point)) return false;
            Point point = (Point) other;
            return Double.compare(x, point.x) == 0 && Double.compare(y, point.y) == 0;
        }

        @Override
        public int hashCode() {
            return Objects.hash(x, y);
        }
    }
}
