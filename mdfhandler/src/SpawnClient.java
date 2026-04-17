import java.io.IOException;
import java.nio.channels.*;
import java.util.*;
import java.util.Scanner;
import java.util.concurrent.ConcurrentLinkedQueue;

public class SpawnClient {

    static Selector selector;
    static ConcurrentLinkedQueue<Integer> q = new ConcurrentLinkedQueue<>();

    public static Runnable spawnerThread = () -> {

        Scanner sc = new Scanner(System.in);

        while (true) {
            try {
                int id = Integer.parseInt(sc.nextLine());

                if (id < 0) continue;

                q.offer(id);
                selector.wakeup();

                System.out.println("Spawned client " + id);

            } catch (Exception ignored) {}
        }
    };

    public static Runnable selectorThread = () -> {

        while (true) {
            try {

                // spawn clients
                while (true) {
                    Integer id = q.poll();
                    if (id == null) break;

                    Client c = new Client(id);

                    c.client.register(selector,
                            SelectionKey.OP_READ | SelectionKey.OP_WRITE, c);
                }

                selector.select();

                Iterator<SelectionKey> it = selector.selectedKeys().iterator();

                while (it.hasNext()) {

                    SelectionKey key = it.next();
                    it.remove();

                    if (!key.isValid()) continue;

                    Client client = (Client) key.attachment();

                    if (key.isWritable()) {
                        client.sendMessage();
                    }

                    if (key.isReadable()) {
                        boolean alive = client.receiveMessage();

                        if (!alive) {
                            key.cancel();
                            client.client.close();
                        }
                    }
                }

            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    };

    public static void main(String[] args) throws IOException {

        selector = Selector.open();

        new Thread(selectorThread, "SELECTOR").start();
        new Thread(spawnerThread, "SPAWNER").start();

        System.out.println("System Ready. Enter client IDs:");
    }
}