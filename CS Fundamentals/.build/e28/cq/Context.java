public class Context {
    static final ThreadLocal<String> current = new ThreadLocal<>();   // "the active span", as in Otel.java

    public static void main(String[] args) throws InterruptedException {
        current.set("span-a");
        String[] seen = new String[1];
        Thread worker = new Thread(() -> seen[0] = current.get());     // work handed to another thread
        worker.start();
        worker.join();
        System.out.println(current.get() + " " + seen[0]);
    }
}
